package net.industrialnexus.machines.machine.generator;

import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;

/**
 * Reatores ({@code AbstractReactorTile}): até 9 tipos diferentes de item (um tipo por slot, 16 por slot). Cada
 * operação consome 1 de cada tipo e produz (80 + 10 por tipo extra) CL por item: 80 CL com um tipo, 1.440 CL com
 * nove. 2.000 FE por operação a 10 FE/t. Os itens aceitos ficam em tags (datapacks podem mudar).
 */
public abstract class ReactorBlockEntity extends ElectricMachineBlockEntity {
    public static final int BASE_AMOUNT = 80;
    public static final int EXTRA_EFFICIENCY = 0;
    public static final int EXTRA_PER_ITEM = 1;

    protected final MachineInventory input;
    protected final MachineTank output;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;

    protected ReactorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 2_000, 10);
        this.output = addTank("output", 8_000, DyeColor.PURPLE, 48, 25, variant -> variant.isOf(fluid()), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 70, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 70, 61, 1, stack -> false, true);
        this.input = addInventory("input", 9, DyeColor.BLUE, 90, 25, 3, this::canAccept, false).setSlotLimit(16);
    }

    protected abstract TagKey<Item> inputs();

    protected abstract Fluid fluid();

    /** Cada tipo de item só pode ocupar um slot. */
    private boolean canAccept(int slot, ItemStack stack) {
        if (!stack.is(inputs())) return false;
        if (slot < 0) return true;
        for (int i = 0; i < this.input.size(); i++) {
            ItemStack other = this.input.getItem(i);
            if (!other.isEmpty() && ItemStack.isSameItem(other, stack)) return i == slot;
        }
        return true;
    }

    /** Quantos tipos diferentes de item estão na entrada. */
    public int distinctTypes() {
        List<Item> seen = new ArrayList<>();
        for (int i = 0; i < this.input.size(); i++) {
            ItemStack stack = this.input.getItem(i);
            if (!stack.isEmpty() && !seen.contains(stack.getItem())) seen.add(stack.getItem());
        }
        return seen.size();
    }

    /** CL produzidos por item consumido. */
    public int amountPerItem() {
        int types = distinctTypes();
        return types <= 0 ? 0 : (int) ((types - 1) / 8.0F * BASE_AMOUNT + BASE_AMOUNT);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.output);
    }

    @Override
    protected float work() {
        int types = distinctTypes();
        if (types <= 0) return 0;
        long amount = (long) amountPerItem() * types * MachineTank.MB;
        if (this.output.room() < amount || (!this.output.isResourceBlank() && !this.output.variant.isOf(fluid()))) return 0;
        this.output.fill(fluid(), amount);
        List<Item> consumed = new ArrayList<>();
        for (int i = 0; i < this.input.size(); i++) {
            ItemStack stack = this.input.getItem(i);
            if (stack.isEmpty() || consumed.contains(stack.getItem())) continue;
            consumed.add(stack.getItem());
            stack.shrink(1);
        }
        this.input.container().setChanged();
        return 1;
    }

    @Override
    protected int extraData(int index) {
        int types = distinctTypes();
        return switch (index) {
            case EXTRA_EFFICIENCY -> types <= 0 ? 0 : (types - 1) * 1_000 / 8;
            case EXTRA_PER_ITEM -> amountPerItem();
            default -> 0;
        };
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(8, 84, menu -> Component.translatable("gui.industrialnexus.efficiency",
                menu.extra(EXTRA_EFFICIENCY) / 10, menu.extra(EXTRA_PER_ITEM)));
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineTank output() {
        return this.output;
    }
}
