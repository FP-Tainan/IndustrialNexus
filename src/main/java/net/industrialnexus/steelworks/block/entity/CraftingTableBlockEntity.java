package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.steelworks.menu.CraftingTableMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Bancada de trabalho do engenheiro ({@code CraftingTableBlockEntity}): a grade 3×3 fica na bancada ao fechar a tela,
 * e há 18 espaços de guardar, abertos aos canos.
 */
public class CraftingTableBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    public static final int GRID_SIZE = 3;
    public static final int STORAGE_SIZE = 18;

    private final SimpleContainer storage = new SimpleContainer(STORAGE_SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            CraftingTableBlockEntity.this.setChanged();
        }
    };
    private final NonNullList<ItemStack> grid = NonNullList.withSize(GRID_SIZE * GRID_SIZE, ItemStack.EMPTY);

    public CraftingTableBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.ENGINEERS_CRAFTING_TABLE.get(), pos, state);
    }

    public SimpleContainer storage() {
        return this.storage;
    }

    /** A grade, a mesma lista para todas as telas abertas. */
    public NonNullList<ItemStack> grid() {
        return this.grid;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) return;
        // IDropInventory: a grade e depois o que estava guardado
        Containers.dropContents(this.level, pos, this.grid);
        Containers.dropContents(this.level, pos, this.storage);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < STORAGE_SIZE; slot++) output.store("Slot" + slot, ItemStack.OPTIONAL_CODEC, this.storage.getItem(slot));
        for (int slot = 0; slot < this.grid.size(); slot++) output.store("Grid" + slot, ItemStack.OPTIONAL_CODEC, this.grid.get(slot));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < STORAGE_SIZE; slot++) {
            this.storage.getItems().set(slot, input.read("Slot" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        for (int slot = 0; slot < this.grid.size(); slot++) {
            this.grid.set(slot, input.read("Grid" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new CraftingTableMenu(containerId, inventory, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }
}
