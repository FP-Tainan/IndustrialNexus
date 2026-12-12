package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.item.tool.ConfigurableTool;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * O kit de manutenção aberto ({@code MaintenanceKitContainer}): a ferramenta no espaço de cima e, como na prancheta, as
 * casas dela, ou as opções da que se ajusta. Fechar a tela devolve a ferramenta e, se uma ferramenta que se monta passou
 * pelo espaço, gasta um de durabilidade do kit. A casa da barra com o kit fica travada.
 */
public class MaintenanceKitMenu extends ToolModificationMenu {
    private final SimpleContainer toolInventory = new SimpleContainer(1);
    private final EquipmentSlot equipmentSlot;
    private final ItemStack heldItem;
    private final int internalSlots;
    private final int blockedSlot;
    /** Uma ferramenta que se monta passou pelo espaço ({@code wasUsed}). */
    private boolean wasUsed;

    public MaintenanceKitMenu(int containerId, Inventory inventory, InteractionHand hand) {
        super(SWMenus.MAINTENANCE_KIT.get(), containerId, inventory.player, inventory.player.level().isClientSide());
        this.equipmentSlot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        this.heldItem = this.player.getItemBySlot(this.equipmentSlot).copy();
        addSlot(new Slot(this.toolInventory, 0, 28, 10, Slot.Section.CONTAINER) {
            /** {@code IESlot.Maintenance}: uma ferramenta que se monta ou uma que se ajusta. */
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (stack.isEmpty()) return false;
                if (stack.getItem() instanceof UpgradeableTool tool) return tool.canModify(stack);
                return stack.getItem() instanceof ConfigurableTool tool && tool.canConfigure(stack);
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                if (stack.getItem() instanceof UpgradeableTool tool) tool.removeFromWorkbench(player, stack);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                refresh();
            }
        });
        addToolSlots();
        this.internalSlots = this.slots.size();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 85 + row * 18, Slot.Section.INVENTORY));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 143, Slot.Section.HOTBAR));
        this.blockedSlot = inventory.getSelectedSlot() + 27 + this.internalSlots;
        refresh();
    }

    @Override
    protected ItemStack tool() {
        return this.toolInventory.getItem(0);
    }

    /** {@code updateSlots}: as casas da ferramenta que está no espaço; uma ferramenta que se monta gasta o kit. */
    private void refresh() {
        ItemStack tool = tool();
        if (tool.getItem() instanceof UpgradeableTool) this.wasUsed = true;
        rebindTool(tool);
    }

    public EquipmentSlot equipmentSlot() {
        return this.equipmentSlot;
    }

    public int internalSlots() {
        return this.internalSlots;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < this.internalSlots) {
            if (!moveItemStackTo(stack, this.internalSlots, this.internalSlots + 36, true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof UpgradeableTool tool && tool.canModify(stack)
                || stack.getItem() instanceof ConfigurableTool configurable && configurable.canConfigure(stack)) {
            if (!moveItemStackTo(stack, 0, 1, true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int i = 1; i < this.internalSlots; i++) {
                Slot target = this.slots.get(i);
                if (target.mayPlace(stack) && moveItemStackTo(stack, i, i + 1, true)) {
                    moved = true;
                    break;
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, original);
        return original;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (slotId == this.blockedSlot) return;
        if (input == ContainerInput.SWAP && button == player.getInventory().getSelectedSlot()) return;
        super.clicked(slotId, button, input, player);
        broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return ItemStack.isSameItem(player.getItemBySlot(this.equipmentSlot), this.heldItem);
    }

    /** {@code removed}: o kit gasta um (e volta para a mão como estava ao abrir) e a ferramenta volta para o jogador. */
    @Override
    public void removed(Player player) {
        if (this.wasUsed) {
            this.heldItem.hurtAndBreak(1, player, this.equipmentSlot);
            player.setItemSlot(this.equipmentSlot, this.heldItem);
        }
        super.removed(player);
        clearContainer(player, this.toolInventory);
    }
}
