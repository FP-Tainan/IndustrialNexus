package net.industrialnexus.steelworks.item;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.NoisyTool;
import net.industrialnexus.steelworks.item.tool.ScrollwheelTool;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Serra circular ({@code BuzzsawItem} do IE): queima biodiesel como a furadeira, mas leva uma lâmina
 * ({@link SawbladeItem}) que dá a velocidade, o dano e o que ela corta bem. Com a lâmina de serra, cortar o tronco de
 * baixo derruba a árvore inteira, cinco blocos por tique (agachado não). Melhorias: a lubrificação, o tanque grande e a
 * aljava, que leva duas lâminas de reserva, trocadas com a rodinha agachado ou com a tecla de troca.
 */
public class BuzzsawItem extends Item implements UpgradeableTool, NoisyTool, ScrollwheelTool {
    public static final String TYPE = "BUZZSAW";
    /** O tanque, em CL; a melhoria de tanque soma. */
    public static final int CAPACITY = 2000;
    /** {@code buzzsaw/tree_blacklist}: o que a serra não derruba (no IE, os galhos do Dynamic Trees). */
    public static final TagKey<Block> TREE_BLACKLIST = TagKey.create(Registries.BLOCK, Steelworks.id("buzzsaw/tree_blacklist"));
    /** {@code MAX_HORIZONTAL_DISTANCE}: até onde, para os lados, a derrubada vai buscar troncos. */
    private static final int MAX_HORIZONTAL_DISTANCE = 7;

    public static final SoundEvent IDLE = SoundEvent.createVariableRangeEvent(Steelworks.id("buzzsaw_idle"));
    public static final SoundEvent BUSY = SoundEvent.createVariableRangeEvent(Steelworks.id("buzzsaw_busy"));
    public static final SoundEvent FADE = SoundEvent.createVariableRangeEvent(Steelworks.id("buzzsaw_fade"));
    public static final SoundEvent ATTACK = SoundEvent.createVariableRangeEvent(Steelworks.id("buzzsaw_attack"));
    public static final SoundEvent HARVEST_SAW = SoundEvent.createVariableRangeEvent(Steelworks.id("buzzsaw_harvest_saw"));
    public static final SoundEvent HARVEST_GRIND = SoundEvent.createVariableRangeEvent(Steelworks.id("buzzsaw_harvest_grind"));

    /** As derrubadas em curso, cada uma tirando cinco blocos por tique do mundo dela. */
    private static final List<Felling> FELLINGS = new ArrayList<>();

    private record Felling(ServerLevel level, ServerPlayer player, ItemStack stack, Deque<BlockPos> blocks) {}

