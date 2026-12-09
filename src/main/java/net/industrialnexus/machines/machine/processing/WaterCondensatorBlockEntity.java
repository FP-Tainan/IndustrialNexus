package net.industrialnexus.machines.machine.processing;

import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Condensador de água ({@code WaterCondesatorTile}): com 2 ou mais fontes de água encostadas, gera 100 CL/t por fonte
 * (até 600 CL/t) sem gastar as fontes nem energia.
 */
public class WaterCondensatorBlockEntity extends MachineBlockEntity {
    public static final int PER_SOURCE = 100;

    private final MachineTank water;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;

    public WaterCondensatorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.WATER_CONDENSATOR.get(), pos, state, 0);
        this.water = addTank("water", 8_000, DyeColor.BLUE, 16, 25, variant -> variant.isOf(Fluids.WATER), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 38, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 38, 61, 1, stack -> false, true);
    }

    @Override
    public void serverTick() {
        if (this.level == null) return;
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.water);
        int sources = 0;
        for (Direction direction : Direction.values()) {
            FluidState fluid = this.level.getFluidState(this.worldPosition.relative(direction));
            if (fluid.getType() == Fluids.WATER && fluid.isSource()) sources++;
        }
        if (sources >= 2 && this.water.room() > 0) this.water.fill(Fluids.WATER, sources * PER_SOURCE * MachineTank.MB);
    }

    public MachineTank water() {
        return this.water;
    }
}
