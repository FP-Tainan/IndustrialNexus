package net.industrialnexus.machines.machine.ore;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.OreFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lavadora de minério ({@code OreWasherTile}): 1 minério + 200 CL de carne líquida = 150 CL de carne de minério crua
 * daquele material. 8.000 FE a 60 FE/t.
 */
public class OreWasherBlockEntity extends ElectricMachineBlockEntity {
    private final MachineTank meat;
    private final MachineTank output;
    private final MachineInventory ore;

    public OreWasherBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ORE_WASHER.get(), pos, state, 8_000, 60);
        this.meat = addTank("meat", 8_000, DyeColor.BLUE, 60, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.MEAT)), true, false);
        this.output = addTank("output", 8_000, DyeColor.ORANGE, 136, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.RAW_ORE)), false, true);
        this.ore = addInventory("ore", 1, DyeColor.GREEN, 98, 26, 1, stack -> !OreFluids.productOf(OreFluids.materialOf(stack)).isEmpty(), false).setLockable();
    }

    @Override
    protected float work() {
        ItemStack stack = this.ore.getItem(0);
        String material = OreFluids.materialOf(stack);
        if (material == null || OreFluids.productOf(material).isEmpty()) return 0;
        FluidVariant raw = OreFluids.raw(material);
        if (!this.meat.has(IMFluids.fluid(IMFluids.Kind.MEAT), OreFluids.MEAT_PER_ORE * MachineTank.MB)) return 0;
        if (!this.output.accepts(raw, OreFluids.RAW_PER_ORE * MachineTank.MB)) return 0;
        stack.shrink(1);
        this.ore.container().setChanged();
        this.meat.drain(OreFluids.MEAT_PER_ORE * MachineTank.MB);
        this.output.fill(raw, OreFluids.RAW_PER_ORE * MachineTank.MB);
        return 1;
    }

    public MachineTank meat() {
        return this.meat;
    }

    public MachineTank output() {
        return this.output;
    }

    public MachineInventory ore() {
        return this.ore;
    }
}
