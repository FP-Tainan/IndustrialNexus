package net.industrialnexus.steelworks.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.industrialnexus.energy.content.item.EnergyItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O escudo de placas pesadas ({@code IEShieldItem} do IE): bloqueia como o escudo de madeira, com 1.024 de durabilidade,
 * conserta-se com aço e leva duas melhorias na prancheta. A lâmpada de clarão ofusca quem está à frente ao aparar um
 * golpe; os emissores de choque dão choque em quem bate de perto e desmancham os projéteis; os dois esfriam 40 tiques,
 * gastando 10 Flux por tique da carga de 3.200 que só têm com uma delas. A luva magnética deixa a tecla trazer o escudo
 * do inventário para a mão esquerda.
 */
public class PlatedShieldItem extends Item implements UpgradeableTool, EnergyItem {
    public static final String TYPE = "SHIELD";
    /** O tempo de recarga do clarão e do choque ({@code new Cooldown(40)}). */
    public static final int COOLDOWN = 40;
    /** {@code getMaxEnergyStored}: 3.200 Flux com o clarão ou o choque, nada sem eles. */
    public static final long CAPACITY = Voltages.energy(3_200);
    /** O que um tique de recarga gasta. */
    public static final long RECHARGE = Voltages.energy(10);

    public PlatedShieldItem(Properties properties) {
        super(properties.durability(1024).repairable(SWMaterials.STEEL_INGOTS).equippableUnswappable(EquipmentSlot.OFFHAND)
                // {@code canPerformAction(DEFAULT_SHIELD_ACTIONS)}: o bloqueio do escudo de madeira, que na 26.4 é dado
                .delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(0.25F, 1.0F,
                        List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                        new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
                        Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                        Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK)))
                .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK));
    }

    // ── prancheta ────────────────────────────────────────────────────────────────────────────

    @Override
    public String upgradeType() {
        return TYPE;
    }

    @Override
    public int toolSlots() {
        return 2;
    }

    @Override
    public List<Spec> workbenchSlots(ItemStack tool) {
        return List.of(new Spec(80, 32, stack -> true, TYPE), new Spec(100, 32, stack -> true, TYPE));
    }

    // ── energia ──────────────────────────────────────────────────────────────────────────────

    @Override
    public long energyCapacity(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        return upgrades.has(ToolUpgrades.FLASH) || upgrades.has(ToolUpgrades.SHOCK) ? CAPACITY : 0L;
    }

    @Override
    public long transferLimit(ItemStack stack) {
        return energyCapacity(stack);
    }

    @Override
    public int voltage(ItemStack stack) {
        return Voltages.LOW;
    }

    @Override
    public boolean canCharge(ItemStack stack) {
        return energyCapacity(stack) > 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        long capacity = energyCapacity(stack);
        if (capacity > 0) {
            String stored = EnergyItems.getStored(stack) / Voltages.energy(1) + "/" + capacity / Voltages.energy(1);
            tooltip.accept(Component.translatable("desc.industrialnexus.info.energyStored", stored).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Encantado ou não, não brilha ({@code isFoil}). */
    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    // ── recarga ──────────────────────────────────────────────────────────────────────────────

    /** O tempo que falta para o clarão ou o choque voltarem ({@code Cooldown.remainingCooldown}). */
    public static int cooldown(ItemStack stack, String effect) {
        return UpgradeableTool.upgrades(stack).getInt(effect);
    }

    /**
     * Fora da mão, ou na mão sem aparar, o clarão e o choque esfriam um tique por vez, cada um gastando 10 Flux; sem
     * carga, ficam parados.
     */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        boolean inHand = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
        boolean blocking = owner instanceof LivingEntity living && living.isBlocking();
        if (inHand && blocking) return;
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        boolean changed = false;
        for (String effect : List.of(ToolUpgrades.FLASH, ToolUpgrades.SHOCK)) {
            int remaining = upgrades.getInt(effect);
            if (upgrades.has(effect) && remaining > 0 && EnergyItems.getStored(stack) >= RECHARGE) {
                EnergyItems.setStored(stack, EnergyItems.getStored(stack) - RECHARGE);
                upgrades = upgrades.set(effect, remaining - 1);
                changed = true;
            }
        }
        if (changed) stack.set(SWComponents.TOOL_UPGRADES.get(), upgrades);
    }

    // ── o golpe aparado ──────────────────────────────────────────────────────────────────────

    /**
     * {@code onLivingAttacked} do IE: o jogador que apara com este escudo um golpe de 3 ou mais, vindo da frente
     * ({@code canBlockDamageSource}: aparando, sem ignorar armadura, de um lugar à frente no plano), aciona as melhorias.
     * Chamado onde o NeoForge solta {@code LivingDamageEvent.Pre}, com o dano de antes do escudo. Devolve se o dano
     * deve ir a zero ({@code setNewDamage(0)}: o projétil desmanchado pelo choque).
     */
    public static boolean onAttacked(Player player, DamageSource source, float originalDamage) {
        ItemStack active = player.getUseItem();
        if (active.isEmpty() || !(active.getItem() instanceof PlatedShieldItem shield) || originalDamage < 3.0F) return false;
        if (!canBlockDamageSource(player, source)) return false;
        return shield.hitShield(active, player, source);
    }

    /** {@code Utils.canBlockDamageSource}. */
    public static boolean canBlockDamageSource(LivingEntity entity, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR) || !entity.isBlocking()) return false;
        Vec3 from = source.getSourcePosition();
        if (from == null) return false;
        Vec3 view = entity.getViewVector(1.0F);
        Vec3 toEntity = from.vectorTo(entity.position()).normalize();
        toEntity = new Vec3(toEntity.x, 0.0, toEntity.z);
        return toEntity.dot(view) < 0.0;
    }

    /**
     * {@code hitShield}: o clarão em cone à frente e o choque, cada um com a sua recarga. Devolve se desmanchou um
     * projétil, que então não fere.
     */
    public boolean hitShield(ItemStack stack, Player player, DamageSource source) {
        boolean vaporized = false;
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        Level level = player.level();
        if (upgrades.has(ToolUpgrades.FLASH) && upgrades.getInt(ToolUpgrades.FLASH) <= 0) {
            Vec3 look = player.getLookAngle();
            for (LivingEntity target : targetsInCone(level, player.position().subtract(look), look.scale(9.0), 1.57079F, 0.5F)) {
                if (player.equals(target)) continue;
                target.addEffect(new MobEffectInstance(SWEffects.flashed(), 100, 1));
                if (target instanceof Mob mob) mob.setTarget(null);
            }
            upgrades = upgrades.set(ToolUpgrades.FLASH, COOLDOWN);
        }
        if (upgrades.has(ToolUpgrades.SHOCK) && upgrades.getInt(ToolUpgrades.SHOCK) <= 0) {
            boolean shocked = false;
            if (source.is(DamageTypeTags.IS_PROJECTILE) && source.getDirectEntity() != null) {
                source.getDirectEntity().discard();
                vaporized = true;
                shocked = true;
            }
            if (source.getEntity() instanceof LivingEntity attacker && attacker.distanceToSqr(player) < 4.0 && level instanceof ServerLevel server) {
                // {@code causeTeslaDamage(level, 1, true)}: o choque fraco da bobina, que o traje de Faraday anula
                float damage = ElectricEquipment.strike(attacker, 1.0F, ElectricEquipment.TESLA_LOW);
                if (damage > 0.0F) attacker.hurtServer(server, server.damageSources().source(TeslaCoilBlockEntity.TESLA), damage);
                shocked = true;
            }
            if (shocked) {
                upgrades = upgrades.set(ToolUpgrades.SHOCK, COOLDOWN);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), RailgunItem.SPARK, SoundSource.BLOCKS, 2.5F,
                        0.5F + level.getRandom().nextFloat());
            }
        }
        stack.set(SWComponents.TOOL_UPGRADES.get(), upgrades);
        return vaporized;
    }

    /**
     * {@code Utils.getTargetsInCone}: os vivos num cone que sai de {@code start} na direção {@code dir} (o comprimento é o
     * alcance), com a abertura {@code spreadAngle}, sem os que estão a menos de {@code truncationLength} da ponta.
     */
    public static List<LivingEntity> targetsInCone(Level level, Vec3 start, Vec3 dir, float spreadAngle, float truncationLength) {
        double length = dir.length();
        Vec3 dirNorm = dir.normalize();
        double radius = Math.tan(spreadAngle / 2.0F) * length;
        Vec3 endLow = start.add(dir).subtract(radius, radius, radius);
        Vec3 endHigh = start.add(dir).add(radius, radius, radius);
        AABB box = new AABB(Math.min(start.x, Math.min(endLow.x, endHigh.x)), Math.min(start.y, Math.min(endLow.y, endHigh.y)),
                Math.min(start.z, Math.min(endLow.z, endHigh.z)), Math.max(start.x, Math.max(endLow.x, endHigh.x)),
                Math.max(start.y, Math.max(endLow.y, endHigh.y)), Math.max(start.z, Math.max(endLow.z, endHigh.z)));
        List<LivingEntity> list = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, box));
        list.removeIf(e -> !isPointInCone(dirNorm, radius, length, truncationLength, e.position().subtract(start)));
        return list;
    }

    /** {@code Utils.isPointInCone}. */
    public static boolean isPointInCone(Vec3 normDirection, double radius, double length, float truncationLength, Vec3 relativePoint) {
        double projectedDist = relativePoint.dot(normDirection);
        if (projectedDist < truncationLength || projectedDist > length) return false;
        double radiusAtDist = projectedDist / length * radius;
        Vec3 orth = relativePoint.subtract(normDirection.scale(projectedDist));
        return orth.lengthSqr() < radiusAtDist * radiusAtDist;
    }

    // ── a luva magnética ─────────────────────────────────────────────────────────────────────

    /** {@code PrevSlot}: a casa de onde a luva tirou o escudo, ou -1. */
    public static int prevSlot(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        return upgrades.has(ToolUpgrades.MAGNET) ? upgrades.getInt(ToolUpgrades.MAGNET) : -1;
    }

    public static boolean hasMagnet(ItemStack stack) {
        return stack.getItem() instanceof PlatedShieldItem && UpgradeableTool.upgrades(stack).has(ToolUpgrades.MAGNET);
    }

    /**
     * {@code MessageMagnetEquip}: com uma casa, o escudo dela vai para a mão esquerda (o que estava lá vai para a casa) e
     * guarda a casa; com -1, o escudo da mão esquerda volta para a casa guardada.
     */
    public static void magnetEquip(Player player, int fetchSlot) {
        ItemStack held = player.getOffhandItem();
        var items = player.getInventory().getNonEquipmentItems();
        if (fetchSlot >= 0) {
            if (fetchSlot >= items.size()) return;
            ItemStack stack = items.get(fetchSlot);
            if (hasMagnet(stack)) {
                stack.set(SWComponents.TOOL_UPGRADES.get(), UpgradeableTool.upgrades(stack).set(ToolUpgrades.MAGNET, fetchSlot));
                items.set(fetchSlot, held);
                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, stack);
            }
        } else {
            int prev = prevSlot(held);
            if (hasMagnet(held) && prev >= 0 && prev < items.size()) {
                held.set(SWComponents.TOOL_UPGRADES.get(), UpgradeableTool.upgrades(held).set(ToolUpgrades.MAGNET, -1));
                ItemStack stack = items.get(prev);
                items.set(prev, held);
                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, stack);
            }
        }
    }
}
