package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.menu.MaintenanceKitMenu;
import net.industrialnexus.steelworks.menu.ToolModificationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Tela do kit de manutenção ({@code MaintenanceKitScreen}): o fundo de 195 do IE; o espaço da ferramenta e as casas dela
 * pintados por cima, mais claros que os da prancheta ({@code GuiHelper.drawSlot} com transparência 68).
 */
public class MaintenanceKitScreen extends ToolModificationScreen<MaintenanceKitMenu> {
    private static final int ALPHA = 68 << 24;
    private static final int DARK = ALPHA | 0x373737;
    private static final int MAIN = ALPHA | 0x8B8B8B;
    private static final int LIGHT = ALPHA | 0xFFFFFF;

    public MaintenanceKitScreen(MaintenanceKitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "maintenance_kit", 195, 166);
        this.inventoryLabelY = this.imageHeight - 91;
    }

    @Override
    protected void extractTexture(GuiGraphicsExtractor graphics) {
        graphics.blit(GuiPipeline.TEXTURED, this.texture, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        for (int i = 0; i < this.menu.internalSlots(); i++) {
            Slot slot = this.menu.getSlot(i);
            if (slot instanceof ToolModificationMenu.ToolSlot && !slot.isActive()) continue;
            drawSlot(graphics, this.leftPos + slot.x, this.topPos + slot.y, DARK, MAIN, LIGHT);
        }
        drawCheckboxes(graphics, graphics.mouseX(), graphics.mouseY());
    }
}
