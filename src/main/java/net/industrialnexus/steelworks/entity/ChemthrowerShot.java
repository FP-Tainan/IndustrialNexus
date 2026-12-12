package net.industrialnexus.steelworks.entity;

import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalFluidTags;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.steelworks.item.chemthrower.ChemthrowerEffects;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A gota do lança-químicos ({@code ChemthrowerShotEntity} do IE): leva o fluido, que decide o que ela faz ao bater
 * ({@link ChemthrowerEffects}). Sem efeito, fluido quente (acima de 500 K) queima como lava; acesa, põe fogo. Não some
 * ao bater nem crava: rola pelo bloco até o fim do tempo, batendo de novo a cada tique, como no IE. Gás cai devagar;
 * fluido mais leve que o ar sobe.
 */
public class ChemthrowerShot extends SWProjectile {
    /** O fluido sincronizado ({@code IEEntityDataSerializers.FLUID_STACK}). */
    public static final EntityDataSerializer<FluidVariant> FLUID_SERIALIZER = EntityDataSerializer.forValueType(FluidVariant.PACKET_CODEC);
    private static final EntityDataAccessor<FluidVariant> FLUID = SynchedEntityData.defineId(ChemthrowerShot.class, FLUID_SERIALIZER);

    private FluidVariant fluid = FluidVariant.blank();

    public ChemthrowerShot(EntityType<? extends ChemthrowerShot> type, Level level) {
        super(type, level);
    }

    /** Um palmo abaixo dos olhos de quem atira, na direção (ax, ay, az); o lança-químicos troca a velocidade logo depois. */
    public ChemthrowerShot(Level level, @Nullable LivingEntity shooter, double ax, double ay, double az, FluidVariant fluid) {
        super(SWEntities.CHEMTHROWER_SHOT.get(), level, shooter, shooter != null ? shooter.getX() : 0.0,
                shooter != null ? shooter.getEyeY() - 0.1 : 0.0, shooter != null ? shooter.getZ() : 0.0, ax, ay, az);
        this.fluid = fluid;
        this.entityData.set(FLUID, fluid);
    }

    /** Parado em (x, y, z): a torreta química. */
    public ChemthrowerShot(Level level, double x, double y, double z, FluidVariant fluid) {
        this(SWEntities.CHEMTHROWER_SHOT.get(), level);
        this.setPos(x, y, z);
        this.fluid = fluid;
        this.entityData.set(FLUID, fluid);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FLUID, FluidVariant.blank());
    }

    public FluidVariant fluid() {
        return this.level().isClientSide() ? this.entityData.get(FLUID) : this.fluid;
    }

    /** Gás cai pela metade; o que é mais leve que o ar cai para cima. */
    @Override
    protected double getDefaultGravity() {
        FluidVariant fluid = fluid();
        if (fluid.isBlank()) return super.getDefaultGravity();
        boolean gas = ChemthrowerEffects.is(fluid.getFluid(), ConventionalFluidTags.GASEOUS);
        return (gas ? 0.025F : 0.05F) * (FluidVariantAttributes.isLighterThanAir(fluid) ? -1 : 1);
    }

    /** Só fluido inflamável pega fogo. */
    public boolean canIgnite() {
        return ChemthrowerEffects.isFlammable(fluid().getFluid());
    }

    @Override
    public void igniteForTicks(int ticks) {
        if (canIgnite()) super.igniteForTicks(ticks);
    }

    @Override
    public void baseTick() {
        if (this.level().isClientSide()) this.fluid = this.entityData.get(FLUID);
        BlockState state = this.level().getBlockState(this.blockPosition());
        if (canIgnite() && (state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA))) this.igniteForSeconds(6.0F);
        super.baseTick();
    }

    /**
     * {@code IEProjectileEntity.tick}: depois do passo da flecha, o IE ainda olha o caminho do tique de novo e, se der
     * num bloco, bate outra vez. A gota que rola no chão bate duas vezes por tique.
     */
    @Override
    public void tick() {
        Vec3 delta = this.getDeltaMovement();
        super.tick();
        if (this.isRemoved() || this.inGround()) return;
        Vec3 from = this.position();
        BlockHitResult hit = this.level().clip(new ClipContext(from, from.add(delta), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) this.onHit(hit);
    }

    /** Sem a batida da flecha: nem dano de flecha, nem cravar, nem sumir. */
    @Override
    protected void onHit(HitResult hit) {
        if (!(this.level() instanceof ServerLevel level)) return;
        FluidVariant fluidVariant = this.fluid;
        if (fluidVariant.isBlank()) return;
        Fluid fluid = fluidVariant.getFluid();
        ChemthrowerEffects.Effect effect = ChemthrowerEffects.get(fluid);
        int temperature = FluidVariantAttributes.getTemperature(fluidVariant);
        boolean fire = temperature > 1000;
        if (effect != null) {
            Player shooter = this.getOwner() instanceof Player player ? player : null;
            ItemStack thrower = shooter != null ? shooter.getItemInHand(InteractionHand.MAIN_HAND) : ItemStack.EMPTY;
            if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity living) {
                effect.applyToEntity(living, shooter, this, thrower, fluidVariant);
            } else if (hit.getType() == HitResult.Type.BLOCK) {
                effect.applyToBlock(level, hit, shooter, this, thrower, fluidVariant);
            }
        } else if (hit instanceof EntityHitResult entityHit && temperature > 500) {
            int damage = Math.abs(temperature - 300) / 500;
            Entity target = entityHit.getEntity();
            if (target.hurtServer(level, target.damageSources().lava(), damage)) ChemthrowerEffects.shortenCooldown(target);
        }
        if (hit instanceof EntityHitResult entityHit) {
            // o IE passa os tiques de fogo da gota como segundos
            int burn = this.isOnFire() ? this.getRemainingFireTicks() : (fire ? 3 : 0);
            if (burn > 0) {
                Entity target = entityHit.getEntity();
                target.igniteForSeconds(burn);
                if (target.hurtServer(level, target.damageSources().inFire(), 2.0F)) ChemthrowerEffects.shortenCooldown(target);
            }
        }
    }

    /**
     * Como as bolas de neve do vanilla: nos dois primeiros tiques, perto da câmara, a gota não se desenha. Recém-saída,
     * ela está colada aos olhos e cobriria a tela.
     */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        if (this.tickCount < 2 && distance < 12.25) return false;
        return super.shouldRenderAtSqrDistance(distance);
    }

    /** {@code getDefaultPickupItem}: o IE põe um balde de água, que nunca se apanha. */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return ItemStack.EMPTY;
    }

    /** {@code getBrightnessForRender}: acesa brilha 15; senão, a luz do fluido. */
    public int brightness() {
        FluidVariant fluid = fluid();
        if (fluid.isBlank()) return 0;
        return this.isOnFire() ? 15 : FluidVariantAttributes.getLuminance(fluid);
    }
}
