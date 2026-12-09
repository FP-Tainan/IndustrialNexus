package net.industrialnexus.machines.machine.agriculture;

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

/** Composteira de esgoto ({@code SewageCompostSolidifierTile}): 2.000 CL de esgoto viram 1 fertilizante. 1.000 FE a 10 FE/t. */
public class SewageComposterBlockEntity extends ElectricMachineBlockEntity {
    public static final int SEWAGE_PER_FERTILIZER = 2_000;

    private final MachineTank sewage;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final MachineInventory output;

    public SewageComposterBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.SEWAGE_COMPOSTER_SOLIDIFIER.get(), pos, state, 1_000, 10);
        this.sewage = addTank("sewage", 8_000, DyeColor.BROWN, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.SEWAGE)), true, false);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 72, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 72, 61, 1, stack -> false, true);
        this.output = addInventory("output", 12, DyeColor.ORANGE, 93, 25, 4, stack -> false, true);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.drainIntoTank(this.containerIn.container(), this.containerOut.container(), this.sewage.exposed());
    }

    @Override
    protected float work() {
        ItemStack fertilizer = new ItemStack(IMItems.FERTILIZER.get());
        if (!this.sewage.has(IMFluids.fluid(IMFluids.Kind.SEWAGE), SEWAGE_PER_FERTILIZER * MachineTank.MB) || !this.output.fits(fertilizer)) return 0;
        this.sewage.drain(SEWAGE_PER_FERTILIZER * MachineTank.MB);
        this.output.insert(fertilizer, false);
        return 1;
    }

    public MachineTank sewage() {
        return this.sewage;
    }

    public MachineInventory output() {
        return this.output;
    }
}
