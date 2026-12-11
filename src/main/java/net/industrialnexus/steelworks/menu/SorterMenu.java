package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.SorterBlockEntity;
import net.industrialnexus.steelworks.block.entity.SorterBlockEntity.FilterConfig;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Tela do roteador de itens ({@code SorterMenu} do IE): os seis lados, cada um com oito casas de filtro em cruz, e o
 * inventário do jogador. A configuração de cada lado e o rótulo escolhido em cada casa viajam como números: o rótulo é
 * a posição dele na lista do item, que o cliente monta igual.
 */
public class SorterMenu extends SWMenu {
    /** Botões: 0 a 17 trocam um dos três filtros de um lado ({@code lado * 3 + filtro}); de 100 em diante, a rolagem. */
    public static final int BUTTON_SCROLL = 100;
    private static final int DATA_CONFIG = 0, DATA_TAGS = 6, DATA_COUNT = DATA_TAGS + SorterBlockEntity.TOTAL_SLOTS;

    private final ContainerData data;
    private final @Nullable SorterBlockEntity sorter;

    /** Cliente: tudo vazio, preenchido pela sincronização. */
    public SorterMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(SorterBlockEntity.TOTAL_SLOTS), new SimpleContainerData(DATA_COUNT), pos, null);
    }

    public SorterMenu(int containerId, Inventory inventory, SorterBlockEntity sorter) {
        this(containerId, inventory, sorter.filter(), new ContainerData() {
            @Override
            public int get(int index) {
                if (index < DATA_TAGS) return sorter.config(Direction.from3DDataValue(index)).bits();
                int slot = index - DATA_TAGS;
                Identifier tag = sorter.selectedTag(slot);
                return tag == null ? -1 : SorterBlockEntity.FilterTag.availableFor(sorter.filter().getItem(slot)).indexOf(tag);
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        }, sorter.getBlockPos(), sorter);
    }

    private SorterMenu(int containerId, Inventory inventory, Container filter, ContainerData data, BlockPos pos, @Nullable SorterBlockEntity sorter) {
        super(SWMenus.SORTER.get(), containerId, pos);
        this.data = data;
        this.sorter = sorter;
        for (int side = 0; side < 6; side++) {
            for (int i = 0; i < SorterBlockEntity.FILTER_SLOTS_PER_SIDE; i++) {
                // em cruz: três em cima, um de cada lado do meio, três embaixo
                int x = 4 + side / 2 * 58 + (i < 3 ? i * 18 : (i > 4 ? (i - 5) * 18 : (i == 3 ? 0 : 36)));
                int y = 22 + side % 2 * 76 + (i < 3 ? 0 : (i > 4 ? 36 : 18));
                addSlot(new FilterSlot(filter, side * SorterBlockEntity.FILTER_SLOTS_PER_SIDE + i, x, y));
            }
        }
        addPlayerInventory(inventory, 8, 163);
        addDataSlots(data);
    }

    /** Casa de filtro ({@code IESlot.ItemHandlerGhost}): clicar com um item copia um dele; com a mão vazia, limpa. */
    public static final class FilterSlot extends Slot {
        FilterSlot(Container container, int index, int x, int y) {
            super(container, index, x, y, Slot.Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        public Direction side() {
            return Direction.from3DDataValue(getContainerSlot() / SorterBlockEntity.FILTER_SLOTS_PER_SIDE);
        }
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        if (slotIndex >= 0 && slotIndex < this.slots.size() && this.slots.get(slotIndex) instanceof FilterSlot slot) {
            if (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE || input == ContainerInput.CLONE) {
                ItemStack carried = getCarried();
                slot.set(button == 2 || carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
            }
            return;
        }
        super.clicked(slotIndex, button, input, player);
    }

    /** O IE não move nada com shift-clique nesta tela. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public FilterConfig config(Direction side) {
        return FilterConfig.fromBits(this.data.get(DATA_CONFIG + side.get3DDataValue()));
    }

    /** O rótulo escolhido numa casa, ou nada. */
    public @Nullable Identifier selectedTag(int slot) {
        int index = this.data.get(DATA_TAGS + slot);
        List<Identifier> available = SorterBlockEntity.FilterTag.availableFor(getSlot(slot).getItem());
        return index >= 0 && index < available.size() ? available.get(index) : null;
    }

    /** O botão que troca um filtro de um lado. */
    public static int toggleButton(Direction side, int bit) {
        return side.get3DDataValue() * 3 + bit;
    }

    /** O botão da rolagem sobre uma casa: para baixo avança na lista, para cima volta. */
    public static int scrollButton(int slot, boolean down) {
        return BUTTON_SCROLL + slot * 2 + (down ? 1 : 0);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.sorter == null) return false;
        if (id >= 0 && id < 18) {
            Direction side = Direction.from3DDataValue(id / 3);
            FilterConfig config = this.sorter.config(side);
            this.sorter.setConfig(side, switch (id % 3) {
                case 0 -> new FilterConfig(!config.allowTags(), config.considerComponents(), config.ignoreDamage());
                case 1 -> new FilterConfig(config.allowTags(), config.considerComponents(), !config.ignoreDamage());
                default -> new FilterConfig(config.allowTags(), !config.considerComponents(), config.ignoreDamage());
            });
            return true;
        }
        int scroll = id - BUTTON_SCROLL;
        if (scroll < 0 || scroll >= SorterBlockEntity.TOTAL_SLOTS * 2) return false;
        int slot = scroll / 2;
        boolean down = scroll % 2 == 1;
        Direction side = Direction.from3DDataValue(slot / SorterBlockEntity.FILTER_SLOTS_PER_SIDE);
        ItemStack stack = this.sorter.filter().getItem(slot);
        if (!this.sorter.config(side).allowTags() || stack.isEmpty()) return false;
        List<Identifier> tags = SorterBlockEntity.FilterTag.availableFor(stack);
        Identifier selected = this.sorter.selectedTag(slot);
        int index = selected != null ? tags.indexOf(selected) : (down ? -1 : 0);
        this.sorter.setSelectedTag(slot, tags.get(Math.floorMod(index + (down ? 1 : -1), tags.size())));
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = pos();
        return player.level().getBlockEntity(pos) instanceof SorterBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
