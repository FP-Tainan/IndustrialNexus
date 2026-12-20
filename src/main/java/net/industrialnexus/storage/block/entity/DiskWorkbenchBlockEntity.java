package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.item.ViewDiskItem;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Bancada de Discos: uma casa para o Disco de Visão e dezoito de amostra. O botão Gravar escreve as amostras no
 * disco (sem amostras, apaga o que ele tinha). As amostras ficam na bancada; são suas, não do disco.
 */
public class DiskWorkbenchBlockEntity extends MachineBlockEntity {
    public static final int SAMPLES = 18;

    private final MachineInventory disk;
    private final MachineInventory samples;

    public DiskWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.DISK_WORKBENCH.get(), pos, state, 0);
        this.disk = addInventory("disk", 1, DyeColor.CYAN, 151, 7, 1, stack -> stack.getItem() instanceof ViewDiskItem, true).setSlotLimit(1);
        this.samples = addInventory("samples", SAMPLES, DyeColor.LIGHT_BLUE, 7, 28, 9,
                (MachineInventory.SlotFilter) (slot, stack) -> slot >= 0, false).setSlotLimit(1).setFramed();
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/cellworkbench.png", 176, 253);
        gui.text(8, 17, menu -> Component.translatable("gui.industrialnexus.disk_workbench.samples"));
        gui.button(0, 8, 68, 50, 14, menu -> Component.translatable("gui.industrialnexus.disk_workbench.write"));
        gui.text(64, 71, menu -> Component.translatable(menu.extra(0) == 0 ? "gui.industrialnexus.disk_workbench.no_disk"
                : "gui.industrialnexus.disk_workbench.saved", menu.extra(0) - 1));
    }

    /** Zero sem disco; com disco, uma a mais que as amostras gravadas nele. */
    @Override
    protected int extraData(int index) {
        ItemStack stack = this.disk.getItem(0);
        return index == 0 && stack.getItem() instanceof ViewDiskItem ? ViewDiskItem.samples(stack).size() + 1 : 0;
    }

    @Override
    public boolean handleButton(int id, Player player) {
        return id == 0 && write();
    }

    /** Grava as amostras no disco que está na casa; falso se não há disco. */
    public boolean write() {
        ItemStack stack = this.disk.getItem(0);
        if (!(stack.getItem() instanceof ViewDiskItem)) return false;
        List<ItemVariant> list = new ArrayList<>();
        for (int slot = 0; slot < SAMPLES; slot++) {
            ItemStack sample = this.samples.getItem(slot);
            if (!sample.isEmpty() && !list.contains(ItemVariant.of(sample))) list.add(ItemVariant.of(sample));
        }
        ViewDiskItem.write(stack, list);
        setChanged();
        return true;
    }

    public MachineInventory diskSlot() {
        return this.disk;
    }

    public MachineInventory sampleSlots() {
        return this.samples;
    }

    @Override
    public void serverTick() {
    }

    /** Bancada de mão: canos não mexem nela. */
    @Override
    public @Nullable Storage<ItemVariant> itemStorage(@Nullable Direction side) {
        return null;
    }
}
