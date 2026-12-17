package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.disk.DiskInventory;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.disk.FluidDiskInventory;
import net.industrialnexus.storage.disk.FluidDiskItem;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Baia de discos: dez espaços para discos de armazenamento, de itens ou de fluidos. O que os discos guardam aparece na rede enquanto eles
 * estão aqui; tirar um disco leva embora o que está nele. Canos podem pôr discos, mas não tirar.
 */
public class DiskBayBlockEntity extends MachineBlockEntity {
    public static final int SLOTS = 10;

    private final MachineInventory disks;
    /** Um disco aberto por espaço; refeito quando o item do espaço troca. */
    private final DiskInventory[] open = new DiskInventory[SLOTS];
    private final FluidDiskInventory[] openFluid = new FluidDiskInventory[SLOTS];

    public DiskBayBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.DISK_BAY.get(), pos, state, 0);
        this.disks = addInventory("disks", SLOTS, DyeColor.CYAN, 70, 13, 2,
                stack -> stack.getItem() instanceof DiskItem || stack.getItem() instanceof FluidDiskItem, false).setSlotLimit(1);
    }

    @Override
    protected void buildGui(net.industrialnexus.machines.machine.MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/drive.png", 176, 201);
    }

    @Override
    public void serverTick() {
    }

    public MachineInventory diskSlots() {
        return this.disks;
    }

    /** Junta em {@code out} os discos de fluidos que estão na baia agora. */
    public void collectFluidDisks(List<FluidDiskInventory> out) {
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = this.disks.getItem(slot);
            if (!(stack.getItem() instanceof FluidDiskItem)) {
                this.openFluid[slot] = null;
                continue;
            }
            if (this.openFluid[slot] == null || this.openFluid[slot].stack() != stack) {
                this.openFluid[slot] = new FluidDiskInventory(stack, this::setChanged);
            }
            out.add(this.openFluid[slot]);
        }
    }

    /** Junta em {@code out} os discos que estão na baia agora. */
    public void collectDisks(List<DiskInventory> out) {
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = this.disks.getItem(slot);
            if (!(stack.getItem() instanceof DiskItem)) {
                this.open[slot] = null;
                continue;
            }
            if (this.open[slot] == null || this.open[slot].stack() != stack) this.open[slot] = new DiskInventory(stack, this::setChanged);
            out.add(this.open[slot]);
        }
    }
}
