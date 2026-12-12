package net.industrialnexus.steelworks.entity.illager;

import java.util.EnumSet;

import net.industrialnexus.steelworks.item.RailgunItem;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A mira do Fuzileiro ({@code RailgunAttackGoal} do IE, irmã da da besta): chega a 8 blocos do alvo, começa a carregar,
 * espera a carga e mais 1 a 2 segundos, e atira uma vareta de aço quando o vê; depois, 2 segundos de descanso.
 */
public class RailgunAttackGoal<T extends Fusilier> extends Goal {
    public static final UniformInt PATHFINDING_DELAY_RANGE = TimeUtil.rangeOfSeconds(1, 2);
    private final T mob;
    private State state = State.COOLDOWN;
    private final double speedModifier;
    private final float attackRadiusSqr;
    private int seeTime;
    private int attackDelay;
    private int cooldownDelay;
    private int updatePathDelay;

    public RailgunAttackGoal(T mob, double speedModifier, float attackRadius) {
        this.mob = mob;
        this.speedModifier = speedModifier;
        this.attackRadiusSqr = attackRadius * attackRadius;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.isValidTarget() && this.isHoldingRailgun();
    }

    private boolean isHoldingRailgun() {
        return this.mob.isHolding(stack -> stack.getItem() instanceof RailgunItem);
    }

    @Override
    public boolean canContinueToUse() {
        return this.isValidTarget() && (this.canUse() || !this.mob.getNavigation().isDone()) && this.isHoldingRailgun();
    }

    private boolean isValidTarget() {
        return this.mob.getTarget() != null && this.mob.getTarget().isAlive();
    }

    @Override
    public void stop() {
        super.stop();
        this.mob.setAggressive(false);
        this.mob.setTarget(null);
        this.seeTime = 0;
        if (this.mob.isUsingItem()) {
            this.mob.stopUsingItem();
            this.mob.setAimingRailgun(false);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) return;
        boolean hasLineOfSight = this.mob.getSensing().hasLineOfSight(target);
        boolean hasBeenSeeing = this.seeTime > 0;
        if (hasLineOfSight != hasBeenSeeing) this.seeTime = 0;
        if (hasLineOfSight) this.seeTime++;
        else this.seeTime--;

        double distSqr = this.mob.distanceToSqr(target);
        boolean shouldMove = (distSqr > this.attackRadiusSqr || this.seeTime < 5) && this.attackDelay == 0;
        if (shouldMove) {
            if (--this.updatePathDelay <= 0) {
                this.mob.getNavigation().moveTo(target, this.canRun() ? this.speedModifier : this.speedModifier * 0.5);
                this.updatePathDelay = PATHFINDING_DELAY_RANGE.sample(this.mob.getRandom());
            }
        } else {
            this.updatePathDelay = 0;
            this.mob.getNavigation().stop();
        }

        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        switch (this.state) {
            case COOLDOWN -> {
                if (!shouldMove && --this.cooldownDelay <= 0) {
                    // {@code ProjectileUtil.getWeaponHoldingHand}: a principal se o canhão está nela
                    this.mob.startUsingItem(this.mob.getMainHandItem().getItem() instanceof RailgunItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
                    RailgunItem.playChargeSound(this.mob, this.mob.getUseItem());
                    this.state = State.CHARGING;
                    this.mob.setAimingRailgun(true);
                }
            }
            case CHARGING -> {
                if (!this.mob.isUsingItem()) this.state = State.COOLDOWN;
                if (this.mob.getTicksUsingItem() >= RailgunItem.chargeTime(this.mob.getUseItem())) {
                    this.state = State.CHARGED;
                    this.attackDelay = 20 + this.mob.getRandom().nextInt(20);
                }
            }
            case CHARGED -> {
                if (--this.attackDelay == 0) this.state = State.READY_TO_ATTACK;
            }
            case READY_TO_ATTACK -> {
                if (!hasLineOfSight) return;
                Entity shot = RailgunItem.fireProjectile(this.mob.getUseItem(), this.mob.level(), this.mob,
                        new ItemStack(SWItems.STICKS.get("steel").get()));
                if (shot instanceof Projectile projectile) shootProjectile(this.mob, target, projectile, 3.0F);
                this.mob.releaseUsingItem();
                this.mob.setAimingRailgun(false);
                this.state = State.COOLDOWN;
                this.cooldownDelay = 40;
            }
        }
    }

    /** Um terço da altura do alvo, mais a queda pela distância; o desvio diminui com a dificuldade. */
    private static void shootProjectile(LivingEntity user, LivingEntity target, Projectile projectile, float velocity) {
        double dx = target.getX() - user.getX();
        double dz = target.getZ() - user.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        double dy = target.getY(1.0 / 3.0) - projectile.getY() + dist * 0.2F;
        Vec3 dir = new Vec3(dx, dy, dz).normalize();
        projectile.shoot(dir.x(), dir.y(), dir.z(), velocity, 14 - user.level().getDifficulty().getId() * 4);
    }

    private boolean canRun() {
        return this.state == State.COOLDOWN;
    }

    private enum State {
        COOLDOWN,
        CHARGING,
        CHARGED,
        READY_TO_ATTACK
    }
}
