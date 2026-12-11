package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity;
import net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity.BatchMode;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Tela do loteador de itens ({@code ItemBatcherMenu} do IE): a linha dos nove filtros, que só guardam cópias (com a
 * quantidade do lote), a linha das casas de espera e o inventário do jogador.
 */
public class ItemBatcherMenu extends SWMenu {
    /** Botões: 0 troca o modo; 1 a 9 passam a cor da casa para a seguinte. */
    public static final int BUTTON_MODE = 0, BUTTON_COLOR = 1;
    private static final int DATA_MODE = 0, DATA_COLORS = 1, DATA_COUNT = DATA_COLORS + ItemBatcherBlockEntity.NUM_SLOTS;
    public static final int FIRST_BUFFER = ItemBatcherBlockEntity.NUM_SLOTS, FIRST_PLAYER = 2 * ItemBatcherBlockEntity.NUM_SLOTS;

    private final ContainerData data;
    private final @Nullable ItemBatcherBlockEntity batcher;

    /** Cliente: tudo vazio, preenchido pela sincronização. */
    public ItemBatcherMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(ItemBatcherBlockEntity.NUM_SLOTS), new SimpleContainer(ItemBatcherBlockEntity.NUM_SLOTS),
                new SimpleContainerData(DATA_COUNT), pos, null);
    }

    public ItemBatcherMenu(int containerId, Inventory inventory, ItemBatcherBlockEntity batcher) {
        this(containerId, inventory, batcher.filters(), batcher.buffers(), new ContainerData() {
            @Override
            public int get(int index) {
                return index == DATA_MODE ? batcher.batchMode().ordinal() : batcher.color(index - DATA_COLORS).getId();
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        }, batcher.getBlockPos(), batcher);
    }

    private ItemBatcherMenu(int containerId, Inventory inventory, Container filters, Container buffers, ContainerData data, BlockPos pos,
                            @Nullable ItemBatcherBlockEntity batcher) {
        super(SWMenus.ITEM_BATCHER.get(), containerId, pos);
        this.data = data;
        this.batcher = batcher;
        for (int i = 0; i < ItemBatcherBlockEntity.NUM_SLOTS; i++) addSlot(new GhostSlot(filters, i, 8 + i * 18, 30));
        // a casa de espera aceita qualquer coisa pela tela, como a do IE ({@code SlotItemHandler} sem filtro)
        for (int i = 0; i < ItemBatcherBlockEntity.NUM_SLOTS; i++) addSlot(new Slot(buffers, i, 8 + i * 18, 59, Slot.Section.CONTAINER));
        addPlayerInventory(inventory, 8, 118);
        addDataSlots(data);
    }

    /** Casa de filtro com quantidade ({@code IESlot.ItemHandlerGhost}). */
    public static final class GhostSlot extends Slot {
        GhostSlot(Container container, int index, int x, int y) {
            super(container, index, x, y, Slot.Section.CONTAINER);
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }
    }

    /**
     * O clique numa casa de filtro ({@code IEContainerMenu.clicked}): o botão do meio limpa; o esquerdo copia a pilha da
     * mão (a mesma coisa soma) e o direito, uma unidade; com a mão vazia, limpa.
     */
    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        if (slotIndex >= 0 && slotIndex < this.slots.size() && this.slots.get(slotIndex) instanceof GhostSlot slot) {
            if (input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE && input != ContainerInput.CLONE) return;
            ItemStack inSlot = slot.getItem();
            if (button == 2) {
                slot.set(ItemStack.EMPTY);
            } else if (button == 0 || button == 1) {
                ItemStack held = getCarried();
                int amount = button == 1 ? 1 : Math.min(slot.getMaxStackSize(), held.getCount());
                if (inSlot.isEmpty()) {
                    if (!held.isEmpty()) slot.set(held.copyWithCount(amount));
                } else if (held.isEmpty()) {
                    slot.set(ItemStack.EMPTY);
                } else if (ItemStack.isSameItem(inSlot, held)) {
                    ItemStack grown = inSlot.copyWithCount(Math.min(inSlot.getCount() + amount, slot.getMaxStackSize()));
                    slot.set(grown);
                } else {
                    slot.set(held.copyWithCount(amount));
                }
            }
            return;
        }
        super.clicked(slotIndex, button, input, player);
    }

    /** Das casas do loteador para o jogador; do jogador, só para as casas de espera. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem() || slot instanceof GhostSlot) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < FIRST_PLAYER) {
            if (!moveItemStackTo(stack, FIRST_PLAYER, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, FIRST_BUFFER, FIRST_PLAYER, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    public BatchMode batchMode() {
        return BatchMode.values()[Math.floorMod(this.data.get(DATA_MODE), BatchMode.values().length)];
    }

    public DyeColor color(int slot) {
        return DyeColor.byId(this.data.get(DATA_COLORS + slot));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.batcher == null) return false;
        if (id == BUTTON_MODE) {
            BatchMode[] modes = BatchMode.values();
            this.batcher.setBatchMode(modes[(this.batcher.batchMode().ordinal() + 1) % modes.length]);
            return true;
        }
        int slot = id - BUTTON_COLOR;
        if (slot < 0 || slot >= ItemBatcherBlockEntity.NUM_SLOTS) return false;
        this.batcher.setColor(slot, DyeColor.byId((this.batcher.color(slot).getId() + 1) % 16));
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = pos();
        return player.level().getBlockEntity(pos) instanceof ItemBatcherBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
