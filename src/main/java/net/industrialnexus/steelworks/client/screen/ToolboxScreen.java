package net.industrialnexus.steelworks.client.screen;

import java.util.List;
import java.util.Optional;
import net.industrialnexus.steelworks.item.ToolboxItem;
import net.industrialnexus.steelworks.menu.ToolboxMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * A caixa de ferramentas aberta ({@code ToolboxScreen} do IE): a tampa aberta passa 17 pixels acima da tela; sobre uma
 * casa vazia, a dica diz o grupo que ela aceita.
 */
public class ToolboxScreen extends SWScreen<ToolboxMenu> {
    private static final int LID = 17;

    public ToolboxScreen(ToolboxMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "toolbox", 176, 238);
    }

    @Override
    protected void init() {
        super.init();
        this.inventoryLabelY = this.imageHeight - 91;
    }

    @Override
    protected void extractTexture(GuiGraphicsExtractor graphics) {
        graphics.blit(GuiPipeline.TEXTURED, this.texture, this.leftPos, this.topPos - LID, 0, 0, 176, this.imageHeight + LID, 256, 256);
    }

    /** {@code gatherAdditionalTooltips}: o grupo da casa vazia sob o mouse, em cinza. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        int hovered = -1;
        for (int i = 0; i < ToolboxItem.SLOT_COUNT; i++) {
            Slot slot = this.menu.getSlot(i);
            if (!slot.hasItem() && mouseX > this.leftPos + slot.x && mouseX < this.leftPos + slot.x + 16
                    && mouseY > this.topPos + slot.y && mouseY < this.topPos + slot.y + 16) hovered = i;
        }
        if (hovered >= 0) {
            graphics.setTooltipForNextFrame(this.font, List.of(ToolboxItem.Category.of(hovered).label().withStyle(ChatFormatting.GRAY)),
                    Optional.empty(), mouseX, mouseY);
        }
    }
}
