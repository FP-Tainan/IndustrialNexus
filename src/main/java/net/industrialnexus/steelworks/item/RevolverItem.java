package net.industrialnexus.steelworks.item;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.bullet.Bullet;
import net.industrialnexus.steelworks.item.tool.ScrollwheelTool;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.item.tool.ZoomTool;
import net.industrialnexus.steelworks.menu.RevolverMenu;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * O revólver ({@code RevolverItem} do IE). Agachado, o clique direito abre o tambor para pôr cartuchos; de pé, dispara o
 * cartucho da câmara (a cápsula vazia fica no lugar) e gira o tambor; tambor sem cartucho só estala. Cada disparo
 * espera 15 tiques e faz barulho: os monstros num raio de 32 blocos vêm atrás de quem atirou. Duas casas de melhoria
 * na prancheta; agachado, a rodinha do mouse gira o tambor. Com o tambor sem cartucho nenhum, o disparo usa o primeiro
 * carregador rápido cheio do inventário. Com a mira, a tecla do zoom aproxima a vista.
 *
 * <p>Por dentro: as casas 0 e 1 são as melhorias, as de 2 a 19 o tambor (8, mais o que as melhorias derem).
 */
public class RevolverItem extends Item implements UpgradeableTool, ScrollwheelTool, BulletContainer, ZoomTool {
    public static final String TYPE = "REVOLVER";
    public static final int UPGRADE_SLOTS = 2;
    public static final int MAX_BULLETS = 18;
    private static final Identifier SPEED_ID = Steelworks.id("revolver_speed");
    private static final Identifier LUCK_ID = Steelworks.id("revolver_luck");
    public static final SoundEvent FIRE = SoundEvent.createVariableRangeEvent(Steelworks.id("revolver_fire"));
    /** {@code revolverReload}: o carregador rápido entrando, que só quem recarrega ouve. */
    public static final SoundEvent RELOAD = SoundEvent.createVariableRangeEvent(Steelworks.id("revolver_reload"));
    /** {@code zoomSteps}: 3,2×, 2,5×, 2× e 1,6×. */
    private static final float[] ZOOM_STEPS = {0.3125F, 0.4F, 0.5F, 0.625F};

    public RevolverItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    // ── a prancheta ─────────────────────────────────────────────────────────────────────────────

    @Override
    public String upgradeType() {
        return TYPE;
    }

    @Override
    public int toolSlots() {
        return UPGRADE_SLOTS + MAX_BULLETS;
    }

    @Override
    public List<Spec> workbenchSlots(ItemStack tool) {
        return List.of(new Spec(80, 32, stack -> true, TYPE), new Spec(100, 32, stack -> true, TYPE));
    }

    /**
     * As qualidades das peças entram como melhorias de base: cadência e barulho multiplicam, sorte soma. No IE de hoje
     * elas só aparecem na dica; aqui valem, como valiam no IE antigo.
     */
    @Override
    public ToolUpgrades upgradeBase(ItemStack tool) {
        ToolUpgrades base = ToolUpgrades.EMPTY;
        for (Map.Entry<RevolverPerk, Double> entry : perks(tool).perks().entrySet()) {
            String effect = switch (entry.getKey()) {
                case COOLDOWN -> ToolUpgrades.COOLDOWN;
                case NOISE -> ToolUpgrades.NOISE;
                case LUCK -> ToolUpgrades.LUCK;
            };
            base = base.add(effect, entry.getValue().floatValue());
        }
        return base;
    }

    @Override
    public void finishUpgradeRecalculation(ItemStack tool, RegistryAccess registries) {
        refreshAttributes(tool);
    }

    /** Recém-montado, sem nada dentro: as qualidades já valem, sem esperar pela prancheta. */
    public static void applyBase(ItemStack revolver) {
        if (!(revolver.getItem() instanceof RevolverItem item)) return;
        ToolUpgrades base = item.upgradeBase(revolver);
        if (base.isEmpty()) revolver.remove(SWComponents.TOOL_UPGRADES.get());
        else revolver.set(SWComponents.TOOL_UPGRADES.get(), base);
        refreshAttributes(revolver);
    }

    // ── o tambor ────────────────────────────────────────────────────────────────────────────────

