package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrade;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela da prancheta ({@code ModWorkbenchContainer}): a planta no espaço da esquerda, seis entradas e, à direita, uma
 * saída por receita da planta, nove por página. Uma saída aparece quando as entradas dão para fazê-la; tirá-la gasta
 * as entradas. Os espaços são fixos (o IE refaz a lista a cada troca de planta); as saídas sem receita ficam apagadas.
 * Com uma ferramenta que se monta no lugar da planta ({@link UpgradeableTool}), as entradas somem e aparecem as casas
 * da ferramenta, trocadas no lugar quando a ferramenta muda.
 */
public class WorkbenchMenu extends ToolModificationMenu {
    public static final int OUTPUTS = 27;
    public static final int PER_PAGE = 9;
    public static final int FIRST_INPUT = 1;
    public static final int FIRST_OUTPUT = FIRST_INPUT + WorkbenchBlockEntity.INPUTS;
    public static final int FIRST_TOOL = FIRST_OUTPUT + OUTPUTS;
    public static final int OWN_SLOTS = FIRST_TOOL + TOOL_SLOTS;
    public static final int BUTTON_PREVIOUS = 1;
    public static final int BUTTON_NEXT = 2;

    private final Container inventory;
    private final SimpleContainer outputs = new SimpleContainer(OUTPUTS);
    private final BlockPos pos;
    private final DataSlot page = DataSlot.standalone();
    private List<SWRecipes.Blueprint> recipes = List.of();

