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

/** Reator de proteína: carnes, ovos, peixes e cabeças viram proteína. */
public class ProteinReactorBlockEntity extends ReactorBlockEntity {
    public static final TagKey<Item> INPUTS = TagKey.create(Registries.ITEM, IndustrialMachines.id("protein_reactor_inputs"));

    public ProteinReactorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.PROTEIN_REACTOR.get(), pos, state);
    }

    @Override
    protected TagKey<Item> inputs() {
        return INPUTS;
    }

    @Override
    protected Fluid fluid() {
        return IMFluids.fluid(IMFluids.Kind.PROTEIN);
    }
}
