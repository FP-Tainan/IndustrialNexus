package net.industrialnexus.machines.menu;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Menu genérico das máquinas: slots dos inventários coloridos, slots de addon numa aba à direita, inventário do
 * jogador embaixo e os campos sincronizados (energia, trabalho, tanques e extras).
 */
public class MachineMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 186;
    public static final int INVENTORY_Y = 104;
    public static final int ADDON_X = 181;
    public static final int ADDON_Y = 8;

    private final MachineBlockEntity machine;
    private final ContainerData data;
    private final int machineSlots;

    /** Cliente: o block entity do mundo do cliente e dados vazios, preenchidos pela sincronização. */
    public MachineMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, net.industrialnexus.machines.machine.MachineHost.resolve(inventory.player.level().getBlockEntity(pos)),
                new SimpleContainerData(MachineBlockEntity.DATA_COUNT * 2));
    }

    public MachineMenu(int containerId, Inventory inventory, MachineBlockEntity machine) {
        this(containerId, inventory, machine, machine.data());
    }

    private MachineMenu(int containerId, Inventory inventory, MachineBlockEntity machine, ContainerData data) {
        super(IMMenus.MACHINE.get(), containerId);
        this.machine = machine;
        this.data = data;
        for (MachineInventory machineInventory : machine.inventories()) {
            for (int slot = 0; slot < machineInventory.size(); slot++) {
                int index = slot;
                addSlot(new Slot(machineInventory.container(), slot, machineInventory.slotX(slot), machineInventory.slotY(slot), Slot.Section.CONTAINER) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return machineInventory.canInsert(index, stack);
                    }
                });
            }
        }
        SimpleContainer addons = machine.addons();
        for (int slot = 0; slot < addons.getContainerSize(); slot++) {
            addSlot(new Slot(addons, slot, ADDON_X, ADDON_Y + slot * 18, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return machine.canInstallAddon(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        this.machineSlots = this.slots.size();
        int inventoryY = INVENTORY_Y + machine.gui().extraHeight();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, inventoryY + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, inventoryY + 58, Slot.Section.HOTBAR));
        }
        addDataSlots(data);
    }

    public MachineBlockEntity machine() {
        return this.machine;
    }

    /** Campo sincronizado (junta os dois pedaços de 16 bits). */
    public int value(int field) {
        return (this.data.get(field * 2) & 0xFFFF) | (this.data.get(field * 2 + 1) & 0xFFFF) << 16;
    }

    public int extra(int index) {
        return value(MachineBlockEntity.DATA_EXTRA + index);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < this.machineSlots) {
            if (!moveItemStackTo(stack, this.machineSlots, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, this.machineSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return this.machine.onButton(id, player);
    }

    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = this.machine.getBlockPos();
        return !this.machine.isRemoved() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