    public static RevolverPerks perks(ItemStack revolver) {
        return revolver.getOrDefault(SWComponents.REVOLVER_PERKS.get(), RevolverPerks.EMPTY);
    }

    public static Cooldowns cooldowns(ItemStack revolver) {
        return revolver.getOrDefault(SWComponents.REVOLVER_COOLDOWN.get(), Cooldowns.NONE);
    }

    /** {@code getBulletCount}: oito, mais o que as melhorias derem. */
    public static int bulletCount(ItemStack revolver) {
        return Math.min(MAX_BULLETS, 8 + UpgradeableTool.upgrades(revolver).getInt(ToolUpgrades.BULLETS));
    }

    @Override
    public int bulletSlots(ItemStack container) {
        return bulletCount(container);
    }

    @Override
    public int firstBulletSlot() {
        return UPGRADE_SLOTS;
    }

    /** O tambor, a partir da câmara. */
    public static NonNullList<ItemStack> bullets(ItemStack revolver) {
        NonNullList<ItemStack> all = ToolContents.items(revolver);
        NonNullList<ItemStack> bullets = NonNullList.withSize(bulletCount(revolver), ItemStack.EMPTY);
        for (int i = 0; i < bullets.size() && UPGRADE_SLOTS + i < all.size(); i++) bullets.set(i, all.get(UPGRADE_SLOTS + i));
        return bullets;
    }

    /**
     * {@code setBullets}: esvazia o tambor todo e põe estes; com {@code ignoreExtendedMag} e o carregador estendido, os
     * dois primeiros vão para as câmaras e o resto pula o carregador (o carregador rápido não o enche).
     */
    public static void setBullets(ItemStack revolver, List<ItemStack> bullets, boolean ignoreExtendedMag) {
        NonNullList<ItemStack> all = ToolContents.items(revolver);
        for (int i = 0; i < MAX_BULLETS; i++) all.set(UPGRADE_SLOTS + i, ItemStack.EMPTY);
        int extra = UpgradeableTool.upgrades(revolver).getInt(ToolUpgrades.BULLETS);
        for (int i = 0; i < bullets.size(); i++) {
            int slot = ignoreExtendedMag && extra > 0 && i >= 2 ? i + extra : i;
            if (slot < MAX_BULLETS) all.set(UPGRADE_SLOTS + slot, bullets.get(i).copy());
        }
        for (int i = 0; i < all.size(); i++) ToolContents.set(revolver, i, all.get(i));
    }

    /** {@code rotateCylinder}: para a frente, a câmara seguinte vem para a mira. */
    public static void rotateCylinder(ItemStack revolver, boolean forward) {
        NonNullList<ItemStack> bullets = bullets(revolver);
        NonNullList<ItemStack> cycled = NonNullList.withSize(bullets.size(), ItemStack.EMPTY);
        int offset = forward ? -1 : 1;
        for (int i = 0; i < bullets.size(); i++) cycled.set((i + offset + bullets.size()) % bullets.size(), bullets.get(i));
        setBullets(revolver, cycled, false);
    }

    @Override
    public void onScrollwheel(ItemStack stack, Player player, boolean forward) {
        rotateCylinder(stack, forward);
        player.getInventory().setChanged();
    }

    @Override
    public boolean switchesByKey() {
        return false;
    }

    // ── o disparo ───────────────────────────────────────────────────────────────────────────────

