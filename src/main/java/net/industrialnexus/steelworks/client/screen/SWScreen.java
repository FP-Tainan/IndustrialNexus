package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Base das telas do Steelworks ({@code IEContainerScreen}): fundo do IE e títulos em laranja com sombra. */
public abstract class SWScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    /** A cor dos títulos das telas do IE. */
    private static final int LABEL_COLOR = 0xFFF78034;
    protected final Identifier texture;

    /** A largura do fundo de todas as telas do IE; a do alto-forno aprimorado tem um painel além dela. */
    private static final int BACKGROUND_WIDTH = 176;

    protected SWScreen(M menu, Inventory inventory, Component title, String texture) {
        this(menu, inventory, title, texture, BACKGROUND_WIDTH);
    }

    protected SWScreen(M menu, Inventory inventory, Component title, String texture, int imageWidth) {
        this(menu, inventory, title, texture, imageWidth, 166);
    }

    protected SWScreen(M menu, Inventory inventory, Component title, String texture, int imageWidth, int imageHeight) {
        super(menu, inventory, title, imageWidth, imageHeight);
        this.texture = Steelworks.id("textures/gui/steelworks/" + texture + ".png");
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        extractBehindBackground(graphics);
        extractTexture(graphics);
    }

    /** O fundo do IE: as 176 colunas da textura, da altura da tela (a estante monta o dela em pedaços). */
    protected void extractTexture(GuiGraphicsExtractor graphics) {
        graphics.blit(GuiPipeline.TEXTURED, this.texture, this.leftPos, this.topPos, 0, 0, BACKGROUND_WIDTH, this.imageHeight, 256, 256);
    }

    /** O que fica por baixo do fundo ({@code drawContainerBackgroundPre}). */
    protected void extractBehindBackground(GuiGraphicsExtractor graphics) {
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, LABEL_COLOR, true);
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, LABEL_COLOR, true);
    }

    /** Pedaço de uma textura avulsa de {@code width}×{@code height}. */
    protected void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int u, int v, int w, int h, int width, int height) {
        graphics.blit(GuiPipeline.TEXTURED, texture, this.leftPos + x, this.topPos + y, u, v, w, h, width, height);
    }

    /** Fluido subindo de baixo para cima, com a textura parada repetida e a cor do fluido. */
    protected void drawFluid(GuiGraphicsExtractor graphics, FluidVariant variant, int x, int y, int width, int height, double ratio) {
        int fluidHeight = (int) Math.round(height * Math.clamp(ratio, 0.0, 1.0));
        if (variant.isBlank() || fluidHeight <= 0) return;
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(variant.getFluid().defaultFluidState()).stillMaterial().sprite();
        int color = 0xFF000000 | FluidVariantRendering.getColor(variant);
        int left = this.leftPos + x;
        int bottom = this.topPos + y + height;
        int top = bottom - fluidHeight;
        graphics.enableScissor(left, top, left + width, bottom);
        for (int tileY = bottom - width; tileY > top - width; tileY -= width) {
            graphics.blitSprite(GuiPipeline.TEXTURED, sprite, left, tileY, width, width, color);
        }
        graphics.disableScissor();
    }
}
