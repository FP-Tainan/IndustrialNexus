package net.industrialnexus.steelworks.item;

import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.NoisyTool;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Furadeira de mineração ({@code DrillItem} e {@code DieselToolItem} do IE). Queima biodiesel, uma gota de 1 CL por
 * bloco; a ponta, posta na prancheta, dá a velocidade, o nível e o tamanho do buraco, e se gasta a cada bloco (três
 * vezes mais no que não é de picareta nem de pá). Cava em área, menos agachado ou no modo de um bloco só, que se troca
 * clicando agachado com ela na mão. Sem ponta, sem combustível ou com a ponta gasta, é um bloco de ferro na mão.
 * O id {@code drill} já é a perfuradora do Industrial Core.
 */
public class MiningDrillItem extends Item implements UpgradeableTool, NoisyTool {
    public static final String TYPE = "DRILL";
    /** O tanque, em CL ({@code CAPACITY}); a melhoria de tanque soma. */
    public static final int CAPACITY = 2000;
    public static final long MB = FluidConstants.BUCKET / 1000;
    public static final TagKey<Fluid> DRILL_FUEL = TagKey.create(Registries.FLUID, Steelworks.id("drill_fuel"));
    /** O que a furadeira tira bem ({@code mineable/drill}: o de pá e o de picareta). */
    public static final TagKey<Block> DRILL_HARVESTABLE = TagKey.create(Registries.BLOCK, Steelworks.id("mineable/drill"));

    public static final SoundEvent IDLE = SoundEvent.createVariableRangeEvent(Steelworks.id("drill_idle"));
    public static final SoundEvent BUSY = SoundEvent.createVariableRangeEvent(Steelworks.id("drill_busy"));
    public static final SoundEvent FADE = SoundEvent.createVariableRangeEvent(Steelworks.id("drill_fade"));
    public static final SoundEvent ATTACK = SoundEvent.createVariableRangeEvent(Steelworks.id("drill_attack"));
    public static final SoundEvent HARVEST = SoundEvent.createVariableRangeEvent(Steelworks.id("drill_harvest"));

    /** Enquanto a furadeira tira os blocos de volta: cada um avisa a furadeira de novo, e esse aviso não cava em área. */
    private static boolean diggingExtra;

