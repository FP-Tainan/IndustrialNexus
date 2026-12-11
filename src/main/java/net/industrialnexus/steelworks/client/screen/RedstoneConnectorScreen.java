package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Tela do conector de redstone ({@code RedstoneConnectorScreen} do IE): o botão de entrada ou saída e os 16 canais.
 */
public class RedstoneConnectorScreen extends RedstoneConfigScreen<RedstoneConnectorBlockEntity> {
    private static final Identifier INPUT = sprite("redstone_configuration/input");
    private static final Identifier OUTPUT = sprite("redstone_configuration/output");

    public RedstoneConnectorScreen(RedstoneConnectorBlockEntity entity, Component title) {
        super(entity, title, 100, 120);
    }

    @Override
    protected void init() {
        super.init();
        addChannelGrid(22, 44, this.entity::channel, "redstoneChannel");
    }

    private boolean overMode(double mouseX, double mouseY) {
        int x = this.guiLeft + 41, y = this.guiTop + 20;
        return mouseX >= x && mouseY >= y && mouseX < x + 18 && mouseY < y + 18;
    }

    @Override
    protected void foreground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, List<Component> tooltip) {
        boolean output = this.entity.isRSOutput();
        graphics.blit(GuiPipeline.TEXTURED, output ? OUTPUT : INPUT, this.guiLeft + 41, this.guiTop + 20, 0, 0, 18, 18, 18, 18);
        if (overMode(mouseX, mouseY)) {
            tooltip.add(Component.translatable("gui.industrialnexus.steelworks.redstone_iomode"));
            tooltip.add(Component.translatable("gui.industrialnexus.steelworks.io." + (output ? "output" : "input")).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && overMode(event.x(), event.y())) {
            playClick();
            send("ioMode", this.entity.isRSOutput() ? 0 : 1);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
