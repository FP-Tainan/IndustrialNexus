package net.industrialnexus.storage.client;

import net.industrialnexus.storage.menu.CraftingTerminalMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela do Terminal de Fabricação: a do terminal, com as molduras da bancada, uma seta e a casa do resultado. */
public class CraftingTerminalScreen extends TerminalScreen<CraftingTerminalMenu> {
    public CraftingTerminalScreen(CraftingTerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.industrialnexus.terminal.encode"), button -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, CraftingTerminalMenu.BUTTON_ENCODE);
            }
        }).bounds(this.leftPos + 82, this.topPos + CraftingTerminalMenu.CRAFT_Y + 40, 50, 12)
                .tooltip(Tooltip.create(Component.translatable("gui.industrialnexus.terminal.encode.hint"))).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.industrialnexus.terminal.process"), button -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, CraftingTerminalMenu.BUTTON_PROCESS);
            }
        }).bounds(this.leftPos + 82, this.topPos + CraftingTerminalMenu.CRAFT_Y + 1, 50, 12)
                .tooltip(Tooltip.create(Component.translatable("gui.industrialnexus.terminal.process.hint"))).build());
    }

    private static final net.minecraft.resources.Identifier CRAFTING_SHEET =
            net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "textures/gui/storage/crafting.png");

    @Override
    protected net.minecraft.resources.Identifier sheet() {
        return CRAFTING_SHEET;
    }

    @Override
    protected int footHeight() {
        return 180;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        super.extractLabels(graphics);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.terminal.crafting"), 8, this.imageHeight - 177, 0xFF404040, false);
    }
}
