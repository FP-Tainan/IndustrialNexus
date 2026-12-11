package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.block.entity.RedstoneStateCellBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Tela da célula de estado ({@code RedstoneStateCellScreen} do IE): os canais de gravar à esquerda, os de apagar à
 * direita e os de saída embaixo, no meio.
 */
public class RedstoneStateCellScreen extends RedstoneConfigScreen<RedstoneStateCellBlockEntity> {
    private static final int WHITE = 0xFFFFFFFF;

    public RedstoneStateCellScreen(RedstoneStateCellBlockEntity entity, Component title) {
        super(entity, title, 216, 80);
    }

    @Override
    protected void init() {
        super.init();
        addChannelGrid(0, 12, this.entity::setChannel, "redstoneChannelSet");
        addChannelGrid(120, 12, this.entity::resetChannel, "redstoneChannelReset");
        addChannelGrid(60, 88, this.entity::channel, "redstoneChannel");
    }

    @Override
    protected void foreground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, List<Component> tooltip) {
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.redstone_color_set"), this.guiLeft + 20, this.guiTop, WHITE);
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.redstone_color_reset"), this.guiLeft + 156, this.guiTop, WHITE);
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.redstone_color_output"), this.guiLeft + 88, this.guiTop + 76, WHITE);
    }
}
