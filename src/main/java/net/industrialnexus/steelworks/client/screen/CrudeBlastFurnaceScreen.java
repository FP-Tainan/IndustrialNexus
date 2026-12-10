package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.menu.CrudeBlastFurnaceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela do alto-forno bruto ({@code BlastFurnaceScreen}): chama do combustível e seta do trabalho. */
public class CrudeBlastFurnaceScreen<M extends CrudeBlastFurnaceMenu> extends SWScreen<M> {
    public CrudeBlastFurnaceScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "blast_furnace");
    }

    protected CrudeBlastFurnaceScreen(M menu, Inventory inventory, Component title, int imageWidth) {
        super(menu, inventory, title, "blast_furnace", imageWidth);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        if (this.menu.lastBurnTime() > 0) {
            int h = (int) (12.0F * this.menu.burnTime() / this.menu.lastBurnTime());
            blit(graphics, this.texture, 56, 37 + 12 - h, 179, 13 - h, 9, h, 256, 256);
        }
        if (this.menu.processMax() > 0) {
            int w = (int) (22.0F * (1.0F - (float) this.menu.process() / this.menu.processMax()));
            blit(graphics, this.texture, 76, 35, 177, 14, w, 16, 256, 256);
        }
    }
}
