package net.industrialnexus.steelworks.item.bullet;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.RevolverShot;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Os cartuchos do Steelworks ({@code IEBullets}), na ordem do IE. Os números são os de fábrica da configuração do IE. O
 * {@code wolfpack_part} do IE (o dano dos seis tiros da matilha) não vira tipo aqui: ninguém o dispara, e o tiro da
 * matilha fere sozinho ({@link net.industrialnexus.steelworks.entity.WolfpackShot}).
 */
public final class Bullets {
    private static final Map<String, Bullet> REGISTRY = new LinkedHashMap<>();

    public static final ResourceKey<DamageType> REVOLVER_CASULL = damage("revolver_casull");
    public static final ResourceKey<DamageType> REVOLVER_CASULL_TURRET = damage("revolver_casull_turret");
    public static final ResourceKey<DamageType> REVOLVER_ARMORPIERCING = damage("revolver_armorpiercing");
    public static final ResourceKey<DamageType> REVOLVER_ARMORPIERCING_TURRET = damage("revolver_armorpiercing_turret");
    public static final ResourceKey<DamageType> REVOLVER_BUCKSHOT = damage("revolver_buckshot");
    public static final ResourceKey<DamageType> REVOLVER_BUCKSHOT_TURRET = damage("revolver_buckshot_turret");
    public static final ResourceKey<DamageType> REVOLVER_DRAGONSBREATH = damage("revolver_dragonsbreath");
    public static final ResourceKey<DamageType> REVOLVER_DRAGONSBREATH_TURRET = damage("revolver_dragonsbreath_turret");
    public static final ResourceKey<DamageType> REVOLVER_HOMING = damage("revolver_homing");
    public static final ResourceKey<DamageType> REVOLVER_HOMING_TURRET = damage("revolver_homing_turret");
    public static final ResourceKey<DamageType> REVOLVER_WOLFPACK = damage("revolver_wolfpack");
    public static final ResourceKey<DamageType> REVOLVER_WOLFPACK_TURRET = damage("revolver_wolfpack_turret");
    public static final ResourceKey<DamageType> REVOLVER_SILVER = damage("revolver_silver");
    public static final ResourceKey<DamageType> REVOLVER_SILVER_TURRET = damage("revolver_silver_turret");
    public static final ResourceKey<DamageType> REVOLVER_POTION = damage("revolver_potion");
    public static final ResourceKey<DamageType> REVOLVER_POTION_TURRET = damage("revolver_potion_turret");

    /** {@code revolverFireThump}: o baque surdo do explosivo e dos fogos. */
    public static final SoundEvent FIRE_THUMP = SoundEvent.createVariableRangeEvent(Steelworks.id("revolver_fire_thump"));

    /** Cartucho Casull: chumbo simples, 10 de dano ({@code bulletDamage_Casull}). */
    public static final Bullet CASULL = register("casull", new DamagingBullet(REVOLVER_CASULL, REVOLVER_CASULL_TURRET, () -> 10.0, false, false,
            Bullets::emptyCasing));

    /** Perfurante: 10 de dano, que atravessa a armadura (o tipo de dano está em {@code bypasses_armor}). */
    public static final Bullet ARMOR_PIERCING = register("armor_piercing", new DamagingBullet(REVOLVER_ARMORPIERCING, REVOLVER_ARMORPIERCING_TURRET,
            () -> 10.0, false, false, Bullets::emptyCasing));

    /**
     * Chumbinho: dez bagos de 2, que não esperam a invulnerabilidade uns dos outros; quem se defende com escudo tem 15%
     * de chance, a cada bago, de ficar sem ele por 5 segundos (só jogadores, como no IE).
     */
    public static final Bullet BUCKSHOT = register("buckshot", new DamagingBullet(REVOLVER_BUCKSHOT, REVOLVER_BUCKSHOT_TURRET, () -> 2.0, true, false,
            Bullets::emptyShell) {
        @Override
        public int projectileCount(@Nullable Player shooter) {
            return 10;
        }

        @Override
        public void onHitTarget(Level level, HitResult hit, @Nullable UUID shooter, Entity projectile, boolean headshot, ItemStack bullet) {
            super.onHitTarget(level, hit, shooter, projectile, headshot, bullet);
            if (level instanceof ServerLevel server && hit instanceof EntityHitResult target && target.getEntity() instanceof LivingEntity living
                    && living.isBlocking() && living.getRandom().nextFloat() < 0.15F) {
                disableShield(server, living);
            }
        }
    });

