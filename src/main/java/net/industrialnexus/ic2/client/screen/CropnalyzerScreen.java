package net.industrialnexus.ic2.client.screen;

import net.industrialnexus.ic2.IC2Reborn;
import net.industrialnexus.ic2.crop.CropCard;
import net.industrialnexus.ic2.crop.CropCards;
import net.industrialnexus.ic2.item.CropSeedItem;
import net.industrialnexus.ic2.menu.CropnalyzerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Tela do Cropnalyzer ({@code GuiCropnalyzer}): mostra no visor o que o nível de análise do saco
 * da direita revela — nome (1), nível e descobridor (2), atributos (3) e Gr/Ga/Re (4).
 */
public class CropnalyzerScreen extends AbstractContainerScreen<CropnalyzerMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IC2Reborn.MODID, "textures/gui/guicropnalyzer.png");
    private static final String[] ROMAN = {"0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII", "XIV", "XV", "XVI"};
    private static final int WHITE = 0xFFFFFF;
    private static final int GROWTH_COLOR = 0xADFF2F;
    private static final int GAIN_COLOR = 0xEEC800;
    private static final int RESISTANCE_COLOR = 0x00CED1;

    public CropnalyzerScreen(CropnalyzerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 223);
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
        text(graphics, this.title, 74, 11, 0x000000);

        CropSeedItem.CropSeed seed = CropSeedItem.data(this.menu.scannedSeed());
        if (seed == null) return;
        if (seed.scan() == 0) {
            text(graphics, Component.translatableWithFallback("gui.industrialnexus.cropnalyzer.unknown", "UNKNOWN"), 8, 37, WHITE);
            return;
        }
        CropCard card = CropCards.byId(seed.crop());
        if (card == null) return;

        text(graphics, card.name(), 8, 37, WHITE);
        if (seed.scan() >= 2) {
            int tier = card.properties().tier();
            String roman = tier >= 0 && tier < ROMAN.length ? ROMAN[tier] : Integer.toString(tier);
            text(graphics, Component.translatableWithFallback("gui.industrialnexus.cropnalyzer.tier", "Tier: %s", roman), 8, 50, WHITE);
            text(graphics, Component.translatableWithFallback("gui.industrialnexus.cropnalyzer.discovered", "Discovered by:"), 8, 73, WHITE);
            text(graphics, Component.literal(card.discoveredBy()), 8, 86, WHITE);
        }
        if (seed.scan() >= 3) {
            text(graphics, Component.literal(card.desc(0)), 8, 109, WHITE);
            text(graphics, Component.literal(card.desc(1)), 8, 122, WHITE);
        }
        if (seed.scan() >= 4) {
            text(graphics, Component.translatableWithFallback("gui.industrialnexus.cropnalyzer.growth", "Growth:"), 118, 37, GROWTH_COLOR);
            text(graphics, Component.literal(Integer.toString(seed.growth())), 118, 50, GROWTH_COLOR);
            text(graphics, Component.translatableWithFallback("gui.industrialnexus.cropnalyzer.gain", "Gain:"), 118, 73, GAIN_COLOR);
            text(graphics, Component.literal(Integer.toString(seed.gain())), 118, 86, GAIN_COLOR);
            text(graphics, Component.translatableWithFallback("gui.industrialnexus.cropnalyzer.resistance", "Resis.:"), 118, 109, RESISTANCE_COLOR);
            text(graphics, Component.literal(Integer.toString(seed.resistance())), 118, 122, RESISTANCE_COLOR);
        }
    }

    private void text(GuiGraphicsExtractor graphics, Component component, int x, int y, int color) {
        graphics.text(this.font, component, x, y, 0xFF000000 | color, false);
    }
}
