package net.industrialnexus.buildcraft.registry;

import net.industrialnexus.buildcraft.BuildCraftReborn;
import net.industrialnexus.buildcraft.core.world.SpringFeature;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Geração de mundo do BuildCraft Reborn (os posicionamentos ficam em data/industrialnexus/worldgen). */
public final class BCFeatures {
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends Feature>> FEATURES = DeferredRegister.create(Registries.FEATURE_TYPE, BuildCraftReborn.MODID);

    public static final RegistryObject<com.mojang.serialization.MapCodec<SpringFeature>> WATER_SPRING = FEATURES.register("water_spring", () -> SpringFeature.CODEC);
    public static final RegistryObject<com.mojang.serialization.MapCodec<net.industrialnexus.buildcraft.energy.world.OilWellFeature>> OIL_WELL =
            FEATURES.register("oil_well", () -> net.industrialnexus.buildcraft.energy.world.OilWellFeature.CODEC);

    private BCFeatures() {}
}