    /** Explosivo: não fere; explode com força 2 onde acerta, num tiro que cai (gravidade 0,05) e perde força (0,9). */
    public static final Bullet HIGH_EXPLOSIVE = register("he", new DamagingBullet(null, null, () -> 0.0, false, false, Bullets::emptyShell) {
        @Override
        public void onHitTarget(Level level, HitResult hit, @Nullable UUID shooterId, Entity projectile, boolean headshot, ItemStack bullet) {
            if (!(level instanceof ServerLevel server)) return;
            Entity shooter = shooter(server, shooterId, projectile);
            server.explode(shooter, projectile.getX(), projectile.getY(), projectile.getZ(), 2.0F, Level.ExplosionInteraction.MOB);
        }

        @Override
        public Entity projectile(@Nullable Player shooter, ItemStack bullet, Entity projectile, boolean charged) {
            if (projectile instanceof RevolverShot shot) {
                shot.setGravity(0.05F);
                shot.setMotionDecay(0.9F);
            }
            return projectile;
        }

        @Override
        public @Nullable SoundEvent sound() {
            return FIRE_THUMP;
        }
    });

    /** Prata: 10 de dano, uma vez e meia nos mortos-vivos. */
    public static final Bullet SILVER = register("silver", new DamagingBullet(REVOLVER_SILVER, REVOLVER_SILVER_TURRET, () -> 10.0, false, false,
            Bullets::emptyCasing) {
        @Override
        protected float damage(Entity target, boolean headshot) {
            float damage = super.damage(target, headshot);
            if (target instanceof LivingEntity living && living.isInvertedHealAndHarm()) damage *= 1.5F;
            return damage;
        }
    });

    /** Sopro de dragão: trinta fagulhas de 1 que vão só 10 tiques, acesas, e põem fogo por 3 segundos em quem acertam. */
    public static final Bullet DRAGONS_BREATH = register("dragons_breath", new DamagingBullet(REVOLVER_DRAGONSBREATH, REVOLVER_DRAGONSBREATH_TURRET,
            () -> 1.0, true, true, Bullets::emptyShell) {
        @Override
        public int projectileCount(@Nullable Player shooter) {
            return 30;
        }

        @Override
        public Entity projectile(@Nullable Player shooter, ItemStack bullet, Entity projectile, boolean charged) {
            if (projectile instanceof RevolverShot shot) shot.setTickLimit(10);
            projectile.igniteForSeconds(3.0F);
            return projectile;
        }
    });

    public static final Bullet POTION = register("potion", new PotionBullet());
    public static final Bullet FLARE = register("flare", new FlareBullet());
    public static final Bullet FIREWORK = register("firework", new FireworkBullet());
    public static final Bullet HOMING = register("homing", new HomingBullet());
    public static final WolfpackBullet WOLFPACK = register("wolfpack", new WolfpackBullet());

    private Bullets() {}

    static ItemStack emptyCasing() {
        return new ItemStack(SWItems.EMPTY_CASING.get());
    }

    static ItemStack emptyShell() {
        return new ItemStack(SWItems.EMPTY_SHELL.get());
    }

    /** {@code Player::disableShield}: o escudo em espera de 5 segundos, com o som de quebrar. */
    static void disableShield(ServerLevel level, LivingEntity living) {
        if (!(living instanceof Player)) return;
        ItemStack blocking = living.getItemBlockingWith();
        BlocksAttacks blocks = blocking == null ? null : blocking.get(DataComponents.BLOCKS_ATTACKS);
        if (blocks != null) blocks.disable(level, living, 5.0F, blocking);
    }

    private static ResourceKey<DamageType> damage(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id(name));
    }

    private static <B extends Bullet> B register(String name, B bullet) {
        REGISTRY.put(name, bullet);
        return bullet;
    }

    /** Os tipos, pelo nome do IE ({@code casull}, ...); o item é {@code bullet_<nome>}. */
    public static Map<String, Bullet> all() {
        return REGISTRY;
    }
}
