package net.industrialnexus.steelworks.item.chemthrower;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.nexus.mixin.ConcretePowderBlockAccessor;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.entity.ChemthrowerShot;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.SnowyBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * O que cada fluido faz ao ser espirrado ({@code ChemthrowerHandler} e {@code ChemthrowerEffects} do IE), pelo rótulo
 * do fluido, o primeiro que servir. Água apaga; concreto endurece em concreto de secagem rápida e prende os pés; o
 * herbicida mata folhas e grama; creosoto e biodiesel deixam inflamável, a resina pegajoso, o ácido de redstone
 * condutivo (e oxida o cobre). Inflamáveis acendem com a chama piloto.
 */
public final class ChemthrowerEffects {
    private static final List<Pair<TagKey<Fluid>, Effect>> EFFECTS = new ArrayList<>();
    private static final Set<TagKey<Fluid>> FLAMMABLE = new HashSet<>();

    public static final TagKey<Fluid> POTION = c("potion");
    public static final TagKey<Fluid> CONCRETE = c("concrete");
    public static final TagKey<Fluid> HERBICIDE = c("herbicide");
    public static final TagKey<Fluid> CREOSOTE = c("creosote");
    public static final TagKey<Fluid> BIODIESEL = c("biodiesel");
    public static final TagKey<Fluid> HIGH_POWER_BIODIESEL = c("high_power_biodiesel");
    public static final TagKey<Fluid> ETHANOL = c("ethanol");
    public static final TagKey<Fluid> ACETALDEHYDE = c("acetaldehyde");
    public static final TagKey<Fluid> PHENOLIC_RESIN = c("phenolic_resin");
    public static final TagKey<Fluid> REDSTONE_ACID = c("redstone_acid");

    private ChemthrowerEffects() {}

    private static TagKey<Fluid> c(String path) {
        return TagKey.create(Registries.FLUID, Identifier.fromNamespaceAndPath("c", path));
    }

    public static void register(TagKey<Fluid> tag, Effect effect) {
        EFFECTS.add(Pair.of(tag, effect));
    }

    public static void registerFlammable(TagKey<Fluid> tag) {
        FLAMMABLE.add(tag);
    }

    public static @Nullable Effect get(@Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (Pair<TagKey<Fluid>, Effect> entry : EFFECTS) {
            if (is(fluid, entry.getFirst())) return entry.getSecond();
        }
        return null;
    }

    public static boolean isFlammable(@Nullable Fluid fluid) {
        if (fluid == null) return false;
        for (TagKey<Fluid> tag : FLAMMABLE) {
            if (is(fluid, tag)) return true;
        }
        return false;
    }

    public static boolean is(Fluid fluid, TagKey<Fluid> tag) {
        return BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(tag);
    }

    /**
     * {@code invulnerableTime *= 0.75} do IE: o próximo jato fere mais cedo. Na 26.4 a espera dos vivos é
     * {@code damageCooldownTime}; o campo antigo só vale para o resto.
     */
    public static void shortenCooldown(Entity entity) {
        if (entity instanceof LivingEntity living) living.damageCooldownTime = (int) (living.damageCooldownTime * 0.75);
        else entity.setInvulnerableTime((int) (entity.getInvulnerableTime() * 0.75));
    }

