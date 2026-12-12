package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.ToolboxBlockEntity;
import net.industrialnexus.steelworks.item.ToolboxItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A caixa de ferramentas aberta ({@code ToolboxMenu} do IE): três casas de comida, sete de ferramentas, seis de fiação e
 * sete de qualquer coisa, e o inventário embaixo. Aberta da mão, as casas escrevem direto no item e a casa da barra
 * que estava escolhida fica travada.
 */
public class ToolboxMenu extends AbstractContainerMenu {
    /** As posições das 23 casas, na ordem dos grupos. */
    private static final int[][] SLOT_POSITIONS = positions();

    private final Container container;
    private final int blockedSlot;
    private final @Nullable EquipmentSlot equipmentSlot;
    private final ItemStack heldItem;

    /** Lado do cliente, aberta da mão. */
    public ToolboxMenu(int containerId, Inventory inventory, InteractionHand hand) {
        this(SWMenus.TOOLBOX.get(), containerId, inventory, hand, null);
    }

    /** Lado do cliente, aberta no bloco. */
    public ToolboxMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(SWMenus.TOOLBOX_BLOCK.get(), containerId, inventory, null, new SimpleContainer(ToolboxItem.SLOT_COUNT));
    }

    /** Lado do servidor, aberta no bloco. */
    public ToolboxMenu(int containerId, Inventory inventory, ToolboxBlockEntity toolbox) {
        this(SWMenus.TOOLBOX_BLOCK.get(), containerId, inventory, null, toolbox.container());
    }

    private ToolboxMenu(MenuType<?> type, int containerId, Inventory inventory, @Nullable InteractionHand hand, @Nullable Container blockContainer) {
        super(type, containerId);
        Player player = inventory.player;
        if (hand != null) {
            EquipmentSlot equipment = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            this.equipmentSlot = equipment;
            this.heldItem = player.getItemBySlot(equipment).copy();
            // no servidor as casas escrevem no item da mão; no cliente o servidor manda o conteúdo
            this.container = player.level().isClientSide() ? new SimpleContainer(ToolboxItem.SLOT_COUNT)
                    : new ToolContents.Backed(() -> player.getItemBySlot(equipment), () -> {});
        } else {
            this.equipmentSlot = null;
            this.heldItem = ItemStack.EMPTY;
            this.container = blockContainer;
        }
        for (int i = 0; i < ToolboxItem.SLOT_COUNT; i++) {
            int slot = i;
            addSlot(new Slot(this.container, i, SLOT_POSITIONS[i][0], SLOT_POSITIONS[i][1], Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ToolboxItem.canInsert(stack, slot);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 157 + row * 18, Slot.Section.INVENTORY));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 215, Slot.Section.HOTBAR));
        // {@code setBlockedSlot}: a casa da barra escolhida, mesmo aberta da outra mão
        this.blockedSlot = hand != null ? inventory.getSelectedSlot() + 27 + ToolboxItem.SLOT_COUNT : -1;
    }

    private static int[][] positions() {
        int[][] positions = new int[ToolboxItem.SLOT_COUNT][];
        int[][] fixed = { {48, 24}, {30, 42}, {48, 42}, {75, 24}, {93, 24}, {111, 24}, {75, 42}, {93, 42}, {111, 42}, {129, 42} };
        System.arraycopy(fixed, 0, positions, 0, fixed.length);
        for (int j = 0; j < 6; j++) positions[10 + j] = new int[]{35 + j * 18, 77};
        for (int j = 0; j < 7; j++) positions[16 + j] = new int[]{26 + j * 18, 112};
        return positions;
    }

    public int blockedSlot() {
        return this.blockedSlot;
    }

    /** {@code IEContainerMenu.quickMoveStack}: das casas para o inventário (de trás para a frente) ou do inventário para as casas que aceitam. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < ToolboxItem.SLOT_COUNT) {
            if (!moveItemStackTo(stack, ToolboxItem.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, ToolboxItem.SLOT_COUNT, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    /** A casa da caixa não se mexe, nem pela tecla de número. */
    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (this.blockedSlot >= 0 && (slotId == this.blockedSlot || input == ContainerInput.SWAP && button == player.getInventory().getSelectedSlot())) return;
        super.clicked(slotId, button, input, player);
    }

    /** {@code itemCtx}: ainda há uma caixa na mão; no bloco, a caixa ainda está ali e perto. */
    @Override
    public boolean stillValid(Player player) {
        if (this.equipmentSlot != null) return ItemStack.isSameItem(player.getItemBySlot(this.equipmentSlot), this.heldItem);
        return this.container.stillValid(player);
    }
}
