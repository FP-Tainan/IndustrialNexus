package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

/** Os 36 espaços do Baú de Pedra Meteórica, com a tela do original. */
public class MeteoricChestBlockEntity extends MachineBlockEntity {
    public static final int SIZE = 36;
    private final MachineInventory items;

    public MeteoricChestBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.METEORIC_CHEST.get(), pos, state, 0);
        this.items = addInventory("items", SIZE, DyeColor.GRAY, 8, 18, 9, stack -> true, true);
    }

    public MachineInventory items() {
        return this.items;
    }

    @Override
    public void serverTick() {
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/meteoric_chest.png", 176, 187).noBars();
    }
}
