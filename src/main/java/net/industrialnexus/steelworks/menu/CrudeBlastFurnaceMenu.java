package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.CrudeBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.StoneFurnaceBlockEntity;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;

/** Tela do alto-forno bruto ({@code BlastFurnaceMenu}): entrada, combustível, aço e escória. */
public class CrudeBlastFurnaceMenu extends SWMenu {
    protected final ContainerData data;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public CrudeBlastFurnaceMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(4), new SimpleContainerData(StoneFurnaceBlockEntity.DATA_COUNT), pos);
    }

    public CrudeBlastFurnaceMenu(int containerId, Inventory inventory, CrudeBlastFurnaceBlockEntity furnace) {
        this(containerId, inventory, furnace.inventory(), furnace.data(), furnace.getBlockPos());
    }

    private CrudeBlastFurnaceMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos) {
        this(SWMenus.CRUDE_BLAST_FURNACE.get(), containerId, inventory, machine, data, pos);
    }

    protected CrudeBlastFurnaceMenu(MenuType<?> type, int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos) {
        super(type, containerId, pos);
        this.data = data;
        // o cliente de um servidor de fora não tem as receitas: deixa e o servidor decide
        addMachineSlot(machine, CrudeBlastFurnaceBlockEntity.INPUT_SLOT, 52, 17,
                stack -> SWRecipes.BLAST_FURNACE.isEmpty() || SWRecipes.isBlastFurnaceInput(stack));
        addMachineSlot(machine, CrudeBlastFurnaceBlockEntity.FUEL_SLOT, 52, 53,
                stack -> SWRecipes.BLAST_FUEL.isEmpty() || SWRecipes.blastFuelTime(stack) > 0);
        addMachineSlot(machine, CrudeBlastFurnaceBlockEntity.OUTPUT_SLOT, 112, 17, stack -> false);
        addMachineSlot(machine, CrudeBlastFurnaceBlockEntity.SLAG_SLOT, 112, 53, stack -> false);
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
