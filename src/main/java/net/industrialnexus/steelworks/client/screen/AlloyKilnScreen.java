package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.menu.AlloyKilnMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Tela do forno de liga ({@code AlloySmelterScreen}): o fundo é o dele, mas a chama e a seta vêm da textura do
 * alto-forno, como no IE ({@code BlastFurnaceScreen.drawFlameAndArrow}), com a seta mais à direita.
 */
public class AlloyKilnScreen extends SWScreen<AlloyKilnMenu> {
    private static final Identifier BLAST_FURNACE = Steelworks.id("textures/gui/steelworks/blast_furnace.png");

    public AlloyKilnScreen(AlloyKilnMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "alloy_smelter");
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        if (this.menu.lastBurnTime() > 0) {
            int h = (int) (12.0F * this.menu.burnTime() / this.menu.lastBurnTime());
            blit(graphics, BLAST_FURNACE, 56, 37 + 12 - h, 179, 13 - h, 9, h, 256, 256);
        }
        if (this.menu.processMax() > 0) {
            int w = (int) (22.0F * (1.0F - (float) this.menu.process() / this.menu.processMax()));
            blit(graphics, BLAST_FURNACE, 84, 35, 177, 14, w, 16, 256, 256);
        }
    }
}
