package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Items;

/**
 * Tela da espremedora ({@code SqueezerMenu}): as oito entradas em quatro por dois, a saída, o balde vazio e o cheio ao
 * lado do tanque, e os dados de energia e fluido.
 */
public class SqueezerMenu extends SWMenu {
    private final ContainerData data;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public SqueezerMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(SqueezerBlockEntity.SLOTS), new SimpleContainerData(SqueezerBlockEntity.DATA_COUNT), pos);
    }

    public SqueezerMenu(int containerId, Inventory inventory, SqueezerBlockEntity squeezer) {
        this(containerId, inventory, squeezer.inventory(), squeezer.data(), squeezer.getBlockPos());
    }

    private SqueezerMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos) {
        super(SWMenus.SQUEEZER.get(), containerId, pos);
        this.data = data;
        for (int i = 0; i < SqueezerBlockEntity.INPUTS; i++) addMachineSlot(machine, i, 8 + i % 4 * 18, 35 + i / 4 * 18, stack -> true);
        addMachineSlot(machine, SqueezerBlockEntity.OUTPUT_SLOT, 91, 53, stack -> false);
        addMachineSlot(machine, SqueezerBlockEntity.CONTAINER_IN, 134, 17, stack -> stack.is(Items.BUCKET));
        addMachineSlot(machine, SqueezerBlockEntity.CONTAINER_OUT, 134, 53, stack -> false);
        addPlayerInventory(inventory, 8, 85);
        addDataSlots(data);
    }

    /** Flux guardados. */
    public int energy() {
        return this.data.get(SqueezerBlockEntity.DATA_ENERGY);
    }

    /** Id do fluido no registro, ou -1 com o tanque vazio. */
    public int fluid() {
        return this.data.get(SqueezerBlockEntity.DATA_FLUID);
    }

    /** mB no tanque. */
    public int amount() {
        return this.data.get(SqueezerBlockEntity.DATA_AMOUNT);
    }
}
