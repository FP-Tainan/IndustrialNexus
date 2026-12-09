package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Coletor de esgoto ({@code AnimalByproductRecolectorTile}): recolhe esgoto dos animais em cima da máquina, 15 CL por
 * adulto e 5 por filhote, até ~150 CL por operação. 40 FE a 2 FE/t.
 */
public class AnimalByproductRecolectorBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final int SEWAGE_ADULT = 15;
    public static final int SEWAGE_BABY = 5;
    public static final int MAX_SEWAGE_OPERATION = 150;

    private final MachineTank sewage;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;

    public AnimalByproductRecolectorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ANIMAL_BYPRODUCT_RECOLECTOR.get(), pos, state, 40, 2, RangeType.UP, 11, 0, true);
        this.sewage = addTank("sewage", 8_000, DyeColor.BROWN, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.SEWAGE)), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 72, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 72, 61, 1, stack -> false, true);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.sewage);
    }

    @Override
    protected float work() {
        if (this.level == null) return 0;
        int total = 0;
        for (AgeableMob mob : this.level.getEntitiesOfClass(AgeableMob.class, workingArea())) {
            int amount = mob.isBaby() ? SEWAGE_BABY : SEWAGE_ADULT;
            this.sewage.fill(IMFluids.fluid(IMFluids.Kind.SEWAGE), amount * MachineTank.MB);
            total += amount;
            if (total > MAX_SEWAGE_OPERATION) break;
        }
        return total > 0 ? 1 : 0;
    }

    public MachineTank sewage() {
        return this.sewage;
    }
}
