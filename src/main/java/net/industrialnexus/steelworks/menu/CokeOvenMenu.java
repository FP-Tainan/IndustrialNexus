package net.industrialnexus.steelworks.menu;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

/** Tela da coqueria ({@code CokeOvenMenu}): entrada, saída, tanque de creosoto e o par de slots do balde. */
public class CokeOvenMenu extends SWMenu {
    private final ContainerData data;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public CokeOvenMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(4), new SimpleContainerData(CokeOvenBlockEntity.DATA_COUNT), pos);
    }

    public CokeOvenMenu(int containerId, Inventory inventory, CokeOvenBlockEntity oven) {
        this(containerId, inventory, oven.inventory(), oven.data(), oven.getBlockPos());
    }

    private CokeOvenMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos) {
        super(SWMenus.COKE_OVEN.get(), containerId, pos);
        this.data = data;
        // o cliente de um servidor de fora não tem as receitas: deixa e o servidor decide
        addMachineSlot(machine, CokeOvenBlockEntity.INPUT_SLOT, 30, 35,
                stack -> SWRecipes.COKE_OVEN.isEmpty() || SWRecipes.cokeOven(stack) != null);
        addMachineSlot(machine, CokeOvenBlockEntity.OUTPUT_SLOT, 85, 35, stack -> false);
        addMachineSlot(machine, CokeOvenBlockEntity.EMPTY_CONTAINER_SLOT, 152, 17,
                stack -> FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack)) != null);
        addMachineSlot(machine, CokeOvenBlockEntity.FULL_CONTAINER_SLOT, 152, 53, stack -> false);
        addPlayerInventory(inventory, 8, 84);
        addDataSlots(data);
    }

    public int process() {
        return this.data.get(CokeOvenBlockEntity.DATA_PROCESS);
    }

    public int processMax() {
        return this.data.get(CokeOvenBlockEntity.DATA_PROCESS_MAX);
    }

    public int creosote() {
        return this.data.get(CokeOvenBlockEntity.DATA_CREOSOTE);
    }
}
