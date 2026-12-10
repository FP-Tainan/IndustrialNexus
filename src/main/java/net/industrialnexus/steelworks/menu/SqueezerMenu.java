package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity;
import net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SimpleContainerData;

/** Tela da espremedora: as entradas no barril desenhado, a 35 do topo. */
public class SqueezerMenu extends FluidProcessMenu {
    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public SqueezerMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(SWMenus.SQUEEZER.get(), containerId, inventory, new SimpleContainer(FluidProcessBlockEntity.SLOTS),
                new SimpleContainerData(FluidProcessBlockEntity.DATA_COUNT), pos, 35);
    }

    public SqueezerMenu(int containerId, Inventory inventory, SqueezerBlockEntity machine) {
        super(SWMenus.SQUEEZER.get(), containerId, inventory, machine.inventory(), machine.data(), machine.getBlockPos(), 35);
    }
}
