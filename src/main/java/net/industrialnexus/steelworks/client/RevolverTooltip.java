package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.client.screen.RevolverScreen;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/** O tambor na dica do revólver ({@code RevolverClientTooltip}): 40×40, desenhado pela metade. */
public record RevolverTooltip(RevolverItem.Cylinder data) implements ClientTooltipComponent {
    @Override
    public int getHeight(Font font) {
        return 40;
    }

    @Override
    public int getWidth(Font font) {
        return 40;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(0.5F, 0.5F);
        RevolverScreen.drawExternalGUI(this.data.bullets(), this.data.count(), graphics, 0, 0);
        graphics.pose().popMatrix();
    }
}
