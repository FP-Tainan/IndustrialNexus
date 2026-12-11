package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.network.RedstoneConfigPayload;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * Base das telas da chave de fenda nos conectores de redstone ({@code ClientBlockEntityScreen} do IE): só botões sobre o
 * mundo, sem fundo próprio. Cada botão manda uma chave ao servidor ({@link RedstoneConfigPayload}).
 */
public abstract class RedstoneConfigScreen<T extends net.minecraft.world.level.block.entity.BlockEntity> extends Screen {
    private static final Identifier COLOR_TRUE = sprite("redstone_configuration/color_true");
    private static final Identifier COLOR_FALSE = sprite("redstone_configuration/color_false");
    private static final Identifier CHECKBOX = sprite("hud/checkbox");
    protected final T entity;
    protected final int xSize;
    protected final int ySize;
    protected int guiLeft;
    protected int guiTop;
    private final List<ChannelGrid> grids = new ArrayList<>();
    private final List<Checkbox> checkboxes = new ArrayList<>();

    protected RedstoneConfigScreen(T entity, Component title, int xSize, int ySize) {
        super(title);
        this.entity = entity;
        this.xSize = xSize;
        this.ySize = ySize;
    }

    protected static Identifier sprite(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/" + name + ".png");
    }

    @Override
    protected void init() {
        super.init();
        this.guiLeft = (this.width - this.xSize) / 2;
        this.guiTop = (this.height - this.ySize) / 2;
        this.grids.clear();
        this.checkboxes.clear();
    }

    /** {@code GuiButtonCheckbox}: a caixinha de 8 com o nome à direita; o clique manda o contrário (1 ou 0). */
    protected void addCheckbox(int x, int y, Component label, BooleanSupplier state, String key) {
        this.checkboxes.add(new Checkbox(this.guiLeft + x, this.guiTop + y, label, state, key));
    }

    /** Os 16 botões de cor em 4 por 4, de 12 pixels com 14 de passo ({@code buildColorButton}). */
    protected void addChannelGrid(int x, int y, Supplier<DyeColor> current, String key) {
        this.grids.add(new ChannelGrid(this.guiLeft + x, this.guiTop + y, current, key));
    }

    protected void send(String key, int value) {
        ClientPlayNetworking.send(new RedstoneConfigPayload(this.entity.getBlockPos(), key, value));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        List<Component> tooltip = new ArrayList<>();
        for (ChannelGrid grid : this.grids) {
            DyeColor active = grid.current.get();
            for (DyeColor color : DyeColor.values()) {
                int x = grid.x(color), y = grid.y(color);
                boolean on = color == active;
                graphics.blit(GuiPipeline.TEXTURED, on ? COLOR_TRUE : COLOR_FALSE, x, y, 0, 0, 12, 12, 12, 12);
                int rgb = ChannelColors.text(color);
                if (!on) rgb = darkened(rgb);
                graphics.fillGradient(x + 3, y + 3, x + 9, y + 9, 0xFF000000 | rgb, 0xFF000000 | rgb);
                if (mouseX >= x && mouseY >= y && mouseX < x + 12 && mouseY < y + 12) {
                    tooltip.add(Component.translatable("gui.industrialnexus.steelworks.redstone_color"));
                    tooltip.add(Component.translatable("color.minecraft." + color.getName()).withStyle(ChatFormatting.GRAY));
                }
            }
        }
        for (Checkbox box : this.checkboxes) {
            boolean hovered = box.hovered(mouseX, mouseY);
            int color = hovered ? 0xFFF78034 : 0xFFE0E0E0;
            graphics.blit(GuiPipeline.TEXTURED, CHECKBOX, box.x, box.y, 0, 0, 8, 8, 8, 8);
            if (box.state.getAsBoolean()) graphics.centeredText(this.font, "\u2714", box.x + 4, box.y - 2, color);
            graphics.text(this.font, box.label, box.x + 9, box.y + 1, color, false);
        }
        foreground(graphics, mouseX, mouseY, tooltip);
        if (!tooltip.isEmpty()) graphics.setTooltipForNextFrame(this.font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
    }

    /** O que cada tela desenha por cima, e as dicas a mais. */
    protected void foreground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, List<Component> tooltip) {
    }

