package net.industrialnexus.steelworks.item.bullet;

import java.util.UUID;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Cartucho que fere quem acerta ({@code BulletHandler.DamagingBullet}): o dano, ×1,5 na cabeça; com quem atirou o tipo
 * de dano é o do jogador, sem ninguém (ou um jogador de mentira) é o da torreta ({@code maybeTurret}). Sem tipo de dano
 * (o explosivo) não fere: o que faz vem por cima.
 */
public class DamagingBullet implements Bullet {
    private final @Nullable ResourceKey<DamageType> playerType;
    private final @Nullable ResourceKey<DamageType> turretType;
    private final DoubleSupplier damage;
    private final boolean resetHurt;
    private final boolean setFire;
    private final Supplier<ItemStack> casing;

    public DamagingBullet(@Nullable ResourceKey<DamageType> playerType, @Nullable ResourceKey<DamageType> turretType, DoubleSupplier damage, boolean resetHurt,
                          boolean setFire, Supplier<ItemStack> casing) {
        this.playerType = playerType;
        this.turretType = turretType;
        this.damage = damage;
        this.resetHurt = resetHurt;
        this.setFire = setFire;
        this.casing = casing;
    }

    protected float damage(Entity target, boolean headshot) {
        return (float) (this.damage.getAsDouble() * (headshot ? 1.5 : 1.0));
    }

    /** Quem atirou: pelo UUID guardado e, se não estiver mais por perto, o dono do projétil. */
    protected static @Nullable Entity shooter(ServerLevel level, @Nullable UUID shooterId, Entity projectile) {
        Entity shooter = shooterId == null ? null : level.getEntity(shooterId);
        if (shooter == null && projectile instanceof Projectile p) shooter = p.getOwner();
        return shooter;
    }

    public DamageSource source(ServerLevel level, Entity projectile, @Nullable Entity shooter) {
        ResourceKey<DamageType> type = shooter != null && !(shooter instanceof FakePlayer) ? this.playerType : this.turretType;
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), projectile, shooter);
    }

    @Override
    public void onHitTarget(Level level, HitResult hit, @Nullable UUID shooterId, Entity projectile, boolean headshot, ItemStack bullet) {
        if (this.playerType == null || !(hit instanceof EntityHitResult target) || !(level instanceof ServerLevel server)) return;
        Entity hitEntity = target.getEntity();
        Entity shooter = shooter(server, shooterId, projectile);
        if (hitEntity.hurtServer(server, source(server, projectile, shooter), damage(hitEntity, headshot))) {
            if (this.resetHurt) resetHurt(hitEntity);
            if (this.setFire) hitEntity.igniteForSeconds(3.0F);
        }
    }

    /**
     * {@code invulnerableTime = 0} do IE: o próximo golpe fere inteiro. Na 26.4 a espera dos bichos mudou para
     * {@code damageCooldownTime}; o campo antigo só vale para o resto.
     */
    public static void resetHurt(Entity entity) {
        if (entity instanceof net.minecraft.world.entity.LivingEntity living) living.damageCooldownTime = 0;
        else entity.setInvulnerableTime(0);
    }

    @Override
    public ItemStack casing(ItemStack bullet) {
        return this.casing.get();
    }

    @Override
    public boolean validForTurret() {
        return true;
    }
}
