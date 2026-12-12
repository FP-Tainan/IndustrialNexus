package net.industrialnexus.steelworks.entity;

import org.jetbrains.annotations.Nullable;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.industrialnexus.nexus.mixin.AbstractArrowAccessor;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.RailgunItem;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * O disco de serra disparado pelo canhão elétrico ({@code SawbladeEntity}): gira em voo, fere 12 e atravessa três
 * bichos (some no quinto). Cada acerto, em bicho ou bloco, gasta 5% da lâmina; gasta, ela some. Cravado, dura 1.200
 * tiques e se apanha de volta.
 */
public class SawbladeShot extends SWProjectile {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("sawblade"));
    public static final ResourceKey<DamageType> DAMAGE_TURRET = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("sawblade_turret"));
    private static final EntityDataAccessor<ItemStack> AMMO = SynchedEntityData.defineId(SawbladeShot.class, EntityDataSerializers.ITEM_STACK);

    private ItemStack ammo = ItemStack.EMPTY;
    private @Nullable IntSet pierced;

    public SawbladeShot(EntityType<? extends SawbladeShot> type, Level level) {
        super(type, level);
        this.pickup = Pickup.ALLOWED;
    }

    public SawbladeShot(Level level, LivingEntity shooter, float velocity, float inaccuracy, ItemStack ammo) {
        super(SWEntities.SAWBLADE.get(), level, shooter, velocity, inaccuracy);
        this.ammo = ammo;
        if (!ammo.isEmpty()) this.entityData.set(AMMO, ammo);
        this.pickup = Pickup.ALLOWED;
        ((AbstractArrowAccessor) this).industrialnexus$setPierceLevel((byte) 3);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AMMO, ItemStack.EMPTY);
    }

    public ItemStack ammo() {
        if (this.ammo.isEmpty() && this.level().isClientSide()) this.ammo = this.entityData.get(AMMO);
        return this.ammo;
    }

    @Override
    protected ItemStack getPickupItem() {
        return ammo().copy();
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return SWItems.SAWBLADE.get().getDefaultInstance();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.005;
    }

    @Override
    protected int maxTicksInGround() {
        return 1200;
    }

    /** {@code damageSawblade}: 5% da vida da lâmina por acerto. */
    private void wear() {
        if (!(this.level() instanceof ServerLevel server) || this.ammo.isEmpty()) return;
        int damage = Math.round(this.ammo.getMaxDamage() * 0.05F);
        Entity shooter = this.getOwner();
        this.ammo.hurtAndBreak(damage, server, shooter instanceof ServerPlayer player ? player : null, item -> this.discard());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        wear();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        if (this.level() instanceof ServerLevel server) {
            Entity shooter = this.getOwner();
            target.hurtServer(server, RailgunShot.source(server, this, shooter, DAMAGE, DAMAGE_TURRET), (float) (12.0 * RailgunItem.DAMAGE_MODIFIER));
        }
        handlePiercing(target);
        wear();
    }

    /** {@code handlePiecing}: guarda quem já levou; passado o limite, some. */
    private void handlePiercing(Entity target) {
        if (this.getPierceLevel() <= 0) {
            this.discard();
            return;
        }
        if (this.pierced == null) this.pierced = new IntOpenHashSet(this.getPierceLevel());
        if (this.pierced.size() >= this.getPierceLevel() + 1) {
            this.discard();
            return;
        }
        this.pierced.add(target.getId());
    }

    /** Quem já levou não leva de novo; o resto, qualquer um vivo que se possa acertar (até quem atirou, como no IE). */
    @Override
    protected boolean canHitEntity(Entity target) {
        if (this.pierced != null && this.pierced.contains(target.getId())) return false;
        return !target.isSpectator() && target.isAlive() && target.isPickable();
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
