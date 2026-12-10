package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.ImprovedBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SimpleContainerData;

/** Tela do alto-forno aprimorado: a do bruto, mais as luzes dos dois pré-aquecedores. */
public class ImprovedBlastFurnaceMenu extends CrudeBlastFurnaceMenu {
    public ImprovedBlastFurnaceMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(SWMenus.IMPROVED_BLAST_FURNACE.get(), containerId, inventory, new SimpleContainer(4),
                new SimpleContainerData(ImprovedBlastFurnaceBlockEntity.DATA_COUNT), pos);
    }

    public ImprovedBlastFurnaceMenu(int containerId, Inventory inventory, ImprovedBlastFurnaceBlockEntity furnace) {
        super(SWMenus.IMPROVED_BLAST_FURNACE.get(), containerId, inventory, furnace.inventory(), furnace.data(), furnace.getBlockPos());
    }

    public boolean leftHeater() {
        return this.data.get(ImprovedBlastFurnaceBlockEntity.DATA_LEFT_HEATER) != 0;
    }

    public boolean rightHeater() {
        return this.data.get(ImprovedBlastFurnaceBlockEntity.DATA_RIGHT_HEATER) != 0;
    }
}
