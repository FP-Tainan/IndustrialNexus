package net.industrialnexus.steelworks.item.tool;

import java.util.function.Supplier;

import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * O que uma ferramenta guarda dentro ({@code GENERIC_ITEMS} e {@code InternalStorageItem} do IE): a ponta e as
 * melhorias da furadeira, por exemplo. Num componente próprio, para o jogo não pôr a lista na dica do item.
 */
public final class ToolContents {
    private ToolContents() {}

    public static int size(ItemStack tool) {
        if (tool.getItem() instanceof UpgradeableTool upgradeable) return upgradeable.toolSlots();
        // a caixa de ferramentas: as 23 casas
        if (tool.getItem() instanceof net.industrialnexus.steelworks.item.ToolboxItem) return net.industrialnexus.steelworks.item.ToolboxItem.SLOT_COUNT;
        // o carregador rápido: só as câmaras
        if (tool.getItem() instanceof net.industrialnexus.steelworks.item.BulletContainer container) {
            return container.firstBulletSlot() + container.bulletSlots(tool);
        }
        return 0;
    }

    /** Cópias do que o item guarda, uma por casa. */
    public static NonNullList<ItemStack> items(ItemStack tool) {
        NonNullList<ItemStack> items = NonNullList.withSize(size(tool), ItemStack.EMPTY);
        tool.getOrDefault(SWComponents.TOOL_CONTENTS.get(), ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    /** Cópia do que está na casa {@code slot}. */
    public static ItemStack get(ItemStack tool, int slot) {
        NonNullList<ItemStack> items = items(tool);
        return slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    public static void set(ItemStack tool, int slot, ItemStack stack) {
        NonNullList<ItemStack> items = items(tool);
        if (slot >= items.size()) return;
        items.set(slot, stack.copy());
        write(tool, items);
    }

    /** Tudo de uma vez, uma pilha por casa. */
    public static void setAll(ItemStack tool, NonNullList<ItemStack> items) {
        write(tool, items);
    }

    static void write(ItemStack tool, NonNullList<ItemStack> items) {
        if (items.stream().allMatch(ItemStack::isEmpty)) tool.remove(SWComponents.TOOL_CONTENTS.get());
        else tool.set(SWComponents.TOOL_CONTENTS.get(), ItemContainerContents.fromItems(items));
    }

    /**
     * As casas da ferramenta na tela da prancheta, do lado do servidor ({@code ComponentItemHandler}): guardam as pilhas
     * vivas, como qualquer inventário, e a cada mudança escrevem tudo de volta no item que está na mesa.
     */
    public static final class Backed implements Container {
        private final Supplier<ItemStack> tool;
        private final Runnable onChange;
        private final NonNullList<ItemStack> items;

        public Backed(Supplier<ItemStack> tool, Runnable onChange) {
            this.tool = tool;
            this.onChange = onChange;
            this.items = items(tool.get());
        }

        @Override
        public int getContainerSize() {
            return this.items.size();
        }

        @Override
        public boolean isEmpty() {
            return this.items.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int slot) {
            return this.items.get(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            ItemStack taken = this.items.get(slot).split(count);
            if (!taken.isEmpty()) setChanged();
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack taken = this.items.get(slot);
            this.items.set(slot, ItemStack.EMPTY);
            setChanged();
            return taken;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            this.items.set(slot, stack);
            setChanged();
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void setChanged() {
            ItemStack tool = this.tool.get();
            if (size(tool) != this.items.size()) return;
            write(tool, this.items);
            this.onChange.run();
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < this.items.size(); i++) this.items.set(i, ItemStack.EMPTY);
            setChanged();
        }
    }
}
