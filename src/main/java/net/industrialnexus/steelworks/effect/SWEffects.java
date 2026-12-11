package net.industrialnexus.steelworks.effect;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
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

    private SWEffects() {}

    public static void init() {
        concreteFeet = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("concrete_feet"), new ConcreteFeet());
        incognito = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("incognito"), new Incognito());
        // {@code STUNNED}: não faz nada sozinho; só não deixa enderman e shulker se teleportarem (SpawnInterdiction)
        stunned = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Steelworks.id("stunned"), new MobEffect(MobEffectCategory.HARMFUL, 6441624) {});
    }

    public static Holder<MobEffect> concreteFeet() {
        return concreteFeet;
    }

    public static Holder<MobEffect> incognito() {
        return incognito;
    }

    /** Atordoado ({@code STUNNED}): o choque da bobina de Tesla. */
    public static Holder<MobEffect> stunned() {
        return stunned;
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
