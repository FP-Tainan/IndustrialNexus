package net.industrialnexus.machines.machine.generator;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/** Gerador de proteína: 320 FE/t = 32.000 CW a 2.400 MV; 2.240 FE (224 CWh) por CL. */
public class ProteinGeneratorBlockEntity extends ReactorGeneratorBlockEntity {
    public ProteinGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.PROTEIN_GENERATOR.get(), pos, state, 320);
    }

    @Override
    protected Fluid fluid() {
        return IMFluids.fluid(IMFluids.Kind.PROTEIN);
    }
}
