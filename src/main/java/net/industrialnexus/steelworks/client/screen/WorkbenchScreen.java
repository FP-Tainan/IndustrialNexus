package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.ConfigurableTool;
import net.industrialnexus.steelworks.network.ToolConfigPayload;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela da prancheta ({@code ModWorkbenchScreen}): o fundo do IE não tem os espaços desenhados, cada um é pintado por
 * cima; as saídas que ainda não dão para fazer aparecem apagadas, com as entradas na dica. Com uma ferramenta, as casas
 * dela no lugar das entradas.
 */
public class WorkbenchScreen extends ToolModificationScreen<WorkbenchMenu> {
    private static final Identifier PAGE_LEFT = Steelworks.id("textures/gui/steelworks/sprites/mod_workbench/page_left.png");
    private static final Identifier PAGE_RIGHT = Steelworks.id("textures/gui/steelworks/sprites/mod_workbench/page_right.png");
    /** O véu sobre a saída que falta ({@code guiGhostRecipeOverlay}). */
    private static final int GHOST = 0xBB333333;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "workbench", 176, 168);
        // o IE calcula a linha do inventário antes de crescer a tela (166 - 91)
        this.inventoryLabelY = 75;
    }

    private boolean paged() {
        return this.menu.recipes().size() > WorkbenchMenu.PER_PAGE;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int count = this.menu.recipes().size();
        for (int i = 0; i < WorkbenchMenu.OWN_SLOTS; i++) {
            Slot slot = this.menu.getSlot(i);
            if (slot instanceof WorkbenchMenu.OutputSlot output && (output.index() >= count || !this.menu.onPage(output.index()))) continue;
            // com uma ferramenta, só as casas dela ({@code AlwaysEmptySlot} não se desenha)
            if (slot instanceof net.industrialnexus.steelworks.menu.ToolModificationMenu.ToolSlot && !slot.isActive()) continue;
            if (i >= WorkbenchMenu.FIRST_INPUT && i < WorkbenchMenu.FIRST_OUTPUT && this.menu.inputsHidden()) continue;
            drawSlot(graphics, this.leftPos + slot.x, this.topPos + slot.y, SLOT_DARK, SLOT_MAIN, SLOT_LIGHT);
        }
        drawCheckboxes(graphics, graphics.mouseX(), graphics.mouseY());
        if (paged()) {
            blit(graphics, PAGE_LEFT, 118, 9, 0, 0, 18, 12, 18, 12);
            blit(graphics, PAGE_RIGHT, 154, 9, 0, 0, 18, 12, 18, 12);
        }
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        for (int i = WorkbenchMenu.FIRST_OUTPUT; i < WorkbenchMenu.FIRST_TOOL; i++) {
            WorkbenchMenu.OutputSlot slot = (WorkbenchMenu.OutputSlot) this.menu.getSlot(i);
            SWRecipes.Blueprint recipe = this.menu.recipe(slot.index());
            if (recipe == null || !this.menu.onPage(slot.index()) || slot.hasItem()) continue;
            int x = this.leftPos + slot.x, y = this.topPos + slot.y;
            graphics.fakeItem(recipe.output(), x, y);
            graphics.fill(x, y, x + 16, y + 16, GHOST);
            if (isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(this.font, ghostTooltip(recipe), mouseX, mouseY);
            }
        }
    }

    /** {@code BlueprintOutputArea}: o nome do resultado e, em cinza, quanto de cada entrada; etiqueta mostra um item por vez. */
    private List<Component> ghostTooltip(SWRecipes.Blueprint recipe) {
        List<Component> lines = new ArrayList<>();
        ItemStack output = recipe.output();
        lines.add(output.getHoverName().copy().withStyle(output.getRarity().color()));
        int tick = this.minecraft.player == null ? 0 : this.minecraft.player.tickCount;
        for (SWRecipes.SizedInput input : recipe.inputs()) {
            List<ItemStack> examples = input.examples();
            if (examples.isEmpty()) continue;
            ItemStack example = examples.get(tick / 20 % examples.size());
            lines.add(Component.literal(input.count() + "x ").append(example.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (paged() && event.button() == 0) {
            int button = isHovering(118, 9, 18, 12, event.x(), event.y()) ? WorkbenchMenu.BUTTON_PREVIOUS
                    : isHovering(154, 9, 18, 12, event.x(), event.y()) ? WorkbenchMenu.BUTTON_NEXT : 0;
            if (button != 0) {
                this.menu.clickMenuButton(this.minecraft.player, button);
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
