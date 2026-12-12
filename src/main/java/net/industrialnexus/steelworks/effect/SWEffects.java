package net.industrialnexus.steelworks.effect;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;

/** Efeitos do Steelworks ({@code IEPotions}). */
public final class SWEffects {
    /** {@code IETags.concreteForFeet}: onde os pés ficam presos. */
    public static final TagKey<Block> CONCRETE_FOR_FEET = TagKey.create(Registries.BLOCK, Steelworks.id("concrete_for_concrete_feet"));

    private static Holder<MobEffect> concreteFeet;
    private static Holder<MobEffect> incognito;
    private static Holder<MobEffect> stunned;
    private static Holder<MobEffect> flammable;
    private static Holder<MobEffect> conductive;
    private static Holder<MobEffect> sticky;
    private static Holder<MobEffect> flashed;
    /**
     * O dano elétrico que o condutivo aumenta: no IE, o de nome {@code flux}, o do arame farpado e todo
     * {@code ElectricDamageSource} (a bobina de Tesla e o choque dos fios).
     */
    public static final TagKey<DamageType> ELECTRIC = TagKey.create(Registries.DAMAGE_TYPE, Steelworks.id("electric"));

    private SWEffects() {}

    public static void init() {
        concreteFeet = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("concrete_feet"), new ConcreteFeet());
        incognito = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("incognito"), new Incognito());
        // {@code STUNNED}: não faz nada sozinho; só não deixa enderman e shulker se teleportarem (SpawnInterdiction)
        stunned = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("stunned"), new MobEffect(MobEffectCategory.HARMFUL, 6441624) {});
        // fatia 8i: os do lança-químicos e dos fluidos. Inflamável e condutivo só pesam no dano (damageMultiplier); o
        // pegajoso freia o passo em 20% e o salto (jumpPenalty)
        flammable = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("flammable"), new MobEffect(MobEffectCategory.HARMFUL, 9387807) {});
        conductive = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("conductive"), new MobEffect(MobEffectCategory.HARMFUL, 6881280) {});
        sticky = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("sticky"), new MobEffect(MobEffectCategory.HARMFUL, 10250240) {}
                .addAttributeModifier(Attributes.MOVEMENT_SPEED, Steelworks.id("sticky_movement"), -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        // fatia 8k: o clarão do escudo; freia o passo em 15% e, no cliente, enche a vista de branco (FogRendererMixin)
        flashed = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("flashed"), new MobEffect(MobEffectCategory.HARMFUL, 6441624) {}
                .addAttributeModifier(Attributes.MOVEMENT_SPEED, Steelworks.id("flashed_movement"), -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    public static Holder<MobEffect> concreteFeet() {
        return concreteFeet;
    }

    public static Holder<MobEffect> incognito() {
        return incognito;
    }

    /** Ofuscado ({@code FLASHED}): o clarão do escudo. */
    public static Holder<MobEffect> flashed() {
        return flashed;
    }

    /** Atordoado ({@code STUNNED}): o choque da bobina de Tesla. */
    public static Holder<MobEffect> stunned() {
        return stunned;
    }

    /** Inflamável ({@code FLAMMABLE}): creosoto e biodiesel. */
    public static Holder<MobEffect> flammable() {
        return flammable;
    }

    /** Condutivo ({@code CONDUCTIVE}): ácido de redstone. */
    public static Holder<MobEffect> conductive() {
        return conductive;
    }

    /** Pegajoso ({@code STICKY}): resina fenólica. */
    public static Holder<MobEffect> sticky() {
        return sticky;
    }

    /**
     * {@code onLivingAttacked} do IE (o dano já sem a armadura e a proteção, antes da absorção): fogo em quem está
     * inflamável e choque em quem está condutivo machucam 1,5 + amp² × 0,5 vezes mais.
     */
    public static float damageMultiplier(LivingEntity entity, DamageSource source) {
        float mod = 1.0F;
        if (flammable == null) return mod;
        MobEffectInstance effect = entity.getEffect(flammable);
        if (effect != null && source.is(DamageTypeTags.IS_FIRE)) mod *= 1.5F + effect.getAmplifier() * effect.getAmplifier() * 0.5F;
        effect = entity.getEffect(conductive);
        if (effect != null && source.is(ELECTRIC)) mod *= 1.5F + effect.getAmplifier() * effect.getAmplifier() * 0.5F;
        return mod;
    }

    /** {@code onLivingJump} do IE: o pegajoso tira (amp + 1) × 0,2 da subida do salto. */
    public static double jumpPenalty(LivingEntity entity) {
        if (sticky == null) return 0.0;
        MobEffectInstance effect = entity.getEffect(sticky);
        return effect == null ? 0.0 : (effect.getAmplifier() + 1) * 0.2F;
    }

    /**
     * Incógnito ({@code INCOGNITO}): agachado e parado dentro do caixote vestido. Não é empurrado (resistência a
     * repulsão mais 1); some ao levantar, ao andar ou sem o caixote no peito, e avisa os clientes que o disfarce acabou.
     */
    static final class Incognito extends MobEffect {
        Incognito() {
            super(MobEffectCategory.BENEFICIAL, 6441624);
            addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, Steelworks.id("incognito"), 1.0, AttributeModifier.Operation.ADD_VALUE);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            if (net.industrialnexus.steelworks.logic.CrateDisguise.keepsDisguise(entity)) return true;
            net.industrialnexus.steelworks.logic.CrateDisguise.sync(level.getServer(), entity, false);
            return false;
        }
    }

    /**
     * Pés de concreto ({@code CONCRETE_FEET}): o concreto endureceu em volta de quem estava dentro. Não anda (velocidade
     * menos 200%) nem pula ({@code onLivingJump} do IE zera o salto; aqui o salto também perde 200%), até sair do bloco
     * de concreto — quebrando-o, por exemplo; então o efeito some sozinho.
     */
    static final class ConcreteFeet extends MobEffect {
        ConcreteFeet() {
            super(MobEffectCategory.HARMFUL, 6441624);
            addAttributeModifier(Attributes.MOVEMENT_SPEED, Steelworks.id("concrete_feet_movement"), -2.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            addAttributeModifier(Attributes.JUMP_STRENGTH, Steelworks.id("concrete_feet_jump"), -2.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return true;
        }

        /** Some quando o bloco dos pés já não é concreto. */
        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            return level.getBlockState(entity.blockPosition()).is(CONCRETE_FOR_FEET);
        }
    }
}
