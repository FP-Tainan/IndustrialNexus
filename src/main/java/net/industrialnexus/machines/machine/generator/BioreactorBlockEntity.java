package net.industrialnexus.machines.machine.generator;

import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/** Biorreator: sementes, plantas, cogumelos, corantes e mudas viram biocombustível. */
public class BioreactorBlockEntity extends ReactorBlockEntity {
    public static final TagKey<Item> INPUTS = TagKey.create(Registries.ITEM, IndustrialMachines.id("bioreactor_inputs"));

    public BioreactorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.BIOREACTOR.get(), pos, state);
    }

    @Override
    protected TagKey<Item> inputs() {
        return INPUTS;
    }

    @Override
    protected Fluid fluid() {
        return IMFluids.fluid(IMFluids.Kind.BIOFUEL);
    }
}
