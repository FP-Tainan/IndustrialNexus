package net.industrialnexus.steelworks.fluid;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;

/**
 * O que os fluidos do Steelworks fazem com quem entra neles ({@code IEFluidBlock.setEffect} em {@code IEContent}):
 * creosoto e biodiesel deixam inflamável, etanol e acetaldeído enjoam, o concreto líquido prende, o ácido de redstone
 * deixa condutivo e a resina, pegajoso. O efeito volta a cada tique que se passa dentro.
 */
public final class FluidEffects {
    private record Effect(Supplier<Holder<MobEffect>> effect, int duration, int amplifier) {}

    private static final Map<Block, Effect> EFFECTS = new IdentityHashMap<>();

    private FluidEffects() {}

    public static void init() {
        put(IC2Fluids.CREOSOTE, SWEffects::flammable, 100, 0);
        put(IC2Fluids.ETHANOL, () -> MobEffects.NAUSEA, 70, 0);
        put(IC2Fluids.BIODIESEL, SWEffects::flammable, 100, 1);
        put(IC2Fluids.HIGH_POWER_BIODIESEL, SWEffects::flammable, 100, 2);
        put(IC2Fluids.LIQUID_CONCRETE, () -> MobEffects.SLOWNESS, 20, 3);
        put(IC2Fluids.REDSTONE_ACID, SWEffects::conductive, 100, 1);
        put(IC2Fluids.ACETALDEHYDE, () -> MobEffects.NAUSEA, 70, 0);
        put(IC2Fluids.PHENOLIC_RESIN, SWEffects::sticky, 40, 1);
    }

    private static void put(IC2Fluids.Entry fluid, Supplier<Holder<MobEffect>> effect, int duration, int amplifier) {
        EFFECTS.put(fluid.block().get(), new Effect(effect, duration, amplifier));
    }

    /** {@code IEFluidBlock.entityInside}, chamado pelos blocos de líquido do Nexus. */
    public static void entityInside(Block block, Entity entity) {
        Effect effect = EFFECTS.get(block);
        if (effect != null && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(effect.effect().get(), effect.duration(), effect.amplifier()));
        }
    }
}
