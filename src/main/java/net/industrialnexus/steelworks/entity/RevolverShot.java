package net.industrialnexus.steelworks.entity;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.item.BulletItem;
import net.industrialnexus.steelworks.item.bullet.Bullet;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O tiro do revólver ({@code RevolvershotEntity}): leva o cartucho que o disparou, que decide o que o acerto faz. Sem
 * gravidade e sem freio próprio (o da flecha, 0,99 por tique), some no primeiro acerto ou depois de 40 tiques.
 */
public class RevolverShot extends SWProjectile {
    private static final EntityDataAccessor<ItemStack> BULLET = SynchedEntityData.defineId(RevolverShot.class, EntityDataSerializers.ITEM_STACK);

    private boolean electro;
    private float gravity;
    private float motionDecay;

    public RevolverShot(EntityType<? extends RevolverShot> type, Level level) {
        super(type, level);
    }

    public RevolverShot(Level level, double x, double y, double z, double ax, double ay, double az, ItemStack bullet) {
        this(SWEntities.REVOLVER_SHOT.get(), level, x, y, z, ax, ay, az, bullet);
    }

    protected RevolverShot(EntityType<? extends RevolverShot> type, Level level, double x, double y, double z, double ax, double ay, double az,
                           ItemStack bullet) {
        super(type, level, null, x, y, z, ax, ay, az);
        this.setPos(x, y, z);
        this.entityData.set(BULLET, bullet.copyWithCount(1));
    }

    /** Saindo dos olhos de quem atira ({@code IEProjectileEntity} com o atirador): o do sinalizador e o teleguiado. */
    protected RevolverShot(EntityType<? extends RevolverShot> type, Level level, LivingEntity shooter, double ax, double ay, double az,
                           ItemStack bullet) {
        super(type, level, shooter, shooter.getX(), shooter.getEyeY(), shooter.getZ(), ax, ay, az);
        this.entityData.set(BULLET, bullet.copyWithCount(1));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BULLET, ItemStack.EMPTY);
    }

    /** O cartucho que disparou este tiro. */
    public ItemStack bullet() {
        return this.entityData.get(BULLET);
    }

    public @Nullable Bullet bulletType() {
        return bullet().getItem() instanceof BulletItem item ? item.type() : null;
    }

    public void setElectro(boolean electro) {
        this.electro = electro;
    }

    public boolean electro() {
        return this.electro;
    }

    public void setGravity(float gravity) {
        this.gravity = gravity;
    }

    public void setMotionDecay(float decay) {
        this.motionDecay = decay;
    }

    @Override
    protected double getDefaultGravity() {
        return this.gravity;
    }

    @Override
    protected float motionDecay() {
        return this.motionDecay;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double d = this.getBoundingBox().getSize() * 4.0 * 64.0;
        return distance < d * d;
    }

    /** {@code isVecInEntityHead}: só em quem é bem mais alto que largo, a menos de 0,25 da altura dos olhos. */
    public static boolean isHeadshot(LivingEntity entity, Vec3 at) {
        if (entity.getBbHeight() / entity.getBbWidth() < 2.0F) return false;
        return Math.abs(at.y - (entity.getY() + entity.getEyeHeight())) < 0.25;
    }

    @Override
    protected void onHit(HitResult hit) {
        boolean headshot = hit instanceof EntityHitResult target && target.getEntity() instanceof LivingEntity living
                && isHeadshot(living, this.position());
        Bullet type = bulletType();
        if (type != null) {
            Entity owner = this.getOwner();
            UUID shooter = owner != null ? owner.getUUID() : null;
            type.onHitTarget(this.level(), hit, shooter, this, headshot, bullet());
        }
        if (!this.level().isClientSide()) secondaryImpact(hit);
        if (hit instanceof BlockHitResult blockHit) {
            // o que a flecha faz com o bloco (sino, alvo, coro); cravar e o som não importam: o tiro some em seguida
            BlockState state = this.level().getBlockState(blockHit.getBlockPos());
            state.onProjectileHit(this.level(), state, blockHit, this);
        }
        this.discard();
    }

    /** Com os tubos elétricos, quem leva o tiro fica atordoado (lentidão V por 15 tiques). */
    protected void secondaryImpact(HitResult hit) {
        if (this.electro && hit instanceof EntityHitResult target && target.getEntity() instanceof LivingEntity living && this.getOwner() != null) {
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 15, 4));
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public float getPickRadius() {
        return 1.0F;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(SWItems.BULLET_CASULL.get());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (!bullet().isEmpty()) output.store("bullet", ItemStack.CODEC, bullet());
        output.putBoolean("electro", this.electro);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("bullet", ItemStack.CODEC).ifPresent(stack -> this.entityData.set(BULLET, stack));
        this.electro = input.getBooleanOr("electro", false);
    }
}
