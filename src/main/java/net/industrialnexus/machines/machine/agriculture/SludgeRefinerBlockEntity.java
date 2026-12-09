package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Refinaria de lodo ({@code SludgeRefinerTile}): 1.000 CL de lodo viram um item sorteado (argila, terra, cascalho,
 * areias, micélio, podzol, areia das almas; pesos do original, total 27). 200 FE a 10 FE/t.
 */
public class SludgeRefinerBlockEntity extends ElectricMachineBlockEntity {
    public static final int SLUDGE_PER_OPERATION = 1_000;

    public record Output(Item item, int weight) {}

    public static final List<Output> OUTPUTS = List.of(
            new Output(Items.CLAY_BALL, 4), new Output(Items.CLAY, 1), new Output(Items.DIRT, 4), new Output(Items.GRAVEL, 4),
            new Output(Items.MYCELIUM, 1), new Output(Items.PODZOL, 1), new Output(Items.SAND, 4), new Output(Items.RED_SAND, 4),
            new Output(Items.SOUL_SAND, 4));
    private static final int TOTAL_WEIGHT = OUTPUTS.stream().mapToInt(Output::weight).sum();

    private final MachineTank sludge;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final MachineInventory output;

    public SludgeRefinerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.SLUDGE_REFINER.get(), pos, state, 200, 10);
        this.sludge = addTank("sludge", 8_000, DyeColor.BLACK, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.SLUDGE)), true, false);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 72, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 72, 61, 1, stack -> false, true);
        this.output = addInventory("output", 12, DyeColor.BROWN, 93, 25, 4, stack -> false, true);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.drainIntoTank(this.containerIn.container(), this.containerOut.container(), this.sludge.exposed());
    }

    @Override
    protected float work() {
        if (this.level == null || !this.sludge.has(IMFluids.fluid(IMFluids.Kind.SLUDGE), SLUDGE_PER_OPERATION * MachineTank.MB)) return 0;
        int roll = this.level.getRandom().nextInt(TOTAL_WEIGHT);
        Item item = OUTPUTS.getLast().item();
        for (Output candidate : OUTPUTS) {
            roll -= candidate.weight();
            if (roll < 0) {
                item = candidate.item();
                break;
            }
        }
        ItemStack stack = new ItemStack(item);
        if (!this.output.fits(stack)) return 0;
        this.sludge.drain(SLUDGE_PER_OPERATION * MachineTank.MB);
        this.output.insert(stack, false);
        return 1;
    }

    public MachineTank sludge() {
        return this.sludge;
    }

    public MachineInventory output() {
        return this.output;
    }
}
