package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Tela do forno a arco ({@code ArcFurnaceMenu} do IE): as doze entradas em três colunas, os quatro aditivos, as seis
 * saídas, a escória, os três eletrodos em cima, o inventário do jogador embaixo, a energia e o andamento de cada casa.
 */
public class ArcFurnaceMenu extends SWMenu {
    private final ContainerData data;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public ArcFurnaceMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(ArcFurnaceBlockEntity.SLOTS), new SimpleContainerData(ArcFurnaceBlockEntity.DATA_COUNT), pos);
    }

    public ArcFurnaceMenu(int containerId, Inventory inventory, ArcFurnaceBlockEntity furnace) {
        this(containerId, inventory, furnace.inventory(), furnace.data(), furnace.getBlockPos());
    }

    private ArcFurnaceMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos) {
        super(SWMenus.ARC_FURNACE.get(), containerId, pos);
        this.data = data;
        for (int i = 0; i < ArcFurnaceBlockEntity.IN_SLOT_COUNT; i++) {
            addMachineSlot(machine, i, 10 + i % 3 * 21, 34 + i / 3 * 18, SWRecipes::arcFurnaceInput);
        }
        for (int i = 0; i < ArcFurnaceBlockEntity.ADDITIVE_SLOT_COUNT; i++) {
            addMachineSlot(machine, ArcFurnaceBlockEntity.FIRST_ADDITIVE_SLOT + i, 114 + i % 2 * 18, 34 + i / 2 * 18, SWRecipes::arcFurnaceAdditive);
        }
        for (int i = 0; i < ArcFurnaceBlockEntity.OUT_SLOT_COUNT; i++) {
            addMachineSlot(machine, ArcFurnaceBlockEntity.FIRST_OUT_SLOT + i, 78 + i % 3 * 18, 80 + i / 3 * 18, stack -> false);
        }
        addMachineSlot(machine, ArcFurnaceBlockEntity.SLAG_SLOT, 132, 98, stack -> false);
        for (int i = 0; i < ArcFurnaceBlockEntity.ELECTRODE_COUNT; i++) {
            addSlot(new Slot(machine, ArcFurnaceBlockEntity.FIRST_ELECTRODE_SLOT + i, 62 + i * 18, 10, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(SWItems.GRAPHITE_ELECTRODE.get());
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addPlayerInventory(inventory, 8, 126);
        addDataSlots(data);
    }

    /** Os dados da tela viajam em 16 bits com sinal: os 64.000 Flux só cabem lidos sem sinal. */
    public int energy() {
        return this.data.get(ArcFurnaceBlockEntity.DATA_ENERGY) & 0xFFFF;
    }

    /** O quanto o processo da casa de entrada andou, em milésimos, ou -1 sem processo. */
    public int progress(int slot) {
        return this.data.get(ArcFurnaceBlockEntity.DATA_PROGRESS + slot);
    }
}
