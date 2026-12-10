package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.RefineryBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Items;

/** Tela da refinaria ({@code RefineryMenu}): o catalisador, o balde vazio e o cheio, e os dados dos três tanques. */
public class RefineryMenu extends SWMenu {
    private final ContainerData data;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public RefineryMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(RefineryBlockEntity.SLOTS), new SimpleContainerData(RefineryBlockEntity.DATA_COUNT), pos);
    }

    public RefineryMenu(int containerId, Inventory inventory, RefineryBlockEntity refinery) {
        this(containerId, inventory, refinery.inventory(), refinery.data(), refinery.getBlockPos());
    }

    private RefineryMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos) {
        super(SWMenus.REFINERY.get(), containerId, pos);
        this.data = data;
        addMachineSlot(machine, RefineryBlockEntity.CATALYST, 73, 26, stack -> true);
        addMachineSlot(machine, RefineryBlockEntity.CONTAINER_IN, 133, 15, stack -> stack.is(Items.BUCKET));
        addMachineSlot(machine, RefineryBlockEntity.CONTAINER_OUT, 133, 54, stack -> false);
        addPlayerInventory(inventory, 8, 85);
        addDataSlots(data);
    }

    public int energy() {
        return this.data.get(RefineryBlockEntity.DATA_ENERGY);
    }

    /** Id do fluido do tanque (0 esquerda, 1 direita, 2 saída), ou -1 vazio. */
    public int fluid(int tank) {
        return this.data.get(RefineryBlockEntity.DATA_TANKS + tank * 2);
    }

    /** mB no tanque. */
    public int amount(int tank) {
        return this.data.get(RefineryBlockEntity.DATA_TANKS + tank * 2 + 1);
    }
}
