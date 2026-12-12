package net.industrialnexus.steelworks.item.railgun;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.entity.SawbladeShot;
import net.industrialnexus.steelworks.item.RailgunItem;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * As munições do canhão elétrico ({@code RailgunProjectiles} e {@code RailgunHandler} do IE), na ordem dele: a primeira
 * que reconhece a pilha vale. Varetas de ferro, alumínio, aço e netherita e o eletrodo de grafite são as comuns; a
 * vareta de blaze põe fogo, a de breeze estoura em vento, a do End fere o dobro e atordoa o enderman, o disco de serra
 * atravessa, o tridente e a pérola do End saem como eles mesmos.
 */
public final class RailgunProjectiles {
    private record Entry(Predicate<ItemStack> matches, RailgunProjectile projectile) {}

    private static final List<Entry> ENTRIES = new ArrayList<>();

    private RailgunProjectiles() {}

    private static TagKey<Item> rods(String material) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "rods/" + material));
    }

    /** {@code registerProjectile}. */
    public static <T extends RailgunProjectile> T register(Predicate<ItemStack> matches, T projectile) {
        ENTRIES.add(new Entry(matches, projectile));
        return projectile;
    }

    /** {@code getProjectile}: a munição desta pilha, ou nada se o canhão não a dispara. */
    public static @Nullable RailgunProjectile get(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Entry entry : ENTRIES) {
            if (entry.matches().test(stack)) return entry.projectile();
        }
        return null;
    }

    private static RailgunProjectile.RenderColors colours(int... colours) {
        return new RailgunProjectile.RenderColors(colours);
    }

    static {
        TagKey<Item> iron = rods("iron");
        TagKey<Item> aluminum = rods("aluminum");
        TagKey<Item> steel = rods("steel");
        TagKey<Item> netherite = rods("netherite");
        TagKey<Item> blaze = rods("blaze");
        TagKey<Item> breeze = rods("breeze");
        register(stack -> stack.is(iron), new RailgunProjectile.Standard(16.0, 1.25)
                .colours(colours(14211288, 14211288, 14211288, 11053224, 6842472, 6842472)));
        register(stack -> stack.is(aluminum), new RailgunProjectile.Standard(10.0, 1.05)
                .colours(colours(14211288, 14211288, 14211288, 11053224, 6842472, 6842472)));
        register(stack -> stack.is(steel), new RailgunProjectile.Standard(24.0, 1.25)
                .colours(colours(11842740, 11842740, 11842740, 8026746, 5592405, 5592405)));
        register(stack -> stack.is(netherite), new RailgunProjectile.Standard(30.0, 1.25)
                .colours(colours(5920602, 4736328, 4736328, 3945010, 3221802, 3221802)));
        register(stack -> stack.is(SWItems.GRAPHITE_ELECTRODE.get()), new RailgunProjectile.Standard(30.0, 0.9)
                .colours(colours(2368548, 2368548, 2368548, 1513239, 1513239, 657930)));
        register(stack -> stack.is(blaze), new RailgunProjectile.Standard(10.0, 1.05) {
            @Override
            public void onHitTarget(Level level, HitResult target, @Nullable UUID shooter, Entity projectile) {
                if (target instanceof EntityHitResult hit) hit.getEntity().igniteForSeconds(5.0F);
            }

            @Override
            public double breakChance(@Nullable UUID shooter, ItemStack ammo) {
                return 1.0;
            }
        }.colours(colours(16773933, 16761088, 11758361, 12540416, 12540416, 9777920)));
        register(stack -> stack.is(breeze), new RailgunProjectile.Standard(16.0, 0.9) {
            @Override
            public double damage(Level level, Entity target, @Nullable UUID shooter, Entity projectile) {
                double damage = super.damage(level, target, shooter, projectile);
                return target instanceof Breeze ? damage * 2.0 : damage;
            }

            @Override
            public void onHitTarget(Level level, HitResult target, @Nullable UUID shooter, Entity projectile) {
                if (target.getType() == HitResult.Type.MISS) return;
                level.explode(projectile, null, AbstractWindCharge.EXPLOSION_DAMAGE_CALCULATOR, target.getLocation().x, target.getLocation().y,
                        target.getLocation().z, 3.0F, false, Level.ExplosionInteraction.TRIGGER, ParticleTypes.GUST_EMITTER_SMALL,
                        ParticleTypes.GUST_EMITTER_LARGE, WeightedList.of(), SoundEvents.BREEZE_WIND_CHARGE_BURST);
            }

            @Override
            public double breakChance(@Nullable UUID shooter, ItemStack ammo) {
                return 1.0;
            }
        }.colours(colours(12562377, 11904458, 5729437, 4087431, 4087431, 3101311)));
        register(stack -> stack.is(Items.END_ROD), new RailgunProjectile.Standard(10.0, 1.05) {
            @Override
            public double damage(Level level, Entity target, @Nullable UUID shooter, Entity projectile) {
                double damage = super.damage(level, target, shooter, projectile);
                return target instanceof Enderman ? damage * 2.0 : damage;
            }

            /**
             * O enderman fica atordoado e não se teleporta para fugir. Como no IE, com quem atirou por perto o tipo de
             * dano é o da torreta (e ele vai de projétil); sem ninguém, o do jogador.
             */
            @Override
            public @Nullable DamageSource damageSource(Level level, Entity target, @Nullable UUID shooter, Entity projectile) {
                if (!(target instanceof Enderman enderMan)) return null;
                enderMan.addEffect(new MobEffectInstance(SWEffects.stunned(), 200));
                Player player = shooter == null ? null : level.getPlayerByUUID(shooter);
                var types = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE);
                return player != null ? new DamageSource(types.getOrThrow(RailgunItem.DAMAGE_TURRET), player, null)
                        : new DamageSource(types.getOrThrow(RailgunItem.DAMAGE), null, null);
            }
        }.colours(colours(16179917, 16774886, 16777215, 16774902, 16179917, 7562597)));
        register(stack -> stack.is(SWItems.SAWBLADE.get()), new RailgunProjectile() {
            @Override
            public Entity projectile(@Nullable Player shooter, ItemStack ammo, Entity defaultProjectile) {
                // sem jogador (uma torreta), o IE quebraria; aqui sai o tiro comum
                if (shooter == null) return defaultProjectile;
                return new SawbladeShot(defaultProjectile.level(), shooter, 20.0F, 0.0F, ammo);
            }
        });
        register(stack -> stack.is(Items.TRIDENT), new RailgunProjectile() {
            @Override
            public Entity projectile(@Nullable Player shooter, ItemStack ammo, Entity defaultProjectile) {
                if (shooter == null) return defaultProjectile;
                ammo.hurtAndBreak(1, shooter, EquipmentSlot.MAINHAND);
                ThrownTrident trident = new ThrownTrident(shooter.level(), shooter, ammo);
                trident.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, 5.0F, 0.0F);
                if (shooter.getAbilities().instabuild) trident.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
                return trident;
            }
        });
        register(stack -> stack.is(Items.ENDER_PEARL), new RailgunProjectile() {
            @Override
            public Entity projectile(@Nullable Player shooter, ItemStack ammo, Entity defaultProjectile) {
                if (shooter == null) return defaultProjectile;
                ThrownEnderpearl pearl = new ThrownEnderpearl(shooter.level(), shooter, ammo);
                pearl.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, 2.5F, 0.0F);
                return pearl;
            }
        });
    }
}
