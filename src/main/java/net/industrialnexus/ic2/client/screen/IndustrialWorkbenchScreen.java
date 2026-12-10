package net.industrialnexus.ic2.client.screen;

import net.industrialnexus.ic2.IC2Reborn;
import net.industrialnexus.ic2.menu.IndustrialWorkbenchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Tela da bancada industrial (fundo do IC2, 194×228). */
public class IndustrialWorkbenchScreen extends AbstractContainerScreen<IndustrialWorkbenchMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IC2Reborn.MODID, "textures/gui/guiindustrialworkbench.png");

    public IndustrialWorkbenchScreen(IndustrialWorkbenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 194, 228);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float partialTick = graphics.partialTicks();
        super.extractBackground(graphics);
        graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        graphics.text(this.font, this.title, 30, 32, 0xFF404040, false);
    }
}
