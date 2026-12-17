package net.industrialnexus.storage.item;

import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.energy.content.item.ElectricItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.storage.registry.ASItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Canhão de Matéria: dispara em linha reta uma Esfera de Matéria do inventário, gastando carga. Acerta a primeira
 * criatura no caminho, até 32 blocos, e para em blocos sólidos. Não quebra blocos.
 */
public class MatterCannonItem extends ElectricItem {
    public static final long CAPACITY = EnergyUnits.fromCWh(8_000);
    public static final long SHOT_ENERGY = EnergyUnits.fromCWh(100);
    public static final double RANGE = 32.0;
    public static final float DAMAGE = 12.0F;
    public static final int COOLDOWN = 20;

    public MatterCannonItem(Properties properties) {
        super(properties, CAPACITY, 20_000, 220);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (EnergyItems.getStored(stack) < SHOT_ENERGY) {
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.matter_cannon.no_charge"));
            return InteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild && !takeAmmo(player)) {
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.matter_cannon.no_ammo"));
            return InteractionResult.FAIL;
        }
        EnergyItems.use(stack, SHOT_ENERGY);
        fire(server, player);
        player.getCooldowns().addCooldown(stack, COOLDOWN);
        return InteractionResult.SUCCESS;
    }

    private static boolean takeAmmo(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack ammo = player.getInventory().getItem(slot);
            if (ammo.is(ASItems.MATTER_BALL.get())) {
                ammo.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Dispara da altura dos olhos, na direção do olhar; devolve quem foi atingido, se alguém. */
    public static @Nullable LivingEntity fire(ServerLevel level, LivingEntity shooter) {
        Vec3 start = shooter.getEyePosition();
        Vec3 end = start.add(shooter.getLookAngle().scale(RANGE));
        HitResult wall = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        LivingEntity target = null;
        double nearest = Double.MAX_VALUE;
        for (Entity entity : level.getEntities(shooter, new AABB(start, end).inflate(1.0), candidate -> candidate instanceof LivingEntity && candidate.isAlive())) {
            Vec3 hit = entity.getBoundingBox().inflate(0.3).clip(start, end).orElse(null);
            if (hit == null) continue;
            double distance = hit.distanceToSqr(start);
            if (distance < nearest) {
                nearest = distance;
                target = (LivingEntity) entity;
            }
        }
        Vec3 stop = target == null ? end : start.add(end.subtract(start).normalize().scale(Math.sqrt(nearest)));
        Vec3 step = stop.subtract(start);
        int points = Math.max(1, (int) (step.length() * 2));
        for (int i = 1; i <= points; i++) {
            Vec3 at = start.add(step.scale(i / (double) points));
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, shooter.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 0.6F);
        if (target != null) {
            target.hurtServer(level, shooter instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(shooter), DAMAGE);
        }
        return target;
    }
}
