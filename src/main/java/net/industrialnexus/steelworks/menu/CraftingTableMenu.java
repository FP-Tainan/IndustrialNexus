package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.CraftingTableBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;
import java.util.Optional;

/**
 * Tela da bancada de trabalho do engenheiro ({@code CraftingTableMenu}): a grade de sempre, mas guardada na bancada,
 * e duas linhas de espaços de guardar entre ela e o inventário.
 */
public class CraftingTableMenu extends AbstractContainerMenu {
    public static final int RESULT = 0;
    public static final int FIRST_GRID = 1;
    public static final int FIRST_STORAGE = FIRST_GRID + 9;
    public static final int OWN_SLOTS = FIRST_STORAGE + CraftingTableBlockEntity.STORAGE_SIZE;

    private final Grid grid;
    private final ResultContainer result = new ResultContainer();
    private final Player player;
    private final BlockPos pos;
    private final boolean client;

    /** Cliente: grade e espaços vazios, preenchidos pela sincronização. */
    public CraftingTableMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, NonNullList.withSize(9, ItemStack.EMPTY), new SimpleContainer(CraftingTableBlockEntity.STORAGE_SIZE), pos, true,
                () -> {});
    }

    public CraftingTableMenu(int containerId, Inventory inventory, CraftingTableBlockEntity table) {
        this(containerId, inventory, table.grid(), table.storage(), table.getBlockPos(), false, table::setChanged);
    }

    private CraftingTableMenu(int containerId, Inventory inventory, NonNullList<ItemStack> gridItems, Container storage, BlockPos pos,
                              boolean client, Runnable changed) {
        super(SWMenus.ENGINEERS_CRAFTING_TABLE.get(), containerId);
        this.player = inventory.player;
        this.pos = pos;
        this.client = client;
        this.grid = new Grid(gridItems, changed);
        addSlot(new ResultSlot(this.player, this.grid, this.result, 0, 124, 35));
        for (int i = 0; i < 9; i++) addSlot(new Slot(this.grid, i, 30 + i % 3 * 18, 17 + i / 3 * 18, Slot.Section.CONTAINER));
        for (int i = 0; i < CraftingTableBlockEntity.STORAGE_SIZE; i++) {
            addSlot(new Slot(storage, i, 8 + i % 9 * 18, 79 + i / 9 * 18, Slot.Section.CONTAINER));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 129 + row * 18, Slot.Section.INVENTORY));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 187, Slot.Section.HOTBAR));
        slotsChanged(this.grid);
    }

    /** O resultado da grade, como na bancada vanilla ({@code CraftingMenu.slotChangedCraftingGrid}). */
    @Override
    public void slotsChanged(Container container) {
        if (container != this.grid || this.client || !(this.player instanceof ServerPlayer serverPlayer)) return;
        ServerLevel level = serverPlayer.level();
        CraftingInput input = this.grid.asCraftInput();
        ItemStack stack = ItemStack.EMPTY;
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (recipe.isPresent() && this.result.setRecipeUsed(serverPlayer, recipe.get())) {
            ItemStack crafted = recipe.get().value().assemble(input);
            if (crafted.isItemEnabled(level.enabledFeatures())) stack = crafted;
        }
        this.result.setItem(0, stack);
        setRemoteSlot(RESULT, stack);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(this.containerId, incrementStateId(), RESULT, stack));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == RESULT) {
            // o resultado vai para o inventário do jogador (o IE manda também para a bancada, por um índice herdado)
            stack.getItem().onCraftedBy(stack, player);
            if (!moveItemStackTo(stack, OWN_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (index < OWN_SLOTS) {
            if (!moveItemStackTo(stack, OWN_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, FIRST_GRID, OWN_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(this.pos) instanceof CraftingTableBlockEntity
                && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }

    /** A grade guardada na bancada: muda a lista da bancada e avisa a tela. */
    private final class Grid implements CraftingContainer {
        private final NonNullList<ItemStack> items;
        private final Runnable changed;

        Grid(NonNullList<ItemStack> items, Runnable changed) {
            this.items = items;
            this.changed = changed;
        }

        @Override
        public int getWidth() {
            return CraftingTableBlockEntity.GRID_SIZE;
        }

        @Override
        public int getHeight() {
            return CraftingTableBlockEntity.GRID_SIZE;
        }

        @Override
        public List<ItemStack> getItems() {
            return List.copyOf(this.items);
        }

        @Override
        public int getContainerSize() {
            return this.items.size();
        }

        @Override
        public boolean isEmpty() {
            for (ItemStack stack : this.items) if (!stack.isEmpty()) return false;
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return this.items.get(slot);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ContainerHelper.takeItem(this.items, slot);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            ItemStack taken = ContainerHelper.removeItem(this.items, slot, count);
            if (!taken.isEmpty()) slotsChanged(this);
            return taken;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            this.items.set(slot, stack);
            slotsChanged(this);
        }

        @Override
        public void setChanged() {
            this.changed.run();
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            this.items.clear();
        }

        @Override
        public void fillStackedContents(StackedItemContents contents) {
            for (ItemStack stack : this.items) contents.accountSimpleStack(stack);
        }
    }
}
