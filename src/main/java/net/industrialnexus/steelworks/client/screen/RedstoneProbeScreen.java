package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.block.entity.RedstoneProbeBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Tela da sonda ({@code RedstoneProbeScreen} do IE): o limiar em cima, os canais de envio à esquerda e os de recepção à
 * direita.
 */
public class RedstoneProbeScreen extends RedstoneConfigScreen<RedstoneProbeBlockEntity> {
    private static final int WHITE = 0xFFFFFFFF;

    public RedstoneProbeScreen(RedstoneProbeBlockEntity entity, Component title) {
        super(entity, title, 216, 80);
    }

    @Override
    protected void init() {
        super.init();
        addChannelGrid(20, 28, this.entity::sending, "redstoneChannelSending");
        addChannelGrid(136, 28, this.entity::channel, "redstoneChannel");
        addRenderableWidget(new ConfigSlider(this.guiLeft + 15, this.guiTop, 64, 0, 15, this.entity.outputThreshold(),
                value -> Component.translatable("gui.industrialnexus.steelworks.output_threshold").append(String.valueOf(value)),
                value -> send("outputThreshold", value)));
    }

    @Override
    protected void foreground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, List<Component> tooltip) {
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.redstone_color_sending"), this.guiLeft, this.guiTop + 18, WHITE);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.redstone_color_receiving"), this.guiLeft + 116, this.guiTop + 18, WHITE);
    }
}