    /** {@code ClientUtils.getDarkenedTextColour}: cada componente a um terço. */
    private static int darkened(int rgb) {
        int r = (rgb >> 16 & 255) / 3, g = (rgb >> 8 & 255) / 3, b = (rgb & 255) / 3;
        return r << 16 | g << 8 | b;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (event.button() != 0) return false;
        for (Checkbox box : this.checkboxes) {
            if (box.hovered(event.x(), event.y())) {
                playClick();
                send(box.key, box.state.getAsBoolean() ? 0 : 1);
                return true;
            }
        }
        for (ChannelGrid grid : this.grids) {
            for (DyeColor color : DyeColor.values()) {
                int x = grid.x(color), y = grid.y(color);
                if (event.x() >= x && event.y() >= y && event.x() < x + 12 && event.y() < y + 12) {
                    // o botão aceso não se apaga sozinho; os outros se apagam com o clique ({@code isValidClickButton})
                    if (color != grid.current.get()) {
                        playClick();
                        send(grid.key, color.getId());
                    }
                    return true;
                }
            }
        }
        return false;
    }

    protected void playClick() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK));
        }
    }

    /** A tecla do inventário fecha a tela, como nas telas de recipiente. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Checkbox(int x, int y, Component label, BooleanSupplier state, String key) {
        boolean hovered(double mouseX, double mouseY) {
            return mouseX >= this.x && mouseY >= this.y && mouseX < this.x + 8 && mouseY < this.y + 8;
        }
    }

    private record ChannelGrid(int left, int top, Supplier<DyeColor> current, String key) {
        int x(DyeColor color) {
            return this.left + color.getId() % 4 * 14;
        }

        int y(DyeColor color) {
            return this.top + color.getId() / 4 * 14;
        }
    }

    /**
     * {@code GuiSliderIE}: a barra de 8 de altura com as pontas, o meio repetido e o botão de 4; o texto do valor em cima,
     * centrado. Mexido, manda o valor inteiro entre {@code min} e {@code max}.
     */
    protected static class ConfigSlider extends AbstractSliderButton {
        private static final Identifier LEFT = sprite("slider_horizontal/left");
        private static final Identifier CENTER = sprite("slider_horizontal/center");
        private static final Identifier RIGHT = sprite("slider_horizontal/right");
        private static final Identifier BUTTON = sprite("slider_horizontal/slider");
        private final int min;
        private final int max;
        private final IntFunction<Component> label;
        private final IntConsumer handler;

        protected ConfigSlider(int x, int y, int width, int min, int max, int value, IntFunction<Component> label, IntConsumer handler) {
            super(x, y, width, 8, Component.empty(), (value - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.label = label;
            this.handler = handler;
            updateMessage();
        }

        private int intValue() {
            return this.min + (int) Math.round(this.value * (this.max - this.min));
        }

        @Override
        protected void updateMessage() {
            setMessage(this.label.apply(intValue()));
        }

        @Override
        protected void applyValue() {
            this.handler.accept(intValue());
        }

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            int x = getX(), y = getY();
            graphics.blit(GuiPipeline.TEXTURED, LEFT, x, y, 0, 0, 4, this.height, 5, 8, 5, 8);
            graphics.blit(GuiPipeline.TEXTURED, RIGHT, x + this.width - 4, y, 0, 0, 4, this.height, 4, 8, 4, 8);
            for (int i = 0; i < this.width - 8; i += 2) graphics.blit(GuiPipeline.TEXTURED, CENTER, x + 4 + i, y, 0, 0, 2, this.height, 2, 8, 2, 8);
            graphics.blit(GuiPipeline.TEXTURED, BUTTON, x + 2 + (int) (this.value * (this.width - 2)) - 2, y, 0, 0, 4, 8, 4, 6, 4, 6);
            int color = !this.active ? 0xFFA0A0A0 : isHovered() ? 0xFFFFFFA0 : 0xFFE0E0E0;
            graphics.centeredText(net.minecraft.client.Minecraft.getInstance().font, getMessage(), x + this.width / 2, y - 10 + this.height / 2 - 3, color);
        }
    }
}
