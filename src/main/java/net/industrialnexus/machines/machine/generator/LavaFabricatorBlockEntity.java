package net.industrialnexus.machines.machine.generator;

import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Fabricador de lava ({@code LavaFabricatorTile}): 200.000 FE (20.000 CWh) viram 1 balde de lava; para quando o
 * tanque passa de 7.000 CL. Potência enorme, só em 13.800 MV.
 */
public class LavaFabricatorBlockEntity extends ElectricMachineBlockEntity {
    private final MachineTank tank;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;

    public LavaFabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.LAVA_FABRICATOR.get(), pos, state, 200_000, 200_000);
        this.tank = addTank("lava", 8_000, DyeColor.ORANGE, 50, 25, variant -> variant.isOf(Fluids.LAVA), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 72, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 72, 61, 1, stack -> false, true);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.tank);
    }

    @Override
    protected float work() {
        if (this.tank.amountMb() > 7_000) return 0;
        this.tank.fill(Fluids.LAVA, 1_000 * MachineTank.MB);
        return 1;
    }

    public MachineTank tank() {
        return this.tank;
    }
}
