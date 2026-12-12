package net.industrialnexus.steelworks.item;

import java.util.List;
import java.util.function.Consumer;

import net.industrialnexus.energy.content.item.EnergyItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.RailgunShot;
import net.industrialnexus.steelworks.item.railgun.RailgunProjectile;
import net.industrialnexus.steelworks.item.railgun.RailgunProjectiles;
import net.industrialnexus.steelworks.item.tool.ScrollwheelTool;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.item.tool.ZoomTool;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * O canhão elétrico ({@code RailgunItem} do IE): segura-se o uso até a carga chegar a 99 e, ao soltar, dispara a
 * munição achada no inventário, gastando 800 Flux dos 8.000 que guarda. A carga leva 2 segundos, metade com os
 * dissipadores. A munição vem da última casa usada; se ela acabou, da outra mão, da mão do canhão e depois do
 * inventário em ordem; agachado, a rodinha (ou a tecla de troca) passa à seguinte. Com a luneta, faz zoom.
 */
public class RailgunItem extends Item implements UpgradeableTool, ScrollwheelTool, ZoomTool, EnergyItem {
    public static final String TYPE = "RAILGUN";
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("railgun"));
    public static final ResourceKey<DamageType> DAMAGE_TURRET = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("railgun_turret"));
    /** {@code railgun_damage}: o multiplicador do dano de toda munição. */
    public static final double DAMAGE_MODIFIER = 1.0;
    /** {@code getMaxEnergyStored}: 8.000 Flux. */
    public static final long CAPACITY = Voltages.energy(8_000);
    /** {@code railgun_consumption}: 800 Flux por disparo. */
    public static final long CONSUMPTION = Voltages.energy(800);
    public static final int USE_DURATION = 72_000;

    public static final SoundEvent CHARGE_FAST = SoundEvent.createVariableRangeEvent(Steelworks.id("charge_fast"));
    public static final SoundEvent CHARGE_SLOW = SoundEvent.createVariableRangeEvent(Steelworks.id("charge_slow"));
    public static final SoundEvent SPARK = SoundEvent.createVariableRangeEvent(Steelworks.id("spark"));
    public static final SoundEvent FIRE = SoundEvent.createVariableRangeEvent(Steelworks.id("railgun_fire"));

    private static final float[] ZOOM_STEPS = {0.1F, 0.15625F, 0.2F, 0.25F, 0.3125F, 0.4F, 0.5F, 0.625F};

    public RailgunItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    // ── prancheta ────────────────────────────────────────────────────────────────────────────

    @Override
    public String upgradeType() {
        return TYPE;
    }

    @Override
    public int toolSlots() {
        return 3;
    }

    @Override
    public List<Spec> workbenchSlots(ItemStack tool) {
        return List.of(new Spec(80, 32, stack -> true, TYPE), new Spec(100, 32, stack -> true, TYPE));
    }

    // ── energia ──────────────────────────────────────────────────────────────────────────────

    @Override
    public long energyCapacity(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public long transferLimit(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public int voltage(ItemStack stack) {
        return Voltages.LOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        String stored = EnergyItems.getStored(stack) / Voltages.energy(1) + "/" + CAPACITY / Voltages.energy(1);
        tooltip.accept(Component.translatable("desc.industrialnexus.info.energyStored", stored).withStyle(ChatFormatting.GRAY));
    }

    // ── carga e disparo ──────────────────────────────────────────────────────────────────────

    /** {@code getChargeTime}: 40 tiques, divididos por 1 mais a velocidade das melhorias. */
    public static int chargeTime(ItemStack railgun) {
        return (int) (40.0F / (1.0F + UpgradeableTool.upgrades(railgun).getFloat(ToolUpgrades.SPEED)));
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return USE_DURATION;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (EnergyItems.getStored(stack) >= CONSUMPTION && !findAmmo(stack, player).isEmpty()) {
            player.startUsingItem(hand);
            playChargeSound(player, stack);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /** O zumbido da carga: o rápido se ela leva até 1 segundo. */
    public static void playChargeSound(LivingEntity user, ItemStack railgun) {
        user.level().playSound(null, user.getX(), user.getY(), user.getZ(), chargeTime(railgun) <= 20 ? CHARGE_FAST : CHARGE_SLOW,
                SoundSource.PLAYERS, 1.5F, 1.0F);
    }

    /** Carregado, solta faíscas de vez em quando enquanto espera. */
    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksRemaining) {
        int inUse = getUseDuration(stack, user) - ticksRemaining;
        if (inUse > chargeTime(stack) && inUse % 20 == user.getRandom().nextInt(20)) {
            user.level().playSound(null, user.getX(), user.getY(), user.getZ(), SPARK, SoundSource.PLAYERS,
                    0.8F + 0.2F * user.getRandom().nextFloat(), 0.5F + 0.5F * user.getRandom().nextFloat());
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int ticksRemaining) {
        if (level.isClientSide() || !(user instanceof Player player)) return false;
        int inUse = getUseDuration(stack, user) - ticksRemaining;
        if (inUse < chargeTime(stack) || EnergyItems.getStored(stack) < CONSUMPTION) return false;
        ItemStack ammo = findAmmo(stack, player);
        if (ammo.isEmpty()) return false;
        fireProjectile(stack, level, user, ammo.split(1));
        EnergyItems.setStored(stack, EnergyItems.getStored(stack) - CONSUMPTION);
        return true;
    }

    /** {@code fireProjectile}: o tiro a 20 blocos por tique, sem desvio, trocado pelo da munição se ela tiver um. */
    public static Entity fireProjectile(ItemStack railgun, Level level, LivingEntity user, ItemStack ammo) {
        RailgunProjectile properties = RailgunProjectiles.get(ammo);
        Entity shot = new RailgunShot(level, user, 20.0F, 0.0F, ammo);
        if (properties != null) shot = properties.projectile(user instanceof Player player ? player : null, ammo, shot);
        level.playSound(null, user.getX(), user.getY(), user.getZ(), FIRE, SoundSource.PLAYERS, 1.0F, 0.5F + 0.5F * user.getRandom().nextFloat());
        if (!level.isClientSide()) level.addFreshEntity(shot);
        return shot;
    }

    // ── munição ──────────────────────────────────────────────────────────────────────────────

    public static boolean isAmmo(ItemStack stack) {
        return !stack.isEmpty() && RailgunProjectiles.get(stack) != null;
    }

    /**
     * {@code findAmmo}: a casa guardada, se ainda tiver munição; senão a outra mão (casa 0), a mão do canhão (casa 1) e o
     * inventário (casa 2 em diante). Como no IE, a casa 0 é lida depois como a mão principal e a 1 como a outra.
     */
    public static ItemStack findAmmo(ItemStack railgun, Player player) {
        Integer lastSlot = railgun.get(SWComponents.RAILGUN_AMMO_SLOT.get());
        if (lastSlot != null) {
            ItemStack ammo = findAmmoInSlot(player, lastSlot);
            if (!ammo.isEmpty()) return ammo;
        }
        if (isAmmo(player.getItemInHand(InteractionHand.OFF_HAND))) {
            railgun.set(SWComponents.RAILGUN_AMMO_SLOT.get(), 0);
            return player.getItemInHand(InteractionHand.OFF_HAND);
        }
        if (isAmmo(player.getItemInHand(InteractionHand.MAIN_HAND))) {
            railgun.set(SWComponents.RAILGUN_AMMO_SLOT.get(), 1);
            return player.getItemInHand(InteractionHand.MAIN_HAND);
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isAmmo(stack)) {
                railgun.set(SWComponents.RAILGUN_AMMO_SLOT.get(), 2 + i);
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack findAmmoInSlot(Player player, int slot) {
        ItemStack ammo = ItemStack.EMPTY;
        if (slot == 0 || slot == 1) ammo = player.getItemInHand(slot == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        else if (slot > 1 && slot - 2 < player.getInventory().getContainerSize()) ammo = player.getInventory().getItem(slot - 2);
        return isAmmo(ammo) ? ammo : ItemStack.EMPTY;
    }

    private static boolean checkAmmoSlot(ItemStack railgun, Player player, int slot) {
        if (findAmmoInSlot(player, slot).isEmpty()) return false;
        railgun.set(SWComponents.RAILGUN_AMMO_SLOT.get(), slot);
        player.getInventory().setChanged();
        return true;
    }

    /** A próxima casa com munição, para frente ou para trás, dando a volta. */
    @Override
    public void onScrollwheel(ItemStack stack, Player player, boolean forward) {
        int slot = stack.getOrDefault(SWComponents.RAILGUN_AMMO_SLOT.get(), 0);
        int count = player.getInventory().getContainerSize() + 2;
        if (forward) {
            for (int i = 1; i < count; i++) {
                if (checkAmmoSlot(stack, player, (slot + i) % count)) return;
            }
        } else {
            for (int i = count - 1; i >= 1; i--) {
                if (checkAmmoSlot(stack, player, (slot + i) % count)) return;
            }
        }
    }

    // ── luneta ───────────────────────────────────────────────────────────────────────────────

    @Override
    public boolean canZoom(ItemStack stack, Player player) {
        return UpgradeableTool.upgrades(stack).has(ToolUpgrades.SCOPE);
    }

    @Override
    public float[] zoomSteps(ItemStack stack, Player player) {
        return ZOOM_STEPS;
    }
}
