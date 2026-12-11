package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.block.entity.RedstoneTimerBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Tela do temporizador ({@code RedstoneTimerScreen} do IE): o intervalo em cima (de 8 batidas a 10 segundos), os canais
 * de saída à esquerda, os de controle à direita e, embaixo deles, a caixa de exigir o sinal de controle.
 */
public class RedstoneTimerScreen extends RedstoneConfigScreen<RedstoneTimerBlockEntity> {
    private static final int WHITE = 0xFFFFFFFF;

    public RedstoneTimerScreen(RedstoneTimerBlockEntity entity, Component title) {
        super(entity, title, 216, 80);
    }

    @Override
    protected void init() {
        super.init();
        addChannelGrid(20, 28, this.entity::channel, "redstoneChannel");
        addChannelGrid(136, 28, this.entity::controlChannel, "redstoneChannelControl");
        addCheckbox(106, 84, Component.translatable("gui.industrialnexus.steelworks.redstone_require_control_signal"),
                this.entity::requireControlSignal, "requireControlSignal");
        addRenderableWidget(new ConfigSlider(this.guiLeft + 15, this.guiTop, 176, RedstoneTimerBlockEntity.TIMER_MIN,
                RedstoneTimerBlockEntity.TIMER_MAX, this.entity.timerSetting(), RedstoneTimerBlockEntity::timeFormatted,
                value -> send("timerSetting", value)));
    }

    @Override
    protected void foreground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, List<Component> tooltip) {
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.redstone_color_output"), this.guiLeft, this.guiTop + 18, WHITE);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.redstone_color_control"), this.guiLeft + 116, this.guiTop + 18, WHITE);
    }
}
