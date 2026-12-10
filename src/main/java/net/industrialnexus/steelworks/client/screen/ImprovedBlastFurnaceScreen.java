package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.menu.ImprovedBlastFurnaceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela do alto-forno aprimorado ({@code BlastFurnaceScreen.Advanced}): um painel à direita com as luzes dos aquecedores. */
public class ImprovedBlastFurnaceScreen extends CrudeBlastFurnaceScreen<ImprovedBlastFurnaceMenu> {
    /** A cor dos textos do painel no IE. */
    private static final int PANEL_COLOR = 0xFFAEAEAE;

    public ImprovedBlastFurnaceScreen(ImprovedBlastFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 210);
    }

    @Override
    protected void extractBehindBackground(GuiGraphicsExtractor graphics) {
        blit(graphics, this.texture, 140, 11, 176, 32, 70, 46, 256, 256);
        if (this.menu.leftHeater()) blit(graphics, this.texture, 182, 27, 200, 22, 10, 10, 256, 256);
        if (this.menu.rightHeater()) blit(graphics, this.texture, 182, 39, 200, 22, 10, 10, 256, 256);
    }

    /** Como no IE, só os textos do painel: esta tela não escreve o título nem o do inventário. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        Component title = Component.translatable("gui.industrialnexus.steelworks.preheaters");
        graphics.text(this.font, title, 175 - this.font.width(title) / 2, 18, PANEL_COLOR, true);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.left"), 154, 28, PANEL_COLOR, true);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.right"), 154, 40, PANEL_COLOR, true);
    }
}
