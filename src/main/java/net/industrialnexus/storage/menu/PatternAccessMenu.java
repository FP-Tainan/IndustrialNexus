package net.industrialnexus.storage.menu;

import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.block.entity.PatternAccessBlockEntity;
import net.industrialnexus.storage.block.entity.PatternProviderBlockEntity;
import net.industrialnexus.storage.registry.ASItems;
import net.industrialnexus.storage.registry.ASMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A grade do Terminal de Acesso a Padrões: {@link #ROWS} linhas de nove espaços, cada linha mostrando os padrões de
 * um provedor. Quem escolhe que provedor fica em cada linha é a tela (pela rolagem e pela busca), e avisa o servidor
 * com um botão por linha; os espaços então leem e escrevem direto no provedor escolhido.
 */
public class PatternAccessMenu extends AbstractContainerMenu {
    public static final int ROWS = 3, COLUMNS = PatternProviderBlockEntity.SLOTS, MAX_PROVIDERS = 64;
    public static final int WIDTH = 176, GRID_Y = 20, ROW_HEIGHT = 29, INVENTORY_Y = GRID_Y + ROWS * ROW_HEIGHT + 14;
    private static final int GRID_SLOTS = ROWS * COLUMNS;

    private final BlockPos pos;
    private final List<PatternProviderBlockEntity> providers = new ArrayList<>();
    private final int[] shown = {-1, -1, -1};
    private final Container window;
    private final ContainerData data;
    private final boolean server;

    /** No cliente: espaços soltos, preenchidos pelo que o servidor manda. */
    public PatternAccessMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, pos, null);
    }

    /** No servidor: os provedores que o terminal conhece agora. */
    public PatternAccessMenu(int containerId, Inventory inventory, PatternAccessBlockEntity terminal) {
        this(containerId, inventory, terminal.getBlockPos(), terminal);
    }

    private PatternAccessMenu(int containerId, Inventory inventory, BlockPos pos, @Nullable PatternAccessBlockEntity terminal) {
        super(ASMenus.PATTERN_ACCESS.get(), containerId);
        this.pos = pos;
        this.server = terminal != null;
        if (terminal != null && terminal.getLevel() != null) {
            terminal.refresh();
            for (BlockPos provider : terminal.providers()) {
                if (this.providers.size() < MAX_PROVIDERS && terminal.getLevel().getBlockEntity(provider) instanceof PatternProviderBlockEntity found) this.providers.add(found);
            }
        }
        this.window = this.server ? new Window() : new SimpleContainer(GRID_SLOTS);
        this.data = this.server ? new Served() : new SimpleContainerData(1 + MAX_PROVIDERS);
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                int line = row, cell = column;
                addSlot(new Slot(this.window, column + row * COLUMNS, 8 + column * 18, GRID_Y + 11 + row * ROW_HEIGHT, Slot.Section.CONTAINER) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        PatternProviderBlockEntity provider = provider(line);
                        if (PatternAccessMenu.this.server) return provider != null && provider.patternSlots().canInsert(cell, stack);
                        return PatternAccessMenu.this.shown[line] >= 0 && stack.is(ASItems.CRAFTING_PATTERN.get());
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }

                    @Override
                    public boolean isActive() {
                        return PatternAccessMenu.this.shown[line] >= 0;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, INVENTORY_Y + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, INVENTORY_Y + 58, Slot.Section.HOTBAR));
        addDataSlots(this.data);
    }

    /** Quantos provedores a rede tem (até {@link #MAX_PROVIDERS}). */
    public int count() {
        return Math.min(this.data.get(0), MAX_PROVIDERS);
    }

    /** O número de registro do bloco que o provedor {@code index} atende: é o nome que a tela mostra e busca. */
    public int served(int index) {
        return this.data.get(1 + index);
    }

    /** Que provedor está na linha, ou -1. */
    public int shown(int row) {
        return this.shown[row];
    }

    /** Põe o provedor {@code index} (ou -1) na linha. A tela chama aqui e manda o mesmo pelo botão. */
    public void assign(int row, int index) {
        if (row >= 0 && row < ROWS) this.shown[row] = index < 0 || index >= MAX_PROVIDERS ? -1 : index;
    }

    public static int button(int row, int index) {
        return row * 256 + index + 1;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        assign(id / 256, id % 256 - 1);
        return true;
    }

    private @Nullable PatternProviderBlockEntity provider(int row) {
        int index = this.shown[row];
        if (index < 0 || index >= this.providers.size()) return null;
        PatternProviderBlockEntity provider = this.providers.get(index);
        return provider.isRemoved() ? null : provider;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < GRID_SLOTS) {
            if (!moveItemStackTo(stack, GRID_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, GRID_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(this.pos) instanceof PatternAccessBlockEntity
                && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }

    /** No servidor, os números que a tela lê: quantos provedores e o bloco que cada um atende. */
    private final class Served implements ContainerData {
        @Override
        public int get(int index) {
            if (index == 0) return PatternAccessMenu.this.providers.size();
            if (index - 1 >= PatternAccessMenu.this.providers.size()) return 0;
            PatternProviderBlockEntity provider = PatternAccessMenu.this.providers.get(index - 1);
            if (provider.isRemoved() || provider.getLevel() == null) return 0;
            BlockPos front = provider.getBlockPos().relative(provider.getBlockState().getValue(BusBlock.FACING));
            return BuiltInRegistries.BLOCK.getId(provider.getLevel().getBlockState(front).getBlock());
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 1 + MAX_PROVIDERS;
        }
    }

    /** No servidor, os espaços da grade: cada linha é a fileira de padrões do provedor que está nela. */
    private final class Window implements Container {
        private @Nullable Container target(int slot) {
            PatternProviderBlockEntity provider = provider(slot / COLUMNS);
            return provider == null ? null : provider.patternSlots().container();
        }

        @Override
        public int getContainerSize() {
            return GRID_SLOTS;
        }

        @Override
        public boolean isEmpty() {
            for (int slot = 0; slot < GRID_SLOTS; slot++) if (!getItem(slot).isEmpty()) return false;
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            Container target = target(slot);
            return target == null ? ItemStack.EMPTY : target.getItem(slot % COLUMNS);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            Container target = target(slot);
            return target == null ? ItemStack.EMPTY : target.removeItem(slot % COLUMNS, amount);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            Container target = target(slot);
            return target == null ? ItemStack.EMPTY : target.removeItemNoUpdate(slot % COLUMNS);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            Container target = target(slot);
            if (target != null) target.setItem(slot % COLUMNS, stack);
        }

        @Override
        public void setChanged() {
            for (PatternProviderBlockEntity provider : PatternAccessMenu.this.providers) provider.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
        }
    }
}
