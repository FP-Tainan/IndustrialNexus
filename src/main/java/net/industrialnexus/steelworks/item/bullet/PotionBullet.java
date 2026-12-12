package net.industrialnexus.steelworks.item.bullet;

import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * O cartucho de frasco ({@code PotionBullet}): fere com 1 e solta a poção que leva. A comum vai inteira em quem acerta;
 * a de arremesso espirra num raio de 4 blocos (menos quanto mais longe, inteira em quem levou o tiro); a persistente
 * deixa uma nuvem de 3 blocos.
 *
 * <p>No IE a poção ia num componente próprio que a receita da bancada e a engarrafadora não preenchiam (as duas gravam
 * a poção do jogo), e o frasco saía sempre vazio. Aqui o cartucho lê a poção do jogo ({@code potion_contents}) e o tipo
 * do frasco que a encheu num componente ao lado.
 */
public class PotionBullet extends DamagingBullet {
    /** O tipo de frasco ({@code PotionBullet.PotionType}); sem o componente, o comum. */
    public enum Kind implements StringRepresentable {
        SPLASH("splash"),
        LINGERING("lingering");

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        public static final StreamCodec<ByteBuf, Kind> STREAM_CODEC = ByteBufCodecs.BOOL.map(l -> l ? LINGERING : SPLASH, k -> k == LINGERING);

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        /** O tipo da poção do jogo; {@code null} para a de beber. */
        public static @Nullable Kind of(ItemStack potion) {
            if (potion.is(Items.SPLASH_POTION)) return SPLASH;
            if (potion.is(Items.LINGERING_POTION)) return LINGERING;
            return null;
        }
    }

    public PotionBullet() {
        super(Bullets.REVOLVER_POTION, Bullets.REVOLVER_POTION_TURRET, () -> 1.0, false, false, () -> new ItemStack(SWItems.EMPTY_CASING.get()));
    }

    public static PotionContents contents(ItemStack bullet) {
        return bullet.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    }

    public static @Nullable Kind kind(ItemStack bullet) {
        return bullet.get(SWComponents.POTION_BULLET_KIND.get());
    }

    /** {@code getTranslationKey}: com poção, o de arremesso e o persistente têm nome próprio. */
    @Override
    public String descriptionId(ItemStack bullet, String base) {
        if (!contents(bullet).hasEffects()) return base;
        Kind kind = kind(bullet);
        if (kind == Kind.LINGERING) return base + ".linger";
        if (kind == Kind.SPLASH) return base + ".splash";
        return base;
    }

    @Override
    public void onHitTarget(Level level, HitResult hit, @Nullable UUID shooterId, Entity projectile, boolean headshot, ItemStack bullet) {
        super.onHitTarget(level, hit, shooterId, projectile, headshot, bullet);
        PotionContents contents = contents(bullet);
        if (!(level instanceof ServerLevel server) || !contents.hasEffects()) return;
        LivingEntity shooter = shooter(server, shooterId, projectile) instanceof LivingEntity living ? living : null;
        Kind kind = kind(bullet);
        if (kind == Kind.LINGERING) {
            AreaEffectCloud cloud = new AreaEffectCloud(server, projectile.getX(), projectile.getY(), projectile.getZ());
            cloud.setOwner(shooter);
            cloud.setRadius(3.0F);
            cloud.setRadiusOnUse(-0.5F);
            cloud.setWaitTime(10);
            cloud.setRadiusPerTick(-cloud.getRadius() / cloud.getDuration());
            cloud.setPotionContents(contents);
            // como no IE: os efeitos entram de novo por cima da poção, e a nuvem os aplica duas vezes
            for (MobEffectInstance effect : contents.getAllEffects()) {
                cloud.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration(), effect.getAmplifier()));
            }
            server.addFreshEntity(cloud);
        } else if (kind != Kind.SPLASH) {
            if (hit instanceof EntityHitResult target && target.getEntity() instanceof LivingEntity living) {
                for (MobEffectInstance effect : contents.getAllEffects()) {
                    living.addEffect(effect.getDuration() < 1 ? new MobEffectInstance(effect.getEffect(), 1) : new MobEffectInstance(effect));
                }
            }
        } else {
            List<LivingEntity> around = server.getEntitiesOfClass(LivingEntity.class, projectile.getBoundingBox().inflate(4.0, 2.0, 4.0));
            for (LivingEntity living : around) {
                if (!living.isAffectedByPotions()) continue;
                double dist = projectile.distanceToSqr(living);
                if (dist >= 16.0) continue;
                double scale = hit instanceof EntityHitResult target && living == target.getEntity() ? 1.0 : 1.0 - Math.sqrt(dist) / 4.0;
                for (MobEffectInstance effect : contents.getAllEffects()) {
                    MobEffect mobEffect = effect.getEffect().value();
                    if (mobEffect.isInstantaneous()) {
                        mobEffect.applyInstantaneousEffect(server, projectile, shooter, living, effect.getAmplifier(), scale);
                    } else {
                        int duration = (int) (scale * effect.getDuration() + 0.5);
                        if (duration > 20) living.addEffect(new MobEffectInstance(effect.getEffect(), duration, effect.getAmplifier()));
                    }
                }
            }
        }
        server.levelEvent(LevelEvent.PARTICLES_SPELL_POTION_SPLASH, projectile.blockPosition(), contents.getColor());
    }
}
