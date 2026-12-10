package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.StoneMultiblockBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** Base das telas do Steelworks: slots da máquina primeiro, depois o inventário do jogador. */
public abstract class SWMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private int machineSlots = -1;

    protected SWMenu(MenuType<?> type, int containerId, BlockPos pos) {
        super(type, containerId);
        this.pos = pos;
    }

    public BlockPos pos() {
        return this.pos;
    }

    /** Slot da máquina que só aceita o que {@code filter} deixa (saídas: nada). */
    protected void addMachineSlot(Container container, int slot, int x, int y, Predicate<ItemStack> filter) {
        addSlot(new Slot(container, slot, x, y, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return filter.test(stack);
            }
        });
    }

    /** Inventário (3 linhas) com o canto em {@code x, y} e a barra de atalhos 58 pixels abaixo. */
    protected void addPlayerInventory(Inventory inventory, int x, int y) {
        this.machineSlots = this.slots.size();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, x + col * 18, y + 58, Slot.Section.HOTBAR));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (this.machineSlots < 0 || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < this.machineSlots) {
            if (!moveItemStackTo(stack, this.machineSlots, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, this.machineSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(this.pos) instanceof StoneMultiblockBlockEntity
                && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
