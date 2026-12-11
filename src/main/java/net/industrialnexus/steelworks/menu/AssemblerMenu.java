package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity;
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
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Tela da montadora ({@code AssemblerMenu} do IE): as três grades de 3×3 dos moldes, que só guardam cópias, com a casa
 * de saída debaixo de cada uma; as dezoito casas de ingredientes; o inventário do jogador; e, escondido, o resultado de
 * cada molde, para a tela mostrar apagado.
 */
public class AssemblerMenu extends SWMenu {
    /** Botões: 0 a 2 limpam o molde; 3 troca o uso recursivo. */
    public static final int BUTTON_RECURSIVE = 3;
    public static final int FIRST_BUFFER = AssemblerBlockEntity.PATTERNS * (AssemblerBlockEntity.GRID + 1);
    public static final int FIRST_PREVIEW = FIRST_BUFFER + AssemblerBlockEntity.BUFFER_SLOTS;
    public static final int FIRST_PLAYER = FIRST_PREVIEW + AssemblerBlockEntity.PATTERNS;

    private final ContainerData data;
    private final @Nullable AssemblerBlockEntity assembler;

    /** Cliente: tudo vazio, preenchido pela sincronização. */
    public AssemblerMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(AssemblerBlockEntity.SLOTS),
                new SimpleContainer(AssemblerBlockEntity.PATTERNS * AssemblerBlockEntity.PATTERN_SIZE),
                new SimpleContainerData(AssemblerBlockEntity.DATA_COUNT), pos, null);
    }

    public AssemblerMenu(int containerId, Inventory inventory, AssemblerBlockEntity assembler) {
        this(containerId, inventory, assembler.inventory(), assembler.patterns(), assembler.data(), assembler.getBlockPos(), assembler);
    }

    private AssemblerMenu(int containerId, Inventory inventory, Container machine, Container patterns, ContainerData data, BlockPos pos,
                          @Nullable AssemblerBlockEntity assembler) {
        super(SWMenus.ASSEMBLER.get(), containerId, pos);
        this.data = data;
        this.assembler = assembler;
        for (int pattern = 0; pattern < AssemblerBlockEntity.PATTERNS; pattern++) {
            for (int i = 0; i < AssemblerBlockEntity.GRID; i++) {
                addSlot(new GhostSlot(patterns, pattern * AssemblerBlockEntity.PATTERN_SIZE + i, 9 + pattern * 58 + i % 3 * 18, 7 + i / 3 * 18, pattern));
            }
            addMachineSlot(machine, AssemblerBlockEntity.FIRST_OUTPUT_SLOT + pattern, 27 + pattern * 58, 64, stack -> false);
        }
        for (int i = 0; i < AssemblerBlockEntity.BUFFER_SLOTS; i++) {
            addMachineSlot(machine, i, 13 + i % 9 * 18, 87 + i / 9 * 18, stack -> true);
        }
        for (int pattern = 0; pattern < AssemblerBlockEntity.PATTERNS; pattern++) {
            addSlot(new PreviewSlot(patterns, pattern * AssemblerBlockEntity.PATTERN_SIZE + AssemblerBlockEntity.GRID));
        }
        addPlayerInventory(inventory, 13, 137);
        addDataSlots(data);
    }

    /** Casa de molde ({@code IESlot.ItemHandlerGhost}): clicar com um item copia um dele; com a mão vazia, limpa. */
    public static final class GhostSlot extends Slot {
        final int pattern;

        GhostSlot(Container container, int index, int x, int y, int pattern) {
            super(container, index, x, y, Slot.Section.CONTAINER);
            this.pattern = pattern;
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
    }

    /** O resultado do molde: viaja com a tela, mas não aparece nem se clica. */
    private static final class PreviewSlot extends Slot {
        PreviewSlot(Container container, int index) {
            super(container, index, -1000, -1000, Slot.Section.CONTAINER);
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
        public boolean isActive() {
            return false;
        }
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        if (slotIndex >= 0 && slotIndex < this.slots.size() && this.slots.get(slotIndex) instanceof GhostSlot ghost) {
            if (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE || input == ContainerInput.CLONE) {
                ItemStack carried = getCarried();
                ghost.set(button == 2 || carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
                if (this.assembler != null) this.assembler.recalculate(ghost.pattern);
            }
            return;
        }
        if (slotIndex >= FIRST_PREVIEW && slotIndex < FIRST_PLAYER) return;
        super.clicked(slotIndex, button, input, player);
    }

    /** As casas de saída e de ingredientes vão para o jogador; do jogador, só para os ingredientes. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem() || slot instanceof GhostSlot || (index >= FIRST_PREVIEW && index < FIRST_PLAYER)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < FIRST_PLAYER) {
            if (!moveItemStackTo(stack, FIRST_PLAYER, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, FIRST_BUFFER, FIRST_PREVIEW, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.assembler == null) return false;
        if (id >= 0 && id < AssemblerBlockEntity.PATTERNS) {
            this.assembler.clearPattern(id);
            return true;
        }
        if (id == BUTTON_RECURSIVE) {
            this.assembler.toggleRecursive();
            return true;
        }
        return false;
    }

    public int energy() {
        return this.data.get(AssemblerBlockEntity.DATA_ENERGY);
    }

    public boolean recursive() {
        return this.data.get(AssemblerBlockEntity.DATA_RECURSIVE) != 0;
    }

    /** Id do fluido do tanque, ou -1 vazio. */
    public int fluid(int tank) {
        return this.data.get(AssemblerBlockEntity.DATA_TANKS + tank * 2);
    }

    /** CL no tanque. */
    public int amount(int tank) {
        return this.data.get(AssemblerBlockEntity.DATA_TANKS + tank * 2 + 1);
    }

    /** O que o molde faz, para a tela mostrar apagado. */
    public ItemStack preview(int pattern) {
        return this.slots.get(FIRST_PREVIEW + pattern).getItem();
    }

    /** O que está na casa de saída do molde. */
    public ItemStack output(int pattern) {
        return this.slots.get(pattern * (AssemblerBlockEntity.GRID + 1) + AssemblerBlockEntity.GRID).getItem();
    }
}
