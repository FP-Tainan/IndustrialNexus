package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Items;

/**
 * Tela da espremedora e do fermentador ({@code SqueezerMenu}/{@code FermenterMenu}): as oito entradas em quatro por dois,
 * a saída, o balde vazio e o cheio ao lado do tanque, e os dados de energia e fluido.
 */
public abstract class FluidProcessMenu extends SWMenu {
    private final ContainerData data;

    protected FluidProcessMenu(MenuType<?> type, int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos, int inputY) {
        super(type, containerId, pos);
        this.data = data;
        for (int i = 0; i < FluidProcessBlockEntity.INPUTS; i++) addMachineSlot(machine, i, 8 + i % 4 * 18, inputY + i / 4 * 18, stack -> true);
        addMachineSlot(machine, FluidProcessBlockEntity.OUTPUT_SLOT, 91, 53, stack -> false);
        addMachineSlot(machine, FluidProcessBlockEntity.CONTAINER_IN, 134, 17, stack -> stack.is(Items.BUCKET));
        addMachineSlot(machine, FluidProcessBlockEntity.CONTAINER_OUT, 134, 53, stack -> false);
        addPlayerInventory(inventory, 8, 85);
        addDataSlots(data);
    }

    /** Flux guardados. */
    public int energy() {
        return this.data.get(FluidProcessBlockEntity.DATA_ENERGY);
    }

    /** Id do fluido no registro, ou -1 com o tanque vazio. */
    public int fluid() {
        return this.data.get(FluidProcessBlockEntity.DATA_FLUID);
    }

    /** mB no tanque. */
    public int amount() {
        return this.data.get(FluidProcessBlockEntity.DATA_AMOUNT);
    }
}
