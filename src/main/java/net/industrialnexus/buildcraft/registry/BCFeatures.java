package net.industrialnexus.buildcraft.registry;

import net.industrialnexus.buildcraft.BuildCraftReborn;
import net.industrialnexus.buildcraft.core.world.SpringFeature;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Geração de mundo do BuildCraft Reborn (os posicionamentos ficam em data/industrialnexus/worldgen). */
public final class BCFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, BuildCraftReborn.MODID);

    public static final RegistryObject<SpringFeature> WATER_SPRING = FEATURES.register("water_spring", SpringFeature::new);
    public static final RegistryObject<net.industrialnexus.buildcraft.energy.world.OilWellFeature> OIL_WELL =
            FEATURES.register("oil_well", net.industrialnexus.buildcraft.energy.world.OilWellFeature::new);

    private BCFeatures() {}
}
