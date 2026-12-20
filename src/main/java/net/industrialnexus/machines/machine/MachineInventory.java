package net.industrialnexus.machines.machine;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

/**
 * Inventário colorido de uma máquina ({@code CustomColoredItemHandler}): uma grade de slots numa posição da GUI,
 * com filtro de entrada e se canos podem tirar itens. A cor tinge o fundo dos slots.
 */
public final class MachineInventory {
    /** Filtro de entrada por slot; slot -1 = "cabe em algum slot" (canos). */
    @FunctionalInterface
    public interface SlotFilter {
        boolean test(int slot, ItemStack stack);
    }

    private final String name;
    private final DyeColor color;
    private final int x;
    private final int y;
    private final int columns;
    private final SlotFilter insertFilter;
    private int slotLimit = 99;
    private boolean lockable;
    private boolean locked;
    private final ItemStack[] ghosts;
    private final boolean extractable;
    private final SimpleContainer container;
    /** Posições soltas das casas (canto da moldura), para telas que não são uma grade; nulo: grade. */
    private int[][] positions;

    MachineInventory(String name, int size, DyeColor color, int x, int y, int columns, SlotFilter insertFilter,
                     boolean extractable, Runnable onChanged) {
        this.name = name;
        this.color = color;
        this.x = x;
        this.y = y;
        this.columns = Math.max(1, columns);
        this.insertFilter = insertFilter;
        this.extractable = extractable;
        this.ghosts = new ItemStack[size];
        Arrays.fill(this.ghosts, ItemStack.EMPTY);
        this.container = new SimpleContainer(size) {
            @Override
            public void setChanged() {
                super.setChanged();
                onChanged.run();
            }

            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return MachineInventory.this.allowedByLock(slot, stack) && insertFilter.test(slot, stack);
            }

            @Override
            public int getMaxStackSize() {
                return MachineInventory.this.slotLimit;
            }
        };
    }

    public String name() {
        return this.name;
    }

    public DyeColor color() {
        return this.color;
    }

    public SimpleContainer container() {
        return this.container;
    }

    public int size() {
        return this.container.getContainerSize();
    }

    /** Posição do item (não da moldura) do slot {@code index} na GUI. */
    /** Põe cada casa num lugar próprio: {@code {x, y}} do canto da moldura, uma por casa. */
    public MachineInventory setPositions(int[][] positions) {
        this.positions = positions;
        return this;
    }

    public int slotX(int index) {
        if (this.positions != null && index < this.positions.length) return this.positions[index][0] + 1;
        return this.x + 1 + (index % this.columns) * 18;
    }

    public int slotY(int index) {
        if (this.positions != null && index < this.positions.length) return this.positions[index][1] + 1;
        return this.y + 1 + (index / this.columns) * 18;
    }

    public boolean canInsert(ItemStack stack) {
        return allowedByLock(-1, stack) && this.insertFilter.test(-1, stack);
    }

    public boolean canInsert(int slot, ItemStack stack) {
        return allowedByLock(slot, stack) && this.insertFilter.test(slot, stack);
    }

    /** Máximo de itens por slot (reatores: 16). */
    /** Marca o inventário como travável: a GUI ganha o botão de trava. */
    public MachineInventory setLockable() {
        this.lockable = true;
        return this;
    }

    public boolean lockable() {
        return this.lockable;
    }

    public boolean locked() {
        return this.locked;
    }

    /** Ao travar, guarda o que está em cada slot; slot vazio na hora de travar fica fechado. */
    public void setLocked(boolean locked) {
        if (!this.lockable) return;
        this.locked = locked;
        if (!locked) return;
        for (int slot = 0; slot < this.ghosts.length; slot++) {
            ItemStack stack = this.container.getItem(slot);
            this.ghosts[slot] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        }
    }

    /** Volta a travar com o filtro que veio do save, sem tirar foto do que está lá agora. */
    public void relock() {
        if (this.lockable) this.locked = true;
    }

    public ItemStack ghost(int slot) {
        return slot >= 0 && slot < this.ghosts.length ? this.ghosts[slot] : ItemStack.EMPTY;
    }

    public void setGhost(int slot, ItemStack stack) {
        if (slot >= 0 && slot < this.ghosts.length) this.ghosts[slot] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    /** Travado, cada slot só aceita o item que ficou guardado nele. */
    public boolean allowedByLock(int slot, ItemStack stack) {
        if (!this.locked) return true;
        if (slot < 0) {
            for (ItemStack ghost : this.ghosts) {
                if (!ghost.isEmpty() && ItemStack.isSameItem(ghost, stack)) return true;
            }
            return false;
        }
        return !ghost(slot).isEmpty() && ItemStack.isSameItem(ghost(slot), stack);
    }

    private boolean framed;

    /** Desenha a moldura das casas mesmo quando a tela tem um fundo de textura (que não as traz desenhadas). */
    public MachineInventory setFramed() {
        this.framed = true;
        return this;
    }

    public boolean framed() {
        return this.framed;
    }

    public MachineInventory setSlotLimit(int limit) {
        this.slotLimit = limit;
        return this;
    }

    public boolean canExtract() {
        return this.extractable;
    }

    public ItemStack getItem(int slot) {
        return this.container.getItem(slot);
    }

    public boolean isEmpty() {
        return this.container.isEmpty();
    }

    /** Coloca a pilha juntando com as iguais e depois nos slots vazios; devolve o que não coube. */
    public ItemStack insert(ItemStack stack, boolean simulate) {
        ItemStack rest = stack.copy();
        boolean changed = false;
        for (int i = 0; i < size() && !rest.isEmpty(); i++) {
            ItemStack slot = this.container.getItem(i);
            if (slot.isEmpty() || !ItemStack.isSameItemSameComponents(slot, rest)) continue;
            int move = Math.min(rest.getCount(), Math.min(slot.getMaxStackSize(), this.slotLimit) - slot.getCount());
            if (move <= 0) continue;
            if (!simulate) {
                slot.grow(move);
                changed = true;
            }
            rest.shrink(move);
        }
        for (int i = 0; i < size() && !rest.isEmpty(); i++) {
            if (!this.container.getItem(i).isEmpty()) continue;
            int move = Math.min(rest.getCount(), Math.min(rest.getMaxStackSize(), this.slotLimit));
            // setItem já avisa a máquina
            if (!simulate) this.container.setItem(i, rest.copyWithCount(move));
            rest.shrink(move);
        }
        if (changed) this.container.setChanged();
        return rest;
    }

    public boolean fits(ItemStack stack) {
        return insert(stack, true).isEmpty();
    }
}
