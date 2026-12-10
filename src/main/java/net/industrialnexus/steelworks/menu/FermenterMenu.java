package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity;
import net.industrialnexus.steelworks.block.entity.FermenterBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SimpleContainerData;

/** Tela do fermentador de etanol: as entradas no caldeirão desenhado, a 19 do topo. */
public class FermenterMenu extends FluidProcessMenu {
    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public FermenterMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(SWMenus.FERMENTER.get(), containerId, inventory, new SimpleContainer(FluidProcessBlockEntity.SLOTS),
                new SimpleContainerData(FluidProcessBlockEntity.DATA_COUNT), pos, 19);
    }

    public FermenterMenu(int containerId, Inventory inventory, FermenterBlockEntity machine) {
        super(SWMenus.FERMENTER.get(), containerId, inventory, machine.inventory(), machine.data(), machine.getBlockPos(), 19);
    }
}
