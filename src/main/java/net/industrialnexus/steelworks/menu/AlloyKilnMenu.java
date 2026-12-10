package net.industrialnexus.steelworks.menu;

import net.industrialnexus.nexus.Fuel;
import net.industrialnexus.steelworks.block.entity.AlloyKilnBlockEntity;
import net.industrialnexus.steelworks.block.entity.StoneFurnaceBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

/** Tela do forno de liga ({@code AlloySmelterMenu}): duas entradas, combustível e a liga. */
public class AlloyKilnMenu extends SWMenu {
    private final ContainerData data;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public AlloyKilnMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(4), new SimpleContainerData(StoneFurnaceBlockEntity.DATA_COUNT), pos);
    }

    public AlloyKilnMenu(int containerId, Inventory inventory, AlloyKilnBlockEntity kiln) {
        this(containerId, inventory, kiln.inventory(), kiln.data(), kiln.getBlockPos());
    }

    private AlloyKilnMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos) {
        super(SWMenus.ALLOY_KILN.get(), containerId, pos);
        this.data = data;
        addMachineSlot(machine, AlloyKilnBlockEntity.INPUT_A, 38, 17, stack -> true);
        addMachineSlot(machine, AlloyKilnBlockEntity.INPUT_B, 66, 17, stack -> true);
        addMachineSlot(machine, AlloyKilnBlockEntity.FUEL_SLOT, 52, 53, Fuel::isFuel);
        addMachineSlot(machine, AlloyKilnBlockEntity.OUTPUT_SLOT, 120, 35, stack -> false);
        addPlayerInventory(inventory, 8, 84);
        addDataSlots(data);
    }

    public int lastBurnTime() {
        return this.data.get(StoneFurnaceBlockEntity.DATA_LAST_BURN);
    }

    public int burnTime() {
        return this.data.get(StoneFurnaceBlockEntity.DATA_BURN);
    }

    public int processMax() {
        return this.data.get(StoneFurnaceBlockEntity.DATA_PROCESS_MAX);
    }

    public int process() {
        return this.data.get(StoneFurnaceBlockEntity.DATA_PROCESS);
    }
}
