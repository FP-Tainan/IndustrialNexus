package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.CrateBlockEntity;
import net.industrialnexus.steelworks.block.entity.ShelfBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Tela de um andar da estante ({@code ShelfMenu} do IE): os quatro caixotes da fileira clicada, dois a dois, e um botão
 * que troca para os quatro da fileira de trás. Só aparecem as casas das vagas que têm caixote.
 */
public class ShelfMenu extends SWMenu {
    public static final int SLOTS = 8 * ShelfBlockEntity.CRATE_SLOTS;
    /** Largura e altura de cada caixote na tela; o inventário fica embaixo, no meio. */
    public static final int CRATE_WIDTH = 176, CRATE_HEIGHT = 69, INVENTORY_X = 88, INVENTORY_Y = 138;
    public static final int SWAP_BUTTON = 0;
    private final @Nullable ShelfBlockEntity shelf;
    private final int[] crates;
    private final DataSlot backside = DataSlot.standalone();

    /** Lado do cliente: a casa clicada chega da abertura; a estante, os caixotes e os nomes vêm do bloco sincronizado. */
    public ShelfMenu(int containerId, Inventory inventory, BlockPos clicked) {
        this(containerId, inventory, clientShelf(inventory.player.level(), clicked), clientLocal(inventory.player.level(), clicked),
                new SimpleContainer(SLOTS), clicked);
    }

    public ShelfMenu(int containerId, Inventory inventory, ShelfBlockEntity shelf, BlockPos local) {
        this(containerId, inventory, shelf, local, shelf.crateLine(ShelfBlockEntity.menuCrates(local)), shelf.getBlockPos());
    }

    private ShelfMenu(int containerId, Inventory inventory, @Nullable ShelfBlockEntity shelf, BlockPos local, Container container, BlockPos fallback) {
        super(SWMenus.SHELF.get(), containerId, shelf != null ? shelf.getBlockPos() : fallback);
        this.shelf = shelf;
        this.crates = ShelfBlockEntity.menuCrates(local);
        addDataSlot(this.backside);
        for (int crate = 0; crate < 4; crate++) {
            int x = crate % 2 * CRATE_WIDTH, y = crate / 2 * CRATE_HEIGHT;
            for (int slot = 0; slot < ShelfBlockEntity.CRATE_SLOTS; slot++) {
                int slotX = 8 + x + slot % 9 * 18, slotY = 13 + y + slot / 9 * 18;
                addSlot(new ShelfSlot(container, crate * ShelfBlockEntity.CRATE_SLOTS + slot, slotX, slotY, crate, false));
                addSlot(new ShelfSlot(container, (4 + crate) * ShelfBlockEntity.CRATE_SLOTS + slot, slotX, slotY, 4 + crate, true));
            }
        }
        addPlayerInventory(inventory, 8 + INVENTORY_X, 13 + INVENTORY_Y);
    }

    private static @Nullable ShelfBlockEntity clientShelf(Level level, BlockPos clicked) {
        BlockState state = level.getBlockState(clicked);
        return state.getBlock() instanceof StoneMultiblockBlock block && block.master(level, clicked, state) instanceof ShelfBlockEntity shelf ? shelf : null;
    }

    private static BlockPos clientLocal(Level level, BlockPos clicked) {
        BlockState state = level.getBlockState(clicked);
        BlockPos local = state.getBlock() instanceof StoneMultiblockBlock block ? block.local(state) : ShelfBlockEntity.TRIGGER;
        return local.getY() < 1 ? ShelfBlockEntity.TRIGGER : local;
    }

    /** Mostrando a fileira de trás. */
    public boolean backside() {
        return this.backside.get() != 0;
    }

    /** O botão de trocar de lado: aqui na hora, e no servidor pelo clique de botão. */
    public void toggleBackside() {
        this.backside.set(backside() ? 0 : 1);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != SWAP_BUTTON) return false;
        toggleBackside();
        return true;
    }

    /** O caixote na posição {@code crate} (0 a 3) do lado mostrado. */
    public ItemStack shownCrate(int crate) {
        return crateAt(backside() ? 4 + crate : crate);
    }

    private ItemStack crateAt(int menuCrate) {
        return this.shelf != null ? this.shelf.crate(this.crates[menuCrate]) : ItemStack.EMPTY;
    }

    /** Casa de um caixote: só existe se ele estiver na vaga e do lado mostrado. */
    private final class ShelfSlot extends Slot {
        private final int crate;
        private final boolean back;

        private ShelfSlot(Container container, int slot, int x, int y, int crate, boolean back) {
            super(container, slot, x, y, Section.CONTAINER);
            this.crate = crate;
            this.back = back;
        }

        @Override
        public boolean isActive() {
            return backside() == this.back && !crateAt(this.crate).isEmpty();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return CrateBlockEntity.allowed(stack) && isActive();
        }
    }
}
