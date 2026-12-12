package net.industrialnexus.steelworks.fluid;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;

/**
 * Os fluidos do Steelworks que não cabem nos do Industrial Core ({@code IC2Fluids}): só a poção líquida, que não tem
 * bloco e guarda a poção nos componentes.
 */
public final class SWFluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Steelworks.MODID);

    /** {@code IEFluids.POTION}: o balde dela é o balde de poção. */
    public static final RegistryObject<PotionFluid> POTION = FLUIDS.register("potion",
            () -> new PotionFluid(Fluid.Properties.of().bucketItem(SWItems.ITEMS.key("potion_bucket"))));

    private SWFluids() {}
}
