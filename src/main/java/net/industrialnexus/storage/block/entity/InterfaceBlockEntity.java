package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Interface de Rede: nove casas de estoque que canos, funis e máquinas enxergam, cada uma com uma casa de amostra em
 * cima. Com amostra, a casa é mantida cheia daquele item com o que a rede tiver; sem amostra (ou com outro item
 * dentro), o que estiver na casa vai para a rede. É a porta de entrada e de saída de uma máquina num bloco só.
 */
public class InterfaceBlockEntity extends MachineBlockEntity {
    public static final int SLOTS = 9;
    public static final int INTERVAL = 10;

    private final MachineInventory config;
    private final MachineInventory buffer;

    public InterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.NETWORK_INTERFACE.get(), pos, state, 0);
        // a amostra é só do jogador (espaço -1 é cano)
        this.config = addInventory("config", SLOTS, DyeColor.LIGHT_BLUE, 7, 52, SLOTS,
                (MachineInventory.SlotFilter) (slot, stack) -> slot >= 0, false).setSlotLimit(1);
        this.buffer = addInventory("buffer", SLOTS, DyeColor.ORANGE, 7, 70, SLOTS, stack -> true, true);
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/interface.png", 176, 207);
        gui.text(8, 24, menu -> Component.translatable("gui.industrialnexus.network_interface.config"));
        gui.text(8, 91, menu -> Component.translatable("gui.industrialnexus.network_interface.stored"));
    }

    @Override
    public void serverTick() {
        if (this.level == null || (this.level.getGameTime() + this.worldPosition.asLong()) % INTERVAL != 0) return;
        StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
        if (network == null || !network.online()) return;
        boolean changed = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack sample = this.config.getItem(slot);
            ItemStack held = this.buffer.getItem(slot);
            boolean wanted = !sample.isEmpty() && (held.isEmpty() || ItemStack.isSameItemSameComponents(sample, held));
            if (!held.isEmpty() && !wanted) {
                long stored = network.insert(ItemVariant.of(held), held.getCount(), false);
                if (stored > 0) {
                    held.shrink((int) stored);
                    changed = true;
                }
            } else if (wanted && held.getCount() < sample.getMaxStackSize()) {
                long got = network.extract(ItemVariant.of(sample), sample.getMaxStackSize() - held.getCount(), false);
                if (got > 0) {
                    if (held.isEmpty()) this.buffer.container().setItem(slot, sample.copyWithCount((int) got));
                    else held.grow((int) got);
                    changed = true;
                }
            }
        }
        if (changed) this.buffer.container().setChanged();
    }

    public MachineInventory configSlots() {
        return this.config;
    }

    public MachineInventory bufferSlots() {
        return this.buffer;
    }
}
