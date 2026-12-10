package net.industrialnexus.machines.menu;

import net.industrialnexus.machines.conveyor.ConveyorBlockEntity;
import net.industrialnexus.machines.conveyor.ConveyorUpgrade;
import net.industrialnexus.machines.conveyor.ConveyorUpgradeType;
import net.industrialnexus.machines.registry.IMMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * GUI de um upgrade de esteira ({@code ContainerConveyor}): slots fantasmas do filtro (clique com um item copia o item,
 * clique vazio limpa), botões que mandam o id para o upgrade e os valores sincronizados.
 */
public class ConveyorUpgradeMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 176;
    public static final int FILTER_X = 20;
    public static final int FILTER_Y = 20;
    public static final int INVENTORY_Y = 94;

    private final @Nullable ConveyorBlockEntity conveyor;
    private final Direction side;
    private final ConveyorUpgradeType type;
    private final Container filter;
    private final ContainerData data;
    private final int filterSlots;

    /** Cliente: o tipo vem do block entity sincronizado. */
    public ConveyorUpgradeMenu(int containerId, Inventory inventory, ConveyorMenuData menuData) {
        this(containerId, inventory, inventory.player.level().getBlockEntity(menuData.pos()) instanceof ConveyorBlockEntity conveyor ? conveyor : null,
                menuData.side(), true);
    }

    public ConveyorUpgradeMenu(int containerId, Inventory inventory, ConveyorBlockEntity conveyor, Direction side) {
        this(containerId, inventory, conveyor, side, false);
    }

    private ConveyorUpgradeMenu(int containerId, Inventory inventory, @Nullable ConveyorBlockEntity conveyor, Direction side, boolean client) {
        super(IMMenus.CONVEYOR_UPGRADE.get(), containerId);
        this.conveyor = conveyor;
        this.side = side;
        ConveyorUpgrade upgrade = conveyor == null ? null : conveyor.upgrade(side);
        this.type = upgrade == null ? ConveyorUpgradeType.SPLITTING : upgrade.type();
        this.filterSlots = this.type.filterSize;
        if (client || upgrade == null) {
            this.filter = new SimpleContainer(Math.max(1, this.filterSlots));
            this.data = new SimpleContainerData(ConveyorUpgrade.DATA_COUNT);
        } else {
            this.filter = upgrade.filter();
            this.data = new ContainerData() {
                @Override
                public int get(int index) {
                    return upgrade.data(index);
                }

                @Override
                public void set(int index, int value) {
                }

                @Override
                public int getCount() {
                    return ConveyorUpgrade.DATA_COUNT;
                }
            };
        }
        int columns = this.filterSlots > 9 ? 5 : 3;
        for (int slot = 0; slot < this.filterSlots; slot++) {
            addSlot(new Slot(this.filter, slot, FILTER_X + slot % columns * 18, FILTER_Y + slot / columns * 18, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18, Slot.Section.INVENTORY));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58, Slot.Section.HOTBAR));
        addDataSlots(this.data);
    }

    public ConveyorUpgradeType type() {
        return this.type;
    }

    public int filterSlots() {
        return this.filterSlots;
    }

    public int value(int index) {
        return this.data.get(index);
    }

    /** Clique num slot do filtro copia o item do cursor (ou limpa). */
    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (slotId >= 0 && slotId < this.filterSlots) {
            ItemStack carried = getCarried();
            this.filter.setItem(slotId, carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
            return;
        }
        super.clicked(slotId, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ConveyorUpgrade upgrade = this.conveyor == null ? null : this.conveyor.upgrade(this.side);
        if (upgrade == null) return false;
        upgrade.handleButton(id);
        this.conveyor.syncUpgrades();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.conveyor == null || this.conveyor.isRemoved() || !this.conveyor.hasUpgrade(this.side)) return false;
        BlockPos pos = this.conveyor.getBlockPos();
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
