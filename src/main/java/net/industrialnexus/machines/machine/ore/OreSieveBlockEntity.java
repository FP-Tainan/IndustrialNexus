package net.industrialnexus.machines.machine.ore;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.OreFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Peneira de fluidos ({@code OreSieveTile}): 100 CL de carne de minério fermentada + 1 areia = 1 pó do material (ou
 * material bruto). Também faz lingote de slime rosa: 2.000 CL de slime rosa + 1 lingote de ferro. 2.000 FE a 40 FE/t.
 */
public class OreSieveBlockEntity extends ElectricMachineBlockEntity {
    private final MachineTank input;
    private final MachineInventory sieve;
    private final MachineInventory output;

    public OreSieveBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ORE_SIEVE.get(), pos, state, 2_000, 40);
        this.input = addTank("input", 8_000, DyeColor.BLUE, 70, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.FERMENTED_ORE))
                || variant.isOf(IMFluids.fluid(IMFluids.Kind.PINK_SLIME)), true, false);
        this.sieve = addInventory("sieve", 1, DyeColor.GREEN, 98, 26, 1, stack -> stack.is(Items.SAND) || stack.is(Items.IRON_INGOT), false).setLockable();
        this.output = addInventory("output", 1, DyeColor.ORANGE, 126, 44, 1, stack -> false, true);
    }

    @Override
    protected float work() {
        ItemStack sieveItem = this.sieve.getItem(0);
        if (sieveItem.isEmpty()) return 0;
        ItemStack result;
        long cost;
        if (this.input.variant.isOf(IMFluids.fluid(IMFluids.Kind.PINK_SLIME))) {
            if (!sieveItem.is(Items.IRON_INGOT)) return 0;
            result = new ItemStack(IMItems.PINK_SLIME_INGOT.get());
            cost = OreFluids.PINK_SLIME_PER_INGOT;
        } else {
            if (!sieveItem.is(Items.SAND)) return 0;
            result = OreFluids.productOf(OreFluids.material(this.input.variant));
            cost = OreFluids.FERMENTED_PER_PRODUCT;
        }
        if (result.isEmpty() || this.input.amount < cost * MachineTank.MB || !this.output.fits(result)) return 0;
        sieveItem.shrink(1);
        this.sieve.container().setChanged();
        this.input.drain(cost * MachineTank.MB);
        this.output.insert(result, false);
        return 1;
    }

    public MachineTank input() {
        return this.input;
    }

    public MachineInventory sieve() {
        return this.sieve;
    }

    public MachineInventory output() {
        return this.output;
    }
}
