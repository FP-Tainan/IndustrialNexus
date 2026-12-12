package net.industrialnexus.steelworks.entity;

import org.jetbrains.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Os projéteis do Steelworks ({@code IEProjectileEntity}): uma flecha que não se apanha, some depois de
 * {@link #tickLimit} tiques no ar ou de 100 cravada, e cuida da própria queda: durante o passo da flecha a gravidade
 * fica desligada e, se houver {@link #motionDecay()}, o IE aplica o seu freio e a sua gravidade por cima. A primeira
 * batida num bloco é muda (o IE troca o som da flecha por {@code EMPTY}, que a 26.4 não tem).
 */
public abstract class SWProjectile extends AbstractArrow {
    protected int ticksInAir;
    private int tickLimit = 40;
    private boolean forceNoGravity;
    private boolean quietLanding = true;

    protected SWProjectile(EntityType<? extends SWProjectile> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    /** Parte de (x, y, z) na direção (ax, ay, az), a 3 blocos por tique e com o espalhamento 1 da flecha. */
    protected SWProjectile(EntityType<? extends SWProjectile> type, Level level, @Nullable LivingEntity shooter, double x, double y, double z,
                           double ax, double ay, double az) {
        this(type, level);
        this.snapTo(x, y, z, shooter != null ? shooter.getYRot() : 0.0F, shooter != null ? shooter.getXRot() : 0.0F);
        this.setDeltaMovement(ax, ay, az);
        this.setOwner(shooter);
        Vec3 motion = this.getDeltaMovement();
        this.shoot(motion.x, motion.y, motion.z, 3.0F, 1.0F);
    }

    /** Saindo dos olhos de quem atira, um pouco abaixo, para onde ele olha: o do canhão elétrico. */
    protected SWProjectile(EntityType<? extends SWProjectile> type, Level level, LivingEntity shooter, float velocity, float inaccuracy) {
        this(type, level);
        this.setOwner(shooter);
        this.setPos(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
        this.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, velocity, inaccuracy);
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (this.quietLanding && sound == this.getHitGroundSoundEvent()) {
            this.quietLanding = false;
            return;
        }
        super.playSound(sound, volume, pitch);
    }

    public void setTickLimit(int limit) {
        this.tickLimit = limit;
    }

    public int ticksInAir() {
        return this.ticksInAir;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(0.125F, 0.125F);
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    public boolean inGround() {
        return this.isInGround();
    }

    @Override
    public void tick() {
        if (!this.isInGround()) this.ticksInAir++;
        if (this.ticksInAir >= this.tickLimit || this.inGroundTime >= maxTicksInGround()) {
            this.discard();
            return;
        }
        Vec3 motion = this.getDeltaMovement();
        this.forceNoGravity = true;
        super.tick();
        this.forceNoGravity = false;
        if (this.isRemoved() || this.isInGround()) return;
        float decay = motionDecay();
        if (this.isInWater()) decay *= 0.8F;
        if (decay > 0.0F) this.setDeltaMovement(motion.scale(decay).add(0.0, -this.getGravity(), 0.0));
    }

    protected int maxTicksInGround() {
        return 100;
    }

    /** O freio por tique do IE ({@code getMotionDecayFactor}); zero deixa o da flecha, sem gravidade. */
    protected float motionDecay() {
        return 0.99F;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    public boolean isNoGravity() {
        return this.forceNoGravity || super.isNoGravity();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    /** O dono, se ainda for alguém vivo por perto. */
    protected @Nullable Entity shooter() {
        return this.getOwner();
    }
}