    /** {@code getMaxShootCooldown}: 15 tiques, vezes a cadência. */
    public static int shootCooldown(ItemStack revolver) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(revolver);
        float cooldown = upgrades.has(ToolUpgrades.COOLDOWN) ? upgrades.getFloat(ToolUpgrades.COOLDOWN) : 1.0F;
        return (int) Math.ceil(15.0F * cooldown);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack revolver = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) openCylinder(serverPlayer, hand);
            return InteractionResult.SUCCESS;
        }
        if (player.getAttackStrengthScale(1.0F) < 1.0F) return InteractionResult.PASS;
        if (player.getCooldowns().isOnCooldown(revolver)) return InteractionResult.PASS;
        NonNullList<ItemStack> bullets = bullets(revolver);
        if (bullets.stream().noneMatch(stack -> stack.getItem() instanceof BulletItem) && useSpeedloader(level, player, revolver, bullets)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack chamber = bullets.getFirst();
        if (chamber.getItem() instanceof BulletItem bulletItem) {
            if (level instanceof ServerLevel server) {
                float noise = fireProjectile(server, player, revolver, bulletItem, chamber);
                bullets.set(0, bulletItem.type().casing(chamber).copy());
                attractEnemies(player, 64.0F * noise);
                if (noise > 0.2F) player.gameEvent(noise > 0.5F ? GameEvent.EXPLODE : GameEvent.PROJECTILE_SHOOT);
            }
        } else {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (!level.isClientSide()) {
            setBullets(revolver, bullets, false);
            rotateCylinder(revolver, true);
            player.getInventory().setChanged();
        }
        player.getCooldowns().addCooldown(revolver, shootCooldown(revolver));
        return InteractionResult.SUCCESS;
    }

    /**
     * {@code useSpeedloader}: o primeiro carregador rápido com cartucho no inventário enche o tambor (as cápsulas que
     * estavam nele caem no chão), fica vazio, e o revólver passa 3 segundos na recarga, sem disparar.
     */
    public static boolean useSpeedloader(Level level, Player player, ItemStack revolver, NonNullList<ItemStack> bullets) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!(stack.getItem() instanceof SpeedloaderItem speedloader) || SpeedloaderItem.isEmpty(stack)) continue;
            if (!level.isClientSide()) {
                for (ItemStack old : bullets) {
                    if (!old.isEmpty()) level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(), player.getZ(), old));
                }
                setBullets(revolver, speedloader.loadedBullets(stack), true);
                SpeedloaderItem.setBullets(stack, List.of());
                inventory.setChanged();
            } else {
                // no IE o som vem na mensagem de volta, só para quem recarregou
                player.playSound(RELOAD, 1.0F, 1.0F);
            }
            revolver.set(SWComponents.REVOLVER_COOLDOWN.get(), new Cooldowns(60, cooldowns(revolver).fire()));
            player.getCooldowns().addCooldown(revolver, 60);
            return true;
        }
        return false;
    }

    @Override
    public boolean canZoom(ItemStack stack, Player player) {
        return UpgradeableTool.upgrades(stack).has(ToolUpgrades.SCOPE);
    }

    @Override
    public float[] zoomSteps(ItemStack stack, Player player) {
        return ZOOM_STEPS;
    }

    /**
     * {@code fireProjectile}: um projétil (ou um cone de vários, com espalhamento gaussiano de 0,1) dos olhos de quem
     * atira, e o som do cartucho com o volume do barulho (metade do padrão). Devolve o barulho.
     */
    public static float fireProjectile(ServerLevel level, LivingEntity shooter, ItemStack revolver, BulletItem bulletItem, ItemStack bullet) {
        Player player = shooter instanceof Player p ? p : null;
        Vec3 look = shooter.getLookAngle();
        ToolUpgrades upgrades = UpgradeableTool.upgrades(revolver);
        boolean electro = upgrades.has(ToolUpgrades.ELECTRO);
        Bullet type = bulletItem.type();
        int count = type.projectileCount(player);
        if (count == 1) {
            level.addFreshEntity(bulletItem.createBullet(level, player, shooter.getEyePosition(), look, bullet, electro));
        } else {
            for (int i = 0; i < count; i++) {
                Vec3 direction = look.add(shooter.getRandom().nextGaussian() * 0.1, shooter.getRandom().nextGaussian() * 0.1,
                        shooter.getRandom().nextGaussian() * 0.1);
                level.addFreshEntity(bulletItem.createBullet(level, player, shooter.getEyePosition(), direction, bullet, electro));
            }
        }
        float noise = (upgrades.has(ToolUpgrades.NOISE) ? upgrades.getFloat(ToolUpgrades.NOISE) : 1.0F) / 2.0F;
        SoundEvent sound = type.sound() != null ? type.sound() : FIRE;
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), sound, SoundSource.PLAYERS, noise, 1.0F);
        return noise;
    }

    /** {@code Utils.attractEnemies}: os monstros na caixa viram para quem fez barulho e passam a persegui-lo. */
    public static void attractEnemies(LivingEntity target, float radius) {
        AABB box = new AABB(target.getX() - radius, target.getY() - radius, target.getZ() - radius,
                target.getX() + radius, target.getY() + radius, target.getZ() + radius);
        for (Monster mob : target.level().getEntitiesOfClass(Monster.class, box)) {
            mob.setTarget(target);
            mob.lookAt(target, 180.0F, 0.0F);
        }
    }

    public static void openCylinder(ServerPlayer player, InteractionHand hand) {
        ItemStack revolver = player.getItemInHand(hand);
        player.openMenu(new ExtendedMenuProvider<InteractionHand>() {
            @Override
            public InteractionHand getScreenOpeningData(ServerPlayer opener) {
                return hand;
            }

            @Override
            public Component getDisplayName() {
                return revolver.getHoverName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return new RevolverMenu(containerId, inventory, hand);
            }
        });
    }

    /** As esperas do disparo e da recarga contam para baixo a cada tique ({@code REVOLVER_COOLDOWN}). */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        Cooldowns cooldowns = cooldowns(stack);
        if (cooldowns.reload() > 0 || cooldowns.fire() > 0) {
            Cooldowns next = new Cooldowns(Math.max(cooldowns.reload() - 1, 0), Math.max(cooldowns.fire() - 1, 0));
            if (next.equals(Cooldowns.NONE)) stack.remove(SWComponents.REVOLVER_COOLDOWN.get());
            else stack.set(SWComponents.REVOLVER_COOLDOWN.get(), next);
        }
    }

    // ── o golpe e os atributos ──────────────────────────────────────────────────────────────────

    /**
     * {@code getDefaultAttributeModifiers}: com baioneta, golpe de espada de ferro; velocidade e sorte das melhorias nas
     * duas mãos.
     */
    public static void refreshAttributes(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        float melee = upgrades.getFloat(ToolUpgrades.MELEE);
        if (melee != 0.0F) {
            builder.add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
            builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, melee, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        float speed = upgrades.getFloat(ToolUpgrades.SPEED);
        if (speed != 0.0F) {
            builder.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPEED_ID, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.HAND);
        }
        float luck = upgrades.getFloat(ToolUpgrades.LUCK);
        if (luck != 0.0F) {
            builder.add(Attributes.LUCK, new AttributeModifier(LUCK_ID, luck, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND);
        }
        ItemAttributeModifiers modifiers = builder.build();
        if (modifiers.modifiers().isEmpty()) stack.remove(DataComponents.ATTRIBUTE_MODIFIERS);
        else stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
    }

    // ── a dica ──────────────────────────────────────────────────────────────────────────────────

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("desc.industrialnexus.steelworks.flavour.revolver").withStyle(ChatFormatting.GRAY));
        for (Map.Entry<RevolverPerk, Double> entry : perks(stack).perks().entrySet()) {
            tooltip.accept(Component.literal("  ").append(entry.getKey().display(entry.getValue())));
        }
    }

    /** O tambor desenhado na dica, com os cartuchos ({@code RevolverServerTooltip}). */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return Optional.of(new Cylinder(bullets(stack), bulletCount(stack)));
    }

    /** O que a dica e o mostrador desenham: os cartuchos e quantas câmaras há. */
    public record Cylinder(NonNullList<ItemStack> bullets, int count) implements TooltipComponent {}

    /** {@code RevolverCooldowns}: os tiques que faltam da recarga (o carregador rápido) e do disparo. */
    public record Cooldowns(int reload, int fire) {
        public static final Cooldowns NONE = new Cooldowns(0, 0);
        public static final com.mojang.serialization.Codec<Cooldowns> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(
                instance -> instance.group(
                        com.mojang.serialization.Codec.INT.optionalFieldOf("reload", 0).forGetter(Cooldowns::reload),
                        com.mojang.serialization.Codec.INT.optionalFieldOf("fire", 0).forGetter(Cooldowns::fire)
                ).apply(instance, Cooldowns::new));
        public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Cooldowns> STREAM_CODEC =
                net.minecraft.network.codec.StreamCodec.composite(
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Cooldowns::reload,
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Cooldowns::fire, Cooldowns::new);
    }
}
