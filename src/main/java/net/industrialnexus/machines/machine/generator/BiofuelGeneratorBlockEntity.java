package net.industrialnexus.machines.machine.generator;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/** Gerador de biocombustível: 160 FE/t = 16.000 CW a 1.000 MV; 1.120 FE (112 CWh) por CL. */
public class BiofuelGeneratorBlockEntity extends ReactorGeneratorBlockEntity {
    public BiofuelGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.BIOFUEL_GENERATOR.get(), pos, state, 160);
    }

    @Override
    protected Fluid fluid() {
        return IMFluids.fluid(IMFluids.Kind.BIOFUEL);
    }
}