    /** O que o IE registra. */
    public static void init() {
        register(FluidTags.WATER, new Extinguish());
        // fatia 8w: a poção líquida dá os efeitos dela — os instantâneos inteiros, os outros por um vigésimo do tempo
        register(POTION, new Effect() {
            @Override
            public void applyToEntity(LivingEntity target, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {
                net.minecraft.world.item.alchemy.PotionContents contents = fluid.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
                if (contents == null || !(target.level() instanceof ServerLevel level)) return;
                for (MobEffectInstance instance : contents.getAllEffects()) {
                    MobEffect effect = instance.getEffect().value();
                    if (effect.isInstantaneous()) {
                        effect.applyInstantaneousEffect(level, projectile, shooter, target, instance.getAmplifier(), 1.0);
                    } else {
                        target.addEffect(new MobEffectInstance(instance.getEffect(), (int) Math.ceil(instance.getDuration() * 0.05), instance.getAmplifier()));
                    }
                }
            }
        });
        register(CONCRETE, new Effect() {
            @Override
            public void applyToEntity(LivingEntity target, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {
                hitConcrete((ServerLevel) target.level(), target.blockPosition());
            }

            @Override
            public void applyToBlock(ServerLevel level, HitResult hit, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {
                if (!(hit instanceof BlockHitResult blockHit)) return;
                if (level.getBlockState(blockHit.getBlockPos()).is(SWBlocks.CONCRETE_SPRAYED.get())) return;
                BlockPos pos = blockHit.getBlockPos().relative(blockHit.getDirection());
                if (!level.isEmptyBlock(pos)) return;
                if (level.getEntitiesOfClass(ChemthrowerShot.class, new AABB(pos)).size() >= 8) hitConcrete(level, pos);
            }
        });
        register(HERBICIDE, new Effect() {
            @Override
            public void applyToBlock(ServerLevel level, HitResult hit, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {
                if (!(hit instanceof BlockHitResult blockHit)) return;
                BlockPos pos = blockHit.getBlockPos();
                BlockState state = level.getBlockState(pos);
                if (state.is(BlockTags.LEAVES)) {
                    level.removeBlock(pos, false);
                } else if (state.getBlock() instanceof SnowyBlock || state.is(Blocks.FARMLAND)) {
                    level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
                    if (level.getBlockState(pos.above()).getBlock() instanceof VegetationBlock) level.removeBlock(pos.above(), false);
                }
                for (ChemthrowerShot shot : level.getEntitiesOfClass(ChemthrowerShot.class, new AABB(pos).inflate(0.25))) shot.discard();
            }
        });
        register(CREOSOTE, new Potion(SWEffects::flammable, 140, 0));
        registerFlammable(CREOSOTE);
        register(BIODIESEL, new Potion(SWEffects::flammable, 140, 1));
        registerFlammable(BIODIESEL);
        register(HIGH_POWER_BIODIESEL, new Potion(SWEffects::flammable, 140, 1));
        registerFlammable(HIGH_POWER_BIODIESEL);
        registerFlammable(ETHANOL);
        registerFlammable(ACETALDEHYDE);
        register(PHENOLIC_RESIN, new Potion(SWEffects::sticky, 140, 1));
        register(REDSTONE_ACID, new Potion(SWEffects::conductive, 140, 1) {
            @Override
            public void applyToBlock(ServerLevel level, HitResult hit, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {
                if (!(hit instanceof BlockHitResult blockHit)) return;
                BlockState state = level.getBlockState(blockHit.getBlockPos());
                if (state.getBlock() instanceof WeatheringCopper copper) copper.changeOverTime(state, level, blockHit.getBlockPos(), level.getRandom());
            }
        });
    }

    /** O concreto endurece no bloco: as gotas somem e quem estiver ali fica de pés de concreto, sem prazo. */
    private static void hitConcrete(ServerLevel level, BlockPos pos) {
        AABB box = new AABB(pos);
        for (ChemthrowerShot shot : level.getEntitiesOfClass(ChemthrowerShot.class, box)) shot.discard();
        level.setBlockAndUpdate(pos, SWBlocks.CONCRETE_SPRAYED.get().defaultBlockState());
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
            living.addEffect(new MobEffectInstance(SWEffects.concreteFeet(), MobEffectInstance.INFINITE_DURATION));
        }
    }

    /** {@code ChemthrowerEffect}. */
    public abstract static class Effect {
        public void applyToEntity(LivingEntity target, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {}

        public void applyToBlock(ServerLevel level, HitResult hit, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {}
    }

    /** {@code ChemthrowerEffect_Potion} sem dano (o IE registra todas com fonte nula): o efeito, sempre. */
    public static class Potion extends Effect {
        private final Supplier<Holder<MobEffect>> effect;
        private final int duration;
        private final int amplifier;

        public Potion(Supplier<Holder<MobEffect>> effect, int duration, int amplifier) {
            this.effect = effect;
            this.duration = duration;
            this.amplifier = amplifier;
        }

        @Override
        public void applyToEntity(LivingEntity target, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {
            target.addEffect(new MobEffectInstance(this.effect.get(), this.duration, this.amplifier));
        }
    }

    /**
     * {@code ChemthrowerEffect_Extinguish}: apaga quem está pegando fogo e afoga um pouco blazes e endermen (3 de dano,
     * do atirador); no bloco, endurece o pó de concreto e apaga o fogo da face atingida.
     */
    public static class Extinguish extends Effect {
        @Override
        public void applyToEntity(LivingEntity target, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {
            if (target.isOnFire()) target.clearFire();
            if (target instanceof Blaze || target instanceof Enderman) {
                DamageSource drown = target.damageSources().drown();
                DamageSource source = shooter == null ? drown : new DamageSource(drown.typeHolder(), shooter);
                if (target.hurtServer((ServerLevel) target.level(), source, 3.0F)) shortenCooldown(target);
            }
        }

        @Override
        public void applyToBlock(ServerLevel level, HitResult hit, @Nullable Player shooter, @Nullable Entity projectile, ItemStack thrower, FluidVariant fluid) {
            if (!(hit instanceof BlockHitResult blockHit)) return;
            BlockPos pos = blockHit.getBlockPos();
            Block block = level.getBlockState(pos).getBlock();
            if (block instanceof ConcretePowderBlock powder) {
                level.setBlock(pos, ((ConcretePowderBlockAccessor) powder).industrialnexus$concrete().defaultBlockState(), Block.UPDATE_ALL);
            }
            BlockPos side = pos.relative(blockHit.getDirection());
            if (level.getBlockState(side).getBlock() instanceof FireBlock) level.removeBlock(side, false);
        }
    }
}
