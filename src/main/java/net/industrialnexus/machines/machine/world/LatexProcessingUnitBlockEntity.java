package net.industrialnexus.machines.machine.world;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Unidade de processamento de látex ({@code LatexProcessingUnitTile}): 1.000 CL de água + 75 CL de látex viram uma
 * borracha seca pequena. 200 FE por operação a 5 FE/t (20 CWh a 500 CW, 40 ticks).
 */
public class LatexProcessingUnitBlockEntity extends ElectricMachineBlockEntity {
    public static final int WATER_PER_OPERATION = 1_000;
    public static final int LATEX_PER_OPERATION = 75;

    private final MachineTank water;
    private final MachineTank latex;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final MachineInventory output;

    public LatexProcessingUnitBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.LATEX_PROCESSING_UNIT.get(), pos, state, 200, 5);
        this.water = addTank("water", 8_000, DyeColor.BLUE, 46, 25, variant -> variant.isOf(Fluids.WATER), true, false);
        this.latex = addTank("latex", 8_000, DyeColor.GRAY, 67, 25, variant -> variant.isOf(latexFluid()), true, false);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 88, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 88, 61, 1, stack -> false, true);
        this.output = addInventory("output", 9, DyeColor.ORANGE, 111, 25, 3, stack -> false, true);
    }

    private static Fluid latexFluid() {
        return IMFluids.fluid(IMFluids.Kind.LATEX);
    }

    @Override
    protected void tickMachine() {
        if (!MachineFluids.drainIntoTank(this.containerIn.container(), this.containerOut.container(), this.water.exposed())) {
            MachineFluids.drainIntoTank(this.containerIn.container(), this.containerOut.container(), this.latex.exposed());
        }
    }

    @Override
    protected float work() {
        ItemStack rubber = new ItemStack(IMItems.TINYDRYRUBBER.get());
        if (!this.water.has(Fluids.WATER, WATER_PER_OPERATION * MachineTank.MB)
                || !this.latex.has(latexFluid(), LATEX_PER_OPERATION * MachineTank.MB) || !this.output.fits(rubber)) {
            return 0;
        }
        this.water.drain(WATER_PER_OPERATION * MachineTank.MB);
        this.latex.drain(LATEX_PER_OPERATION * MachineTank.MB);
        this.output.insert(rubber, false);
        return 1;
    }

    public MachineTank water() {
        return this.water;
    }

    public MachineTank latex() {
        return this.latex;
    }

    public MachineInventory output() {
        return this.output;
    }
}
