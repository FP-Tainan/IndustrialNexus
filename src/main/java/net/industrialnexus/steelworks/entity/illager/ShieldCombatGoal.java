package net.industrialnexus.steelworks.entity.illager;

import java.util.EnumSet;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * O combate de escudo do Comando e do Baluarte ({@code ShieldCombatGoal} do IE): chega perto do alvo, rodeia-o de escudo
 * erguido, baixa o escudo para atacar e volta a ele. Um machado no escudo o derruba por 5 segundos.
 */
public abstract class ShieldCombatGoal<T extends EngineerIllager> extends Goal {
    protected final T mob;
    protected final IntRange attackPhaseInterval;
    protected final IntRange attackInterval;
    protected int shieldCooldown = 0;
    protected State combatState = State.APPROACH;
    private final float attackRadiusSqr;
    private int attackTime = -1;
    private int seeTime;
    private boolean strafingClockwise;
    private boolean strafingBackwards;
    private int strafingTime = -1;

    protected ShieldCombatGoal(T mob, float attackRadius, IntRange attackPhaseInterval, IntRange attackInterval) {
        this.mob = mob;
        this.attackRadiusSqr = attackRadius * attackRadius;
        this.attackPhaseInterval = attackPhaseInterval;
        this.attackInterval = attackInterval;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** {@code canPerformAction(SHIELD_BLOCK)} do NeoForge: na 26.4, o que bloqueia ataques. */
    protected boolean isHoldingShield() {
        return this.mob.isHolding(stack -> stack.has(DataComponents.BLOCKS_ATTACKS));
    }

    protected boolean hasTarget() {
        return this.mob.getTarget() != null && this.mob.getTarget().isAlive();
    }

    protected abstract boolean isHoldingWeapon();

    @Override
    public boolean canUse() {
        return this.isHoldingShield() && this.isHoldingWeapon() && this.hasTarget();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        super.start();
        this.combatState = State.APPROACH;
        this.attackTime = this.attackPhaseInterval.getValue(this.mob.getRandom());
        this.shieldCooldown = 0;
        this.mob.setAggressive(true);
    }

    @Override
    public void stop() {
        super.stop();
        this.mob.setAggressive(false);
        this.seeTime = 0;
        this.attackTime = -1;
        this.mob.stopUsingItem();
    }

    protected boolean isUsingShield() {
        return this.mob.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
    }

    protected void startUsingShield() {
        if (this.shieldCooldown <= 0) {
            this.mob.startUsingItem(this.mob.getMainHandItem().has(DataComponents.BLOCKS_ATTACKS) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        }
    }

    /**
     * Com o escudo erguido: baixa-o por 5 segundos. O IE manda o evento 30, que no cliente tocava o som do escudo
     * quebrando; a 26.4 não tem mais esse evento, e o som vai direto do servidor, com o mesmo volume e tom.
     */
    public void disableShield() {
        if (this.combatState == State.STRAFE) {
            this.mob.stopUsingItem();
            this.shieldCooldown = 100;
            this.combatState = State.SHIELD_COOLDOWN;
            this.mob.level().playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), SoundEvents.SHIELD_BREAK, this.mob.getSoundSource(),
                    0.8F, 0.8F + this.mob.level().getRandom().nextFloat() * 0.4F);
        }
    }

    public State combatState() {
        return this.combatState;
    }

    abstract boolean performAttack();

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) return;
        double distSqr = this.mob.distanceToSqr(target.getX(), target.getY(), target.getZ());
        boolean hasLineOfSight = this.mob.getSensing().hasLineOfSight(target);
        boolean hasBeenSeeing = this.seeTime > 0;
        if (hasLineOfSight != hasBeenSeeing) this.seeTime = 0;
        if (hasLineOfSight) this.seeTime++;
        else this.seeTime--;

        if (!(distSqr > this.attackRadiusSqr) && this.seeTime >= 20) {
            this.mob.getNavigation().stop();
            this.strafingTime++;
            if (this.combatState == State.APPROACH) {
                this.combatState = State.STRAFE;
                this.startUsingShield();
            }
        } else {
            this.mob.getNavigation().moveTo(target, 1.0);
            this.strafingTime = -1;
            if (this.combatState == State.STRAFE) this.combatState = State.APPROACH;
        }

        float strafeSpeed = this.isUsingShield() ? 0.15F : 0.5F;
        if (this.strafingTime >= 20) {
            if (this.mob.getRandom().nextFloat() < 0.3) this.strafingClockwise = !this.strafingClockwise;
            if (this.mob.getRandom().nextFloat() < 0.3) this.strafingBackwards = !this.strafingBackwards;
            this.strafingTime = 0;
        }

        if (this.strafingTime > -1) {
            if (distSqr > this.attackRadiusSqr * 0.75F) this.strafingBackwards = false;
            else if (distSqr < this.attackRadiusSqr * 0.25F) this.strafingBackwards = true;
            this.mob.getMoveControl().strafe(this.strafingBackwards ? -strafeSpeed : strafeSpeed, this.strafingClockwise ? strafeSpeed : -strafeSpeed);
            this.mob.lookAt(target, 30.0F, 30.0F);
        } else {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        if (this.combatState == State.SHIELD_COOLDOWN && --this.shieldCooldown <= 0) {
            this.combatState = State.STRAFE;
            this.startUsingShield();
        }

        if (--this.attackTime <= 0 && this.seeTime >= -60) {
            switch (this.combatState) {
                case STRAFE -> {
                    this.combatState = State.ATTACK;
                    this.attackTime = this.attackInterval.getValue(this.mob.getRandom());
                    this.mob.releaseUsingItem();
                }
                case ATTACK -> {
                    if (!this.performAttack()) {
                        this.attackTime = this.attackInterval.getValue(this.mob.getRandom());
                    } else {
                        this.combatState = State.STRAFE;
                        this.attackTime = this.attackPhaseInterval.getValue(this.mob.getRandom());
                        this.startUsingShield();
                    }
                }
                default -> {}
            }
        }
    }

    public record IntRange(int low, int high) {
        private int getValue(RandomSource random) {
            return this.low + random.nextInt(this.high - this.low);
        }
    }

    public enum State {
        APPROACH,
        STRAFE,
        ATTACK,
        SHIELD_COOLDOWN
    }
}
