package net.industrialnexus.steelworks.entity;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.industrialnexus.steelworks.item.RailgunItem;
import net.industrialnexus.steelworks.item.railgun.RailgunProjectile;
import net.industrialnexus.steelworks.item.railgun.RailgunProjectiles;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * O tiro do canhão elétrico ({@code RailgunShotEntity}): leva a munição, que diz o peso, o dano e o que o acerto faz.
 * Fere e some no primeiro bicho; no bloco crava e pode se partir (a chance é da munição). Cravado, dura 500 tiques e
 * se apanha de volta.
 */
public class RailgunShot extends SWProjectile {
    private static final EntityDataAccessor<ItemStack> AMMO = SynchedEntityData.defineId(RailgunShot.class, EntityDataSerializers.ITEM_STACK);

    private ItemStack ammo = ItemStack.EMPTY;
    private @Nullable RailgunProjectile properties;

    public RailgunShot(EntityType<? extends RailgunShot> type, Level level) {
        super(type, level);
        this.pickup = Pickup.ALLOWED;
    }

    public RailgunShot(Level level, LivingEntity shooter, float velocity, float inaccuracy, ItemStack ammo) {
        super(SWEntities.RAILGUN_SHOT.get(), level, shooter, velocity, inaccuracy);
        this.ammo = ammo;
        if (!ammo.isEmpty()) this.entityData.set(AMMO, ammo);
        this.pickup = Pickup.ALLOWED;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AMMO, ItemStack.EMPTY);
    }

    /** A munição; no cliente, a que veio do servidor. */
    public ItemStack ammo() {
        if (this.ammo.isEmpty() && this.level().isClientSide()) this.ammo = this.entityData.get(AMMO);
        return this.ammo;
    }

    public @Nullable RailgunProjectile properties() {
        if (this.properties == null && !ammo().isEmpty()) this.properties = RailgunProjectiles.get(ammo());
        return this.properties;
    }

    @Override
    protected ItemStack getPickupItem() {
        return ammo().copy();
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return SWItems.STICKS.get("steel").get().getDefaultInstance();
    }

    @Override
    protected double getDefaultGravity() {
        RailgunProjectile properties = properties();
        return 0.005 * (properties != null ? properties.gravity() : 1.0);
    }

    @Override
    protected int maxTicksInGround() {
        return 500;
    }

    /** {@code maybeTurret}: com quem atirou (e não um jogador de mentira) é o tipo do jogador; senão, o da torreta. */
    static DamageSource source(ServerLevel level, Entity projectile, @Nullable Entity shooter, ResourceKey<DamageType> playerType,
                               ResourceKey<DamageType> turretType) {
        ResourceKey<DamageType> type = shooter != null && !(shooter instanceof FakePlayer) ? playerType : turretType;
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), projectile, shooter);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (this.level() instanceof ServerLevel server && !ammo().isEmpty()) {
            RailgunProjectile properties = properties();
            if (properties != null) {
                Entity shooter = this.getOwner();
                UUID shooterId = shooter != null ? shooter.getUUID() : null;
                Entity hit = result.getEntity();
                double damage = properties.damage(server, hit, shooterId, this);
                DamageSource source = properties.damageSource(server, hit, shooterId, this);
                if (source == null) source = source(server, this, shooter, RailgunItem.DAMAGE, RailgunItem.DAMAGE_TURRET);
                if (shooter instanceof LivingEntity living) living.setLastHurtMob(hit);
                hit.hurtServer(server, source, (float) (damage * RailgunItem.DAMAGE_MODIFIER));
                properties.onHitTarget(server, result, shooterId, this);
            }
        }
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.level() instanceof ServerLevel server && !ammo().isEmpty()) {
            RailgunProjectile properties = properties();
            if (properties != null) {
                Entity owner = this.getOwner();
                UUID shooterId = owner != null ? owner.getUUID() : null;
                if (this.random.nextDouble() <= properties.breakChance(shooterId, this.ammo)) this.discard();
                properties.onHitTarget(server, result, shooterId, this);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (!this.ammo.isEmpty()) output.store("ammo", ItemStack.CODEC, this.ammo);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("ammo", ItemStack.CODEC).ifPresent(stack -> {
            this.ammo = stack;
            this.entityData.set(AMMO, stack);
        });
    }
}