    public BuzzsawItem(Properties properties) {
        // como a furadeira, sem os atributos do golpe na dica
        super(properties.stacksTo(1).component(DataComponents.TOOLTIP_DISPLAY,
                TooltipDisplay.DEFAULT.withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)));
    }

    /** As derrubadas andam no começo do tique de cada mundo ({@code LevelTickEvent.Pre}). */
    public static void register() {
        ServerTickEvents.START_LEVEL_TICK.register(level -> {
            for (Iterator<Felling> it = FELLINGS.iterator(); it.hasNext(); ) {
                Felling felling = it.next();
                if (felling.level() != level) continue;
                breakFromList(felling, 5);
                if (felling.blocks().isEmpty()) it.remove();
            }
        });
    }

    // ── a prancheta ────────────────────────────────────────────────────────────────────────────

    @Override
    public String upgradeType() {
        return TYPE;
    }

    /** A lâmina, duas melhorias e as duas lâminas de reserva. */
    @Override
    public int toolSlots() {
        return 5;
    }

    /** A lâmina em cima e duas melhorias embaixo; com a aljava, a lâmina vai para o lado e as reservas aparecem. */
    @Override
    public List<Spec> workbenchSlots(ItemStack tool) {
        boolean quiver = hasQuiver(tool);
        List<Spec> specs = new ArrayList<>(List.of(new Spec(quiver ? 88 : 98, 22, BuzzsawItem::isSawblade, null),
                new Spec(88, 52, stack -> true, TYPE), new Spec(108, 52, stack -> true, TYPE)));
        if (quiver) {
            specs.add(new Spec(108, 12, BuzzsawItem::isSawblade, null));
            specs.add(new Spec(108, 32, BuzzsawItem::isSawblade, null));
        }
        return specs;
    }

    /** O combustível que passa do tanque menor vai embora; o Toque Suave acompanha a lâmina. */
    @Override
    public void finishUpgradeRecalculation(ItemStack tool, RegistryAccess registries) {
        long capacity = capacity(tool) * MiningDrillItem.MB;
        if (ItemFluidStorage.amount(tool) > capacity) ItemFluidStorage.set(tool, ItemFluidStorage.fluid(tool), capacity);
        refreshBlade(tool, registries);
    }

    // ── as lâminas e o combustível ─────────────────────────────────────────────────────────────

    public static boolean isSawblade(ItemStack stack) {
        return stack.getItem() instanceof SawbladeItem;
    }

    /** A lâmina montada (0) ou uma das reservas (1 e 2) ({@code getSawblade}). */
    public static ItemStack sawblade(ItemStack buzzsaw, int spare) {
        ItemStack blade = ToolContents.get(buzzsaw, spare == 0 ? 0 : 2 + spare);
        return isSawblade(blade) ? blade : ItemStack.EMPTY;
    }

    public static void setSawblade(ItemStack buzzsaw, ItemStack blade, int spare) {
        ToolContents.set(buzzsaw, spare == 0 ? 0 : 2 + spare, blade);
    }

    public static ItemStack head(ItemStack buzzsaw) {
        return sawblade(buzzsaw, 0);
    }

    public static void setHead(ItemStack buzzsaw, ItemStack blade) {
        setSawblade(buzzsaw, blade, 0);
    }

    public static int headDamage(ItemStack buzzsaw) {
        ItemStack head = head(buzzsaw);
        return head.isEmpty() ? 0 : head.getDamageValue();
    }

    public static int maxHeadDamage(ItemStack buzzsaw) {
        ItemStack head = head(buzzsaw);
        return head.isEmpty() ? 0 : head.getMaxDamage();
    }

    /** O tanque em CL, com a melhoria ({@code getCapacity}). */
    public static int capacity(ItemStack buzzsaw) {
        return CAPACITY + UpgradeableTool.upgrades(buzzsaw).getInt(ToolUpgrades.CAPACITY);
    }

    /** Com lâmina inteira e combustível ({@code canToolBeUsed}). */
    public static boolean canToolBeUsed(ItemStack buzzsaw) {
        return headDamage(buzzsaw) < maxHeadDamage(buzzsaw) && ItemFluidStorage.amount(buzzsaw) > 0;
    }

    public static boolean hasQuiver(ItemStack buzzsaw) {
        return UpgradeableTool.upgrades(buzzsaw).has(ToolUpgrades.SPAREBLADES);
    }

    /** {@code isEffective}: o que a lâmina montada corta bem. */
    public static boolean isEffective(ItemStack buzzsaw, BlockState state) {
        return head(buzzsaw).getItem() instanceof SawbladeItem blade && blade.cutsWell(state);
    }

    /** O disco de desbaste montado corta o arame farpado ({@code WIRECUTTER_DIG}). */
    public static boolean cutsWire(ItemStack stack) {
        return stack.getItem() instanceof BuzzsawItem && head(stack).getItem() instanceof SawbladeItem blade && blade.grinds();
    }

    /**
     * O Toque Suave da corta-rocha e do disco ({@code getExtraEnchantments}), pelo encantamento de verdade, e o golpe
     * da lâmina. Refeito sempre que a lâmina muda (prancheta, rodinha, lâmina quebrada).
     */
    public static void refreshBlade(ItemStack buzzsaw, RegistryAccess registries) {
        Holder<Enchantment> silk = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        ItemEnchantments current = buzzsaw.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        boolean wanted = head(buzzsaw).getItem() instanceof SawbladeItem blade && blade.silkTouch();
        if (wanted != (current.getLevel(silk) > 0)) {
            ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(current);
            if (wanted) enchantments.set(silk, 1);
            else enchantments.removeIf(silk::equals);
            EnchantmentHelper.setEnchantments(buzzsaw, enchantments.toImmutable());
        }
        refreshAttributes(buzzsaw);
    }

    // ── cortar ─────────────────────────────────────────────────────────────────────────────

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (isEffective(stack, state) && canToolBeUsed(stack)) return ((SawbladeItem) head(stack).getItem()).speed();
        return super.getDestroySpeed(stack, state);
    }

    /** Com lâmina (nível de diamante), no que ela corta bem e em condições. */
    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return isEffective(stack, state) && canToolBeUsed(stack) && !state.is(BlockTags.INCORRECT_FOR_DIAMOND_TOOL);
    }

    /**
     * Depois do bloco ({@code mineBlock}): gasta a lâmina e o combustível e, com a lâmina de serra, sem estar agachado,
     * derruba a árvore se o bloco era o pé de uma. Na 26.4 o bloco já saiu do mundo; a derrubada começa por ele.
     */
    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return true;
        if (!player.getAbilities().instabuild) consumeDurability(stack, state, player);
        if (!player.isShiftKeyDown() && canFellTree(stack) && canToolBeUsed(stack) && isTree(level, pos) && !state.is(TREE_BLACKLIST)) {
            fellTree((ServerLevel) level, pos, state, player, stack);
        }
        return true;
    }

    /**
     * {@code consumeDurability}: a lâmina perde 1 (3, ou 10 no disco, no que não corta bem; uma vez em quatro com a
     * lubrificação) e o tanque, 1 CL. Folhas só gastam uma vez em dez. A lâmina gasta quebra e sai da serra.
     */
    static void consumeDurability(ItemStack stack, @Nullable BlockState state, LivingEntity living) {
        if (state != null && state.is(BlockTags.LEAVES) && living.getRandom().nextInt(10) != 0) return;
        ItemStack head = head(stack);
        if (head.isEmpty()) return;
        int wear = ((SawbladeItem) head.getItem()).wearFrom(state == null || isEffective(stack, state));
        if (!UpgradeableTool.upgrades(stack).has(ToolUpgrades.OILED) || living.getRandom().nextInt(4) == 0) {
            head.hurtAndBreak(wear, living, EquipmentSlot.MAINHAND);
        }
        setHead(stack, head);
        long fuel = ItemFluidStorage.amount(stack);
        ItemFluidStorage.set(stack, ItemFluidStorage.fluid(stack), Math.max(0, fuel - MiningDrillItem.MB));
        refreshBlade(stack, living.level().registryAccess());
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        consumeDurability(stack, null, attacker);
    }

    /**
     * {@code useOn}: o disco de desbaste descasca, raspa e desencera como um machado (e se gasta 1); a lâmina de serra
     * entalha abóboras como a tesoura, sem se gastar (no IE quem cuida é a própria abóbora).
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(head(context.getItemInHand()).getItem() instanceof SawbladeItem blade)) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (blade.grinds()) {
            Holder<BlockTransformer> axe = level.registryAccess().lookupOrThrow(Registries.BLOCK_TRANSFORMER).getOrThrow(BlockTransformers.AXE);
            InteractionResult result = axe.value().transformBlock(context);
            if (result.consumesAction() && !level.isClientSide() && player != null) {
                ItemStack saw = context.getItemInHand();
                ItemStack head = head(saw);
                head.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                setHead(saw, head);
                refreshBlade(saw, level.registryAccess());
            }
            return result;
        }
        if (blade.carvesPumpkins() && player != null && level.getBlockState(pos).is(Blocks.PUMPKIN)) {
            BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), pos, context.isInside());
            return level.getBlockState(pos).useItemOn(new ItemStack(Items.SHEARS), level, player, context.getHand(), hit);
        }
        return InteractionResult.PASS;
    }

    // ── a derrubada ────────────────────────────────────────────────────────────────────────

    private static boolean canFellTree(ItemStack stack) {
        return head(stack).getItem() instanceof SawbladeItem blade && blade.fellsTrees();
    }

    /** {@code isTree}: subindo do bloco cortado, ao menos três troncos (seguindo o tronco que entorta) e folhas em cima. */
    private static boolean isTree(Level level, BlockPos initial) {
        int logs = 0;
        boolean leafTop = false;
        BlockPos pos = initial;
        for (int y = 0; y < 32; y++) {
            pos = pos.above();
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LOGS)) {
                logs++;
                continue;
            }
            if (state.is(BlockTags.LEAVES)) leafTop = true;
            boolean foundLog = false;
            if (!leafTop) {
                search:
                for (int z = -1; z <= 1; z++) {
                    for (int x = -1; x <= 1; x++) {
                        if (level.getBlockState(pos.offset(x, 0, z)).is(BlockTags.LOGS)) {
                            pos = pos.offset(x, 0, z);
                            foundLog = true;
                            logs++;
                            break search;
                        }
                    }
                }
            }
            if (!foundLog) break;
        }
        return logs >= 3 && leafTop;
    }

    /**
     * {@code fellTree}: junta os troncos ligados (até 7 para os lados, 256 troncos, 512 blocos) e as folhas que dependem
     * deles, e os tira aos poucos nos tiques seguintes. O bloco cortado já saiu; conta como o que era.
     */
    private static void fellTree(ServerLevel level, BlockPos initial, BlockState initialState, ServerPlayer player, ItemStack stack) {
        int logs = 0;
        Deque<BlockPos> open = new ArrayDeque<>();
        Deque<BlockPos> closed = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        open.add(initial);
        while (!open.isEmpty() && closed.size() < 512 && logs < 256) {
            BlockPos next = open.pollFirst();
            if (Math.abs(next.getX() - initial.getX()) > MAX_HORIZONTAL_DISTANCE || Math.abs(next.getZ() - initial.getZ()) > MAX_HORIZONTAL_DISTANCE
                    || seen.contains(next)) {
                continue;
            }
            BlockState state = next.equals(initial) ? initialState : level.getBlockState(next);
            if (state.is(BlockTags.LOGS)) {
                seen.add(next);
                closed.add(next);
                logs++;
                for (int y = 0; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        for (int x = -1; x <= 1; x++) open.add(next.offset(x, y, z));
                    }
                }
            } else if (state.is(BlockTags.LEAVES)) {
                seen.add(next);
                closed.add(next);
                int trunkDist = state.getBlock() instanceof LeavesBlock ? state.getValue(LeavesBlock.DISTANCE) : 0;
                for (Direction dir : new Direction[]{Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
                    BlockPos adj = next.relative(dir);
                    BlockState adjState = level.getBlockState(adj);
                    if (adjState.is(BlockTags.LEAVES)) {
                        int adjDist = adjState.getBlock() instanceof LeavesBlock ? adjState.getValue(LeavesBlock.DISTANCE) : 0;
                        if (adjDist < trunkDist) continue;
                    }
                    open.add(adj);
                }
            }
        }
        closed.remove(initial);
        if (!closed.isEmpty()) FELLINGS.add(new Felling(level, player, stack, closed));
    }

    /**
     * {@code breakFromList}: tira até {@code max} blocos da derrubada como o jogador tiraria, com a serra que começou
     * (gastando a lâmina e o combustível a cada um); no criativo, sem gastar e sem drop. Respeita quem proíbe quebrar.
     */
    private static void breakFromList(Felling felling, int max) {
        ServerLevel level = felling.level();
        ServerPlayer player = felling.player();
        ItemStack stack = felling.stack();
        int count = 0;
        while (count++ < max && !felling.blocks().isEmpty()) {
            BlockPos pos = felling.blocks().pollFirst();
            BlockState state = level.getBlockState(pos);
            BlockEntity entity = level.getBlockEntity(pos);
            if (state.isAir() || state.getDestroyProgress(player, level, pos) == 0.0F) continue;
            if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, entity)) {
                PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(level, player, pos, state, entity);
                continue;
            }
            Block block = state.getBlock();
            if (!player.getAbilities().instabuild) consumeDurability(stack, state, player);
            BlockState removed = block.playerWillDestroy(level, pos, state, player);
            if (level.removeBlock(pos, false)) {
                block.destroy(level, pos, removed);
                if (!player.getAbilities().instabuild) block.playerDestroy(level, player, pos, removed, entity, stack);
            }
            PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(level, player, pos, state, entity);
            level.levelEvent(2001, pos, Block.getId(state));
            if (player.connection != null) player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
        }
    }

    // ── a rodinha ───────────────────────────────────────────────────────────────────────────

    /** Com a aljava, gira as três lâminas: para a frente, a segunda reserva vem para a serra ({@code onScrollwheel}). */
    @Override
    public void onScrollwheel(ItemStack stack, Player player, boolean forward) {
        if (!hasQuiver(stack)) return;
        ItemStack blade = head(stack);
        ItemStack spare1 = sawblade(stack, 1);
        ItemStack spare2 = sawblade(stack, 2);
        if (forward) {
            setHead(stack, spare2);
            setSawblade(stack, blade, 1);
            setSawblade(stack, spare1, 2);
        } else {
            setHead(stack, spare1);
            setSawblade(stack, spare2, 1);
            setSawblade(stack, blade, 2);
        }
        refreshBlade(stack, player.level().registryAccess());
    }

    // ── o golpe ────────────────────────────────────────────────────────────────────────────

    /** O dano da lâmina e a velocidade de golpe −2,5, só com a serra em condições. */
    public static void refreshAttributes(ItemStack stack) {
        ItemAttributeModifiers modifiers = ItemAttributeModifiers.EMPTY;
        if (head(stack).getItem() instanceof SawbladeItem blade && canToolBeUsed(stack)) {
            modifiers = ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, blade.damage(), AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.5, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .build();
        }
        if (!modifiers.equals(stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY))) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
        }
    }

    /** O combustível também entra por canos e tanques, e a lâmina por comandos: o golpe e o encanto acompanham. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        refreshBlade(stack, level.registryAccess());
    }

    // ── a barra e a dica ─────────────────────────────────────────────────────────────────────

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return headDamage(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * (1.0F - (float) headDamage(stack) / maxHeadDamage(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        int max = maxHeadDamage(stack);
        float left = max == 0 ? 0.0F : Math.max(0.0F, (float) (max - headDamage(stack)) / max);
        return Mth.hsvToRgb(left / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(MiningDrillItem.fluidInfo(ItemFluidStorage.fluid(stack), ItemFluidStorage.amount(stack), capacity(stack)));
        if (head(stack).isEmpty()) {
            tooltip.accept(Component.translatable("desc.industrialnexus.buzzsaw.no_blade").withStyle(ChatFormatting.GRAY));
        } else {
            int max = maxHeadDamage(stack);
            float quote = (float) (max - headDamage(stack)) / max;
            tooltip.accept(Component.translatable("desc.industrialnexus.buzzsaw.blade_damage").withStyle(ChatFormatting.GRAY).append(" ")
                    .append(Component.translatable("desc.industrialnexus.info.percent", (int) (quote * 100.0F)).withStyle(DrillheadItem.status(quote))));
        }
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

    /** A corta-rocha e o disco desbastam; a lâmina de serra serra. */
    @Override
    public SoundEvent harvestSound(ItemStack stack) {
        return head(stack).getItem() instanceof SawbladeItem blade && blade.kind() != SawbladeItem.Kind.SAWBLADE ? HARVEST_GRIND : HARVEST_SAW;
    }

    @Override
    public boolean ableToMakeNoise(ItemStack stack) {
        return canToolBeUsed(stack);
    }

    /** O mesmo som enquanto for a mesma serra com a mesma lâmina. */
    @Override
    public boolean noisySameStack(ItemStack main, ItemStack other) {
        return main.getItem() instanceof BuzzsawItem && main.getItem() == other.getItem() && head(main).getItem() == head(other).getItem();
    }
}