    /** Cliente: o inventário vem pela sincronização. */
    public WorkbenchMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(WorkbenchBlockEntity.SIZE), pos, true);
    }

    public WorkbenchMenu(int containerId, Inventory inventory, WorkbenchBlockEntity workbench) {
        this(containerId, inventory, workbench.inventory(), workbench.getBlockPos(), false);
    }

    private WorkbenchMenu(int containerId, Inventory player, Container inventory, BlockPos pos, boolean client) {
        super(SWMenus.WORKBENCH.get(), containerId, player.player, client);
        this.inventory = inventory;
        this.pos = pos;
        addSlot(new Slot(inventory, WorkbenchBlockEntity.SLOT_TOOL, 24, 22, Slot.Section.CONTAINER) {
            /** {@code IESlot.ModWorkbench}: a planta, uma ferramenta que se monta ou uma que se ajusta. */
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof BlueprintItem || stack.getItem() instanceof UpgradeableTool tool && tool.canModify(stack)
                        || stack.getItem() instanceof net.industrialnexus.steelworks.item.tool.ConfigurableTool configurable && configurable.canConfigure(stack);
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                if (stack.getItem() instanceof UpgradeableTool tool) tool.removeFromWorkbench(player, stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                refresh();
            }
        });
        for (int i = 0; i < WorkbenchBlockEntity.INPUTS; i++) {
            addSlot(new Slot(inventory, FIRST_INPUT + i, i % 2 == 0 ? 74 : 92, 21 + i / 2 * 18, Slot.Section.CONTAINER) {
                // com uma ferramenta na mesa as entradas somem (o IE não as põe na lista)
                @Override
                public boolean isActive() {
                    return !inputsHidden();
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !inputsHidden();
                }

                @Override
                public boolean mayPickup(Player player) {
                    return !inputsHidden();
                }

                @Override
                public void setChanged() {
                    super.setChanged();
                    updateOutputs();
                }
            });
        }
        for (int i = 0; i < OUTPUTS; i++) addSlot(new OutputSlot(i, 118 + i % 3 * 18, 21 + i % PER_PAGE / 3 * 18));
        addToolSlots();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(player, col + row * 9 + 9, 8 + col * 18, 87 + row * 18, Slot.Section.INVENTORY));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(player, col, 8 + col * 18, 145, Slot.Section.HOTBAR));
        addDataSlot(this.page);
        refresh();
    }

    public BlockPos pos() {
        return this.pos;
    }

    /** As receitas da planta no espaço 0, na ordem das saídas. */
    public List<SWRecipes.Blueprint> recipes() {
        return this.recipes;
    }

    public int page() {
        return this.page.get();
    }

    public int pages() {
        return Math.max(1, (this.recipes.size() + PER_PAGE - 1) / PER_PAGE);
    }

    /** A saída {@code index} está na página que se vê. */
    public boolean onPage(int index) {
        return index / PER_PAGE == this.page.get();
    }

    public @Nullable SWRecipes.Blueprint recipe(int index) {
        return index < this.recipes.size() ? this.recipes.get(index) : null;
    }

    /** {@code rebindSlots}: só com a planta (ou nada) há entradas; a ferramenta que se ajusta também as esconde. */
    public boolean inputsHidden() {
        return toolMode() || this.inventory.getItem(WorkbenchBlockEntity.SLOT_TOOL).getItem() instanceof net.industrialnexus.steelworks.item.tool.ConfigurableTool;
    }

    @Override
    protected ItemStack tool() {
        return this.inventory.getItem(WorkbenchBlockEntity.SLOT_TOOL);
    }

    /** A ferramenta guardou o que tem: a mesa também. */
    @Override
    protected void toolSaved() {
        this.inventory.setChanged();
    }

    /** A planta mudou: outras receitas e volta à primeira página se a atual sumiu; uma ferramenta mostra as suas casas. */
    private void refresh() {
        ItemStack tool = this.inventory.getItem(WorkbenchBlockEntity.SLOT_TOOL);
        this.recipes = tool.getItem() instanceof BlueprintItem ? SWRecipes.blueprints(BlueprintItem.category(tool)) : List.of();
        if (this.page.get() >= pages()) this.page.set(0);
        rebindTool(tool);
        updateOutputs();
    }

    /** {@code BlueprintInventory.updateOutputs}: cada saída mostra o resultado se as entradas dão para fazê-lo. */
    private void updateOutputs() {
        List<ItemStack> inputs = inputs();
        for (int i = 0; i < OUTPUTS; i++) {
            SWRecipes.Blueprint recipe = recipe(i);
            this.outputs.setItem(i, recipe != null && recipe.maxCrafted(inputs) > 0 ? recipe.output() : ItemStack.EMPTY);
        }
    }

    private List<ItemStack> inputs() {
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < WorkbenchBlockEntity.INPUTS; i++) inputs.add(this.inventory.getItem(FIRST_INPUT + i));
        return inputs;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int pages = pages();
        if (id == BUTTON_PREVIOUS) this.page.set(Math.floorMod(this.page.get() - 1, pages));
        else if (id == BUTTON_NEXT) this.page.set(Math.floorMod(this.page.get() + 1, pages));
        else return false;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < OWN_SLOTS) {
            if (!moveItemStackTo(stack, OWN_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if ((stack.getItem() instanceof BlueprintItem || stack.getItem() instanceof UpgradeableTool
                || stack.getItem() instanceof net.industrialnexus.steelworks.item.tool.ConfigurableTool) && this.slots.get(0).mayPlace(stack)
                && !this.slots.get(0).hasItem()) {
            if (!moveItemStackTo(stack, 0, FIRST_INPUT, false)) return ItemStack.EMPTY;
        } else if (toolMode()) {
            if (!moveItemStackTo(stack, FIRST_TOOL, OWN_SLOTS, false)) return ItemStack.EMPTY;
        } else if (inputsHidden() || !moveItemStackTo(stack, FIRST_INPUT, FIRST_OUTPUT, false)) {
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
        return slot.container != this.outputs && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(this.pos) instanceof WorkbenchBlockEntity
                && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }

    /** Saída de uma receita ({@code IESlot.BlueprintOutput}). */
    public final class OutputSlot extends Slot {
        private final int index;

        OutputSlot(int index, int x, int y) {
            super(WorkbenchMenu.this.outputs, index, x, y, Slot.Section.CONTAINER);
            this.index = index;
        }

        public int index() {
            return this.index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean isActive() {
            return hasItem() && onPage(this.index);
        }

        @Override
        public boolean mayPickup(Player player) {
            return onPage(this.index);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            SWRecipes.Blueprint recipe = recipe(this.index);
            if (recipe != null) {
                List<ItemStack> inputs = inputs();
                recipe.consume(inputs, 1);
                for (int i = 0; i < inputs.size(); i++) WorkbenchMenu.this.inventory.setItem(FIRST_INPUT + i, inputs.get(i));
            }
            updateOutputs();
            super.onTake(player, stack);
        }
    }
}