    public MiningDrillItem(Properties properties) {
        // o IE não mostra os atributos do golpe na dica ({@code ItemAttributeModifiers(..., false)})
        super(properties.stacksTo(1).component(DataComponents.TOOLTIP_DISPLAY,
                TooltipDisplay.DEFAULT.withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)));
    }

    // ── a prancheta ────────────────────────────────────────────────────────────────────────────

    @Override
    public String upgradeType() {
        return TYPE;
    }

    @Override
    public int toolSlots() {
        return 5;
    }

    /** A ponta em cima e três melhorias embaixo ({@code getWorkbenchSlots}). */
    @Override
    public List<Spec> workbenchSlots(ItemStack tool) {
        return List.of(new Spec(98, 22, stack -> stack.getItem() instanceof DrillheadItem, null),
                new Spec(78, 52, stack -> true, TYPE), new Spec(98, 52, stack -> true, TYPE), new Spec(118, 52, stack -> true, TYPE));
    }

    /** O combustível que passa do tanque menor vai embora; a melhoria de ácido dá Fortuna III. */
    @Override
    public void finishUpgradeRecalculation(ItemStack tool, RegistryAccess registries) {
        long capacity = capacity(tool) * MB;
        if (ItemFluidStorage.amount(tool) > capacity) ItemFluidStorage.set(tool, ItemFluidStorage.fluid(tool), capacity);
        Holder<Enchantment> fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(tool.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        if (UpgradeableTool.upgrades(tool).has(ToolUpgrades.FORTUNE)) enchantments.set(fortune, 3);
        else enchantments.removeIf(fortune::equals);
        EnchantmentHelper.setEnchantments(tool, enchantments.toImmutable());
        refreshAttributes(tool);
    }

    // ── a ponta e o combustível ────────────────────────────────────────────────────────────────

    public static ItemStack head(ItemStack drill) {
        ItemStack head = ToolContents.get(drill, 0);
        return head.getItem() instanceof DrillheadItem ? head : ItemStack.EMPTY;
    }

    public static void setHead(ItemStack drill, ItemStack head) {
        ToolContents.set(drill, 0, head);
    }

    public static int headDamage(ItemStack drill) {
        ItemStack head = head(drill);
        return head.isEmpty() ? 0 : head.getDamageValue();
    }

    public static int maxHeadDamage(ItemStack drill) {
        ItemStack head = head(drill);
        return head.isEmpty() ? 0 : head.getMaxDamage();
    }

    /** O que resta da ponta, de 0 (gasta ou sem ponta) a 1 (nova). */
    static float headLeft(ItemStack drill) {
        ItemStack head = head(drill);
        return head.isEmpty() ? 0.0F : (float) DrillheadItem.usesLeft(head) / DrillheadItem.uses(head);
    }

    /** O tanque em CL, com a melhoria ({@code getCapacity}). */
    public static int capacity(ItemStack drill) {
        return CAPACITY + UpgradeableTool.upgrades(drill).getInt(ToolUpgrades.CAPACITY);
    }

    public static boolean isFuel(FluidVariant variant) {
        return !variant.isBlank() && BuiltInRegistries.FLUID.wrapAsHolder(variant.getFluid()).is(DRILL_FUEL);
    }

    /** Com ponta inteira e combustível ({@code canToolBeUsed}). */
    public static boolean canToolBeUsed(ItemStack drill) {
        ItemStack head = head(drill);
        return !head.isEmpty() && DrillheadItem.usesLeft(head) > 0 && ItemFluidStorage.amount(drill) > 0;
    }

    public static boolean isEffective(BlockState state) {
        return state.is(DRILL_HARVESTABLE);
    }

    public static boolean isSingleBlockMode(ItemStack drill) {
        return drill.getOrDefault(SWComponents.DRILL_SINGLE_BLOCK.get(), false);
    }

    /** O rótulo do que a ponta não tira, ou nada sem ponta ou sem poder usar ({@code getHarvestLevel}). */
    private static @Nullable TagKey<Block> incorrectBlocks(ItemStack drill) {
        ItemStack head = head(drill);
        return !head.isEmpty() && canToolBeUsed(drill) ? ((DrillheadItem) head.getItem()).perms().incorrect() : null;
    }

    // ── cavar ──────────────────────────────────────────────────────────────────────────────

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        ItemStack head = head(stack);
        if (head.isEmpty() || !canToolBeUsed(stack)) return super.getDestroySpeed(stack, state);
        return ((DrillheadItem) head.getItem()).perms().speed() + UpgradeableTool.upgrades(stack).getFloat(ToolUpgrades.SPEED);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        TagKey<Block> incorrect = incorrectBlocks(stack);
        return incorrect != null && isEffective(state) && !state.is(incorrect);
    }

    /**
     * Depois do bloco do meio ({@code mineBlock}): gasta a ponta e o combustível e, fora do modo de um bloco só e sem
     * estar agachado, tira os blocos em volta como o jogador tiraria. O jogo já tirou o do meio do mundo, então a face
     * e o ponto do golpe saem do olhar contra a forma que ele tinha.
     */
    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return false;
        onBlockMined(state, level, pos, stack, player);
        if (diggingExtra || player.isShiftKeyDown() || isSingleBlockMode(stack)) return false;
        BlockHitResult hit = hitOn(level, player, state, pos);
        ItemStack head = head(stack);
        if (hit == null || head.isEmpty() || !canToolBeUsed(stack)) return false;
        List<BlockPos> extra = ((DrillheadItem) head.getItem()).extraBlocksDug(level, player, hit, state);
        ServerLevel server = (ServerLevel) level;
        diggingExtra = true;
        try {
            for (BlockPos other : extra) {
                if (!server.hasChunkAt(other)) continue;
                BlockState otherState = server.getBlockState(other);
                if (otherState.isAir() || otherState.getDestroyProgress(player, server, other) == 0.0F) continue;
                if (!canBreakExtraBlock(player, otherState, stack)) continue;
                if (!player.gameMode.destroyBlock(other)) continue;
                server.levelEvent(2001, other, Block.getId(otherState));
                // (o jogador de mentira das provas não tem ligação)
                if (player.connection != null) player.connection.send(new ClientboundBlockUpdatePacket(server, other));
            }
        } finally {
            diggingExtra = false;
        }
        return false;
    }

    /** Onde o olhar do jogador bate no bloco que acabou de sair, ou no que ele vê agora ({@code getPlayerPOVHitResult}). */
    private static @Nullable BlockHitResult hitOn(Level level, Player player, BlockState state, BlockPos pos) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        BlockHitResult hit = state.getShape(level, pos).clip(eye, end, pos);
        if (hit != null) return hit;
        BlockHitResult seen = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        return seen.getType() == BlockHitResult.Type.BLOCK ? seen : null;
    }

    private static boolean canBreakExtraBlock(Player player, BlockState state, ItemStack drill) {
        return player.hasCorrectToolForDrops(state) && isEffective(state) && canToolBeUsed(drill);
    }

    /** {@code onBlockMined}: no criativo não gasta nada. */
    private void onBlockMined(BlockState state, Level level, BlockPos pos, ItemStack stack, Player player) {
        if (state.getDestroySpeed(level, pos) == 0.0F || head(stack).isEmpty() || player.getAbilities().instabuild) return;
        consumeDurability(stack, state, player);
    }

    /**
     * {@code consumeDurability}: a ponta perde 1 (3 no que a furadeira não tira bem; uma vez em quatro com a melhoria
     * de lubrificação) e o tanque, 1 CL. A ponta para no dano de gasta e fica na furadeira ({@link DrillheadItem}).
     */
    void consumeDurability(ItemStack stack, @Nullable BlockState state, LivingEntity living) {
        ItemStack head = head(stack);
        if (head.isEmpty()) return;
        int damage = state != null && !isEffective(state) ? 3 : 1;
        if (!UpgradeableTool.upgrades(stack).has(ToolUpgrades.OILED) || living.getRandom().nextInt(4) == 0) {
            head.setDamageValue(Math.min(DrillheadItem.wornDamage(head), head.getDamageValue() + damage));
        }
        setHead(stack, head);
        long fuel = ItemFluidStorage.amount(stack);
        ItemFluidStorage.set(stack, ItemFluidStorage.fluid(stack), Math.max(0, fuel - MB));
        refreshAttributes(stack);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        consumeDurability(stack, null, attacker);
    }

    /** Agachado, troca entre cavar em área e um bloco só, com o aviso na barra ({@code use}). */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            boolean single = !isSingleBlockMode(stack);
            stack.set(SWComponents.DRILL_SINGLE_BLOCK.get(), single);
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.drill_mode." + (single ? "single" : "multi")));
        }
        return InteractionResult.SUCCESS;
    }

    // ── o golpe ────────────────────────────────────────────────────────────────────────────

    /**
     * O dano da ponta mais o das brocas extras, e a velocidade de golpe −2,5, só com a furadeira em condições
     * ({@code getDefaultAttributeModifiers}). Na 26.4 os atributos são dados do item, então mudam quando muda o estado.
     */
    public static void refreshAttributes(ItemStack stack) {
        ItemAttributeModifiers modifiers = ItemAttributeModifiers.EMPTY;
        ItemStack head = head(stack);
        if (!head.isEmpty() && canToolBeUsed(stack)) {
            double damage = ((DrillheadItem) head.getItem()).perms().attack() + UpgradeableTool.upgrades(stack).getInt(ToolUpgrades.DAMAGE);
            modifiers = ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.5, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .build();
        }
        if (!modifiers.equals(stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY))) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
        }
    }

    /** O combustível também entra por canos e tanques: o golpe acompanha a cada tique. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        refreshAttributes(stack);
    }

    // ── a barra e a dica ─────────────────────────────────────────────────────────────────────

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return headDamage(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * headLeft(stack));
    }

    /** A cor da barra do jogo pelo desgaste da ponta (a do IE leria a durabilidade que a furadeira não tem). */
    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(headLeft(stack) / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(fluidInfo(ItemFluidStorage.fluid(stack), ItemFluidStorage.amount(stack), capacity(stack)));
        if (head(stack).isEmpty()) {
            tooltip.accept(Component.translatable("desc.industrialnexus.drill.no_head").withStyle(ChatFormatting.GRAY));
        } else {
            float quote = headLeft(stack);
            tooltip.accept(Component.translatable("desc.industrialnexus.drill.head_damage").withStyle(ChatFormatting.GRAY).append(" ")
                    .append(Component.translatable("desc.industrialnexus.info.percent", (int) (quote * 100.0F)).withStyle(DrillheadItem.status(quote))));
        }
    }

    /** {@code fluidItemInfoFlavor}: o fluido e quanto há, em CL, ou «Vazio». */
    static Component fluidInfo(FluidVariant fluid, long amount, int capacity) {
        if (fluid.isBlank() || amount <= 0) return Component.translatable("desc.industrialnexus.drill.empty").withStyle(ChatFormatting.GRAY);
        return Component.translatable("desc.industrialnexus.fluid_stack", FluidVariantAttributes.getName(fluid), amount / MB, capacity)
                .withStyle(ChatFormatting.GRAY);
    }

    // ── o barulho ──────────────────────────────────────────────────────────────────────────

    @Override
    public SoundEvent idleSound(ItemStack stack) {
        return IDLE;
    }

    @Override
    public SoundEvent busySound(ItemStack stack) {
        return BUSY;
    }

    @Override
    public SoundEvent fadingSound(ItemStack stack) {
        return FADE;
    }

    @Override
    public SoundEvent attackSound(ItemStack stack) {
        return ATTACK;
    }

    @Override
    public SoundEvent harvestSound(ItemStack stack) {
        return HARVEST;
    }

    @Override
    public boolean ableToMakeNoise(ItemStack stack) {
        return canToolBeUsed(stack);
    }

    @Override
    public boolean noisySameStack(ItemStack main, ItemStack other) {
        return main.getItem() instanceof MiningDrillItem && main.getItem() == other.getItem();
    }

    /** Debaixo d'água sem o tanque de ar a furadeira não dá drop ({@code handleUnderwaterDrill}). */
    public static boolean drownedOut(Player player) {
        ItemStack drill = player.getMainHandItem();
        return drill.getItem() instanceof MiningDrillItem && player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)
                && !UpgradeableTool.upgrades(drill).has(ToolUpgrades.WATERPROOF);
    }
}
