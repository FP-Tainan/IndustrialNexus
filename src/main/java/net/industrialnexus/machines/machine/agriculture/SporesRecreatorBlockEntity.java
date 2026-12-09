package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Recriador de esporos ({@code SporesRecreatorTile}): 1 cogumelo + 500 CL de água viram 2 cogumelos do mesmo tipo.
 * 400 FE por operação a 10 FE/t.
 */
public class SporesRecreatorBlockEntity extends ElectricMachineBlockEntity {
    public static final int WATER_PER_OPERATION = 500;

    private final MachineTank water;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final MachineInventory input;
    private final MachineInventory output;

    public SporesRecreatorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.SPORES_RECREATOR.get(), pos, state, 400, 10);
        this.water = addTank("water", 8_000, DyeColor.BLUE, 49, 25, variant -> variant.isOf(Fluids.WATER), true, false);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 70, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 70, 61, 1, stack -> false, true);
        this.input = addInventory("input", 3, DyeColor.RED, 90, 25, 1,
                stack -> stack.is(Items.BROWN_MUSHROOM) || stack.is(Items.RED_MUSHROOM), false);
        this.output = addInventory("output", 9, DyeColor.ORANGE, 113, 25, 3, stack -> false, true);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.drainIntoTank(this.containerIn.container(), this.containerOut.container(), this.water.exposed());
    }

    @Override
    protected float work() {
        for (int slot = 0; slot < this.input.size(); slot++) {
            ItemStack stack = this.input.getItem(slot);
            if (stack.isEmpty()) continue;
            ItemStack spores = stack.copyWithCount(2);
            if (!this.water.has(Fluids.WATER, WATER_PER_OPERATION * MachineTank.MB) || !this.output.fits(spores)) return 0;
            this.output.insert(spores, false);
            this.water.drain(WATER_PER_OPERATION * MachineTank.MB);
            stack.shrink(1);
            this.input.container().setChanged();
            return 1;
        }
        return 0;
    }

    public MachineTank water() {
        return this.water;
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineInventory output() {
        return this.output;
    }
}
