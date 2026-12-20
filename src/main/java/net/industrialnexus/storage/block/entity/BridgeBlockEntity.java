package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.item.LinkedCrystalItem;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Ponte de Longa Distância: com um cristal vinculado dentro, liga-se à outra ponte que guarda o cristal do mesmo par,
 * como se um cabo fosse de uma à outra. Vale dentro da mesma dimensão, e só enquanto as duas estão carregadas.
 */
public class BridgeBlockEntity extends MachineBlockEntity {
    private final MachineInventory crystal;
    /** A frequência com que esta ponte está anotada na lista do mundo (0: não está). */
    private long registered;

    public BridgeBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.LONG_RANGE_BRIDGE.get(), pos, state, 0);
        // só o jogador põe e tira o cristal (espaço -1 é cano)
        this.crystal = addInventory("crystal", 1, DyeColor.PURPLE, 79, 44, 1,
                (MachineInventory.SlotFilter) (slot, stack) -> slot >= 0 && LinkedCrystalItem.frequency(stack) != 0, false).setSlotLimit(1);
    }

    public MachineInventory crystalSlot() {
        return this.crystal;
    }

    /** A frequência do cristal guardado, ou 0 sem cristal. */
    public long frequency() {
        return LinkedCrystalItem.frequency(this.crystal.getItem(0));
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(8, 28, menu -> Component.translatable(switch (menu.extra(0)) {
            case 2 -> "gui.industrialnexus.long_range_bridge.linked";
            case 1 -> "gui.industrialnexus.long_range_bridge.alone";
            default -> "gui.industrialnexus.long_range_bridge.empty";
        }));
    }

    @Override
    protected int extraData(int index) {
        if (index != 0 || !(this.level instanceof ServerLevel serverLevel)) return 0;
        long frequency = frequency();
        if (frequency == 0) return 0;
        return StorageNetworks.of(serverLevel).bridgeCount(frequency) > 1 ? 2 : 1;
    }

    @Override
    public void serverTick() {
        long frequency = frequency();
        if (frequency == this.registered || this.level == null) return;
        StorageNetworks.bridgeMoved(this.level, this.worldPosition, this.registered, frequency);
        this.registered = frequency;
    }

    @Override
    public void setRemoved() {
        if (this.level != null && this.registered != 0) {
            StorageNetworks.bridgeMoved(this.level, this.worldPosition, this.registered, 0);
            this.registered = 0;
        }
        super.setRemoved();
    }

    /** O cristal não é estoque: canos não enxergam nada aqui. */
    @Override
    public @Nullable Storage<ItemVariant> itemStorage(@Nullable Direction side) {
        return null;
    }
}
