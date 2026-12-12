package net.industrialnexus.steelworks.entity;

import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

/**
 * O tiro teleguiado ({@code RevolvershotHomingEntity}): passados 5 tiques, a cada tique vira um quarto do caminho para o
 * ser vivo mais perto num raio de 20 blocos que não seja aliado de quem atirou, mirando no meio da altura dele.
 */
public class RevolverShotHoming extends RevolverShot {
    protected int trackCountdown = 5;
    protected double redirectionSpeed = 0.25;
    /** Quem a matilha manda perseguir: o que o cartucho grande acertou. */
    public @Nullable LivingEntity targetOverride;

    public RevolverShotHoming(EntityType<? extends RevolverShotHoming> type, Level level) {
        super(type, level);
    }

    protected RevolverShotHoming(EntityType<? extends RevolverShotHoming> type, Level level, double x, double y, double z, double ax, double ay,
                                 double az, ItemStack bullet) {
        super(type, level, x, y, z, ax, ay, az, bullet);
    }

    protected RevolverShotHoming(EntityType<? extends RevolverShotHoming> type, Level level, LivingEntity shooter, double ax, double ay, double az,
                                 ItemStack bullet) {
        super(type, level, shooter, ax, ay, az, bullet);
    }

    public RevolverShotHoming(Level level, double x, double y, double z, double ax, double ay, double az, ItemStack bullet) {
        this(SWEntities.REVOLVER_SHOT_HOMING.get(), level, x, y, z, ax, ay, az, bullet);
    }

    public RevolverShotHoming(Level level, LivingEntity shooter, double ax, double ay, double az, ItemStack bullet) {
        this(SWEntities.REVOLVER_SHOT_HOMING.get(), level, shooter, ax, ay, az, bullet);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount > this.trackCountdown) {
            LivingEntity target = homingTarget();
            if (target != null) {
                Vec3 old = this.getDeltaMovement();
                double keep = 1.0 - this.redirectionSpeed;
                this.setDeltaMovement(new Vec3(old.x * keep + (target.getX() - this.getX()) * this.redirectionSpeed,
                        old.y * keep + (target.getY() + target.getBbHeight() / 2.0F - this.getY()) * this.redirectionSpeed,
                        old.z * keep + (target.getZ() - this.getZ()) * this.redirectionSpeed).normalize());
            }
        }
    }

    /** {@code getTarget}: o alvo dado, se ainda vivo; senão o mais perto dos que não são aliados de quem atirou. */
    public @Nullable LivingEntity homingTarget() {
        if (this.targetOverride != null && this.targetOverride.isAlive()) return this.targetOverride;
        double r = 20.0;
        AABB box = new AABB(this.getX() - r, this.getY() - r, this.getZ() - r, this.getX() + r, this.getY() + r, this.getZ() + r);
        Entity shooter = this.getOwner();
        Predicate<LivingEntity> valid = shooter != null ? e -> !isAllied(shooter, e) : e -> true;
        LivingEntity target = null;
        for (LivingEntity candidate : this.level().getEntitiesOfClass(LivingEntity.class, box, valid)) {
            if (target == null || candidate.distanceToSqr(this) < target.distanceToSqr(this)) target = candidate;
        }
        return target;
    }

    /** {@code PlayerUtils.isAllied}: o próprio, quem é do mesmo time, e os bichos dele ou do time dele. */
    public static boolean isAllied(Entity instance, Entity target) {
        if (instance.equals(target)) return true;
        PlayerTeam team = instance.getTeam();
        if (team != null && team.isAlliedTo(target.getTeam())) return true;
        if (!(target instanceof OwnableEntity ownable)) return false;
        LivingEntity owner = ownable.getOwner();
        if (owner == null) return false;
        return instance.equals(owner) || team != null && team.isAlliedTo(owner.getTeam());
    }
}
