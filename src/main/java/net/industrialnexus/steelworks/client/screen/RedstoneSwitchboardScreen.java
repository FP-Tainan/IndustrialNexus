package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity.Setting;
import net.industrialnexus.steelworks.network.RedstoneConfigPayload;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Tela do quadro de interruptores ({@code RedstoneSwitchboardScreen} do IE): as 16 tomadas de entrada em cima, as 16 de
 * saída embaixo e, sob elas, o botão de inverter de cada saída. Clica-se numa entrada e depois numa saída para ligar as
 * duas com um cabo; clicar numa saída ligada tira o cabo e o deixa na mão, preso à entrada.
 */
public class RedstoneSwitchboardScreen extends Screen {
    private static final Identifier TEXTURE = Steelworks.id("textures/gui/steelworks/switchboard.png");
    private static final Identifier IDENT = sprite("switchboard/ident");
    private static final Identifier INVERT = sprite("switchboard/invert");
    private static final Identifier EMPTY = sprite("switchboard/empty");
    private static final Identifier PLUG = sprite("switchboard/plug");
    /** {@code DyeColor.GRAY.getTextColor()}. */
    private static final int GRAY = 0xFF808080;
    private static final int X_SIZE = 240;
    private static final int Y_SIZE = 138;
    private final RedstoneSwitchboardBlockEntity entity;
    private final boolean[] inverterStates = new boolean[16];
    private @Nullable DyeColor clickedInput;
    private int guiLeft;
    private int guiTop;

    public RedstoneSwitchboardScreen(RedstoneSwitchboardBlockEntity entity, Component title) {
        super(title);
        this.entity = entity;
    }

    private static Identifier sprite(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/" + name + ".png");
    }

    @Override
    protected void init() {
        super.init();
        this.guiLeft = (this.width - X_SIZE) / 2;
        this.guiTop = (this.height - Y_SIZE) / 2;
        Arrays.fill(this.inverterStates, false);
        for (Setting setting : this.entity.settings()) this.inverterStates[setting.output().getId()] = setting.invert();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        int left = this.guiLeft, top = this.guiTop;
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, left, top, 0, 0, X_SIZE, Y_SIZE, 256, 256);
        if (this.clickedInput != null) {
            graphics.blit(GuiPipeline.TEXTURED, PLUG, left + 7 + this.clickedInput.getId() * 14, top + 31, 0, 0, 16, 16, 16, 16);
            cable(graphics, inputX(this.clickedInput), top + 42, mouseX, mouseY, this.clickedInput);
        }
        for (int i = 0; i < 16; i++) {
            int x = left + 9 + i * 14;
            graphics.blit(GuiPipeline.TEXTURED, this.inverterStates[i] ? INVERT : IDENT, x, top + 105, 0, 0, 12, 11, 12, 11);
            graphics.blit(GuiPipeline.TEXTURED, EMPTY, x, top + 30, 0, 0, 12, 12, 12, 12);
            graphics.blit(GuiPipeline.TEXTURED, EMPTY, x, top + 86, 0, 0, 12, 12, 12, 12);
        }
        for (Setting setting : this.entity.settings()) {
            graphics.blit(GuiPipeline.TEXTURED, PLUG, left + 7 + setting.input().getId() * 14, top + 31, 0, 0, 16, 16, 16, 16);
            graphics.blit(GuiPipeline.TEXTURED, PLUG, left + 7 + setting.output().getId() * 14, top + 87, 0, 0, 16, 16, 16, 16);
            cable(graphics, inputX(setting.input()), top + 42, inputX(setting.output()), top + 100, setting.input());
        }
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.io.input"), left + 8, top + 4, GRAY);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.io.output"), left + 8, top + 74, GRAY);
        List<Component> tooltip = new ArrayList<>();
        if (mouseX > left + 8 && mouseX < left + 232 && (mouseY > top + 14 && mouseY < top + 48 || mouseY > top + 84 && mouseY < top + 132)) {
            DyeColor color = DyeColor.byId((mouseX - left - 8) / 14);
            boolean output = mouseY > top + 48;
            tooltip.add(Component.translatable("gui.industrialnexus.steelworks.redstone_color_" + (output ? "output" : "input")).append(" ")
                    .append(Component.translatable("color.minecraft." + color.getName())).withStyle(ChatFormatting.GRAY));
            if (output) {
                tooltip.add(Component.translatable("chat.industrialnexus.info.rsSignal." + (this.inverterStates[color.getId()] ? "invertedOn" : "invertedOff"))
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        if (!tooltip.isEmpty()) graphics.setTooltipForNextFrame(this.font, tooltip, Optional.empty(), mouseX, mouseY);
    }

    /** O meio da tomada do canal ({@code 17.5 + id * 14}). */
    private float inputX(DyeColor color) {
        return this.guiLeft + 17.5F + color.getId() * 14;
    }

    /**
     * {@code CableQuad}: uma faixa de 5 de largura entre os dois pontos, na cor de fogos do canal de entrada. Aqui, um
     * retângulo girado na pose da tela.
     */
    private static void cable(GuiGraphicsExtractor graphics, float fromX, float fromY, float toX, float toY, DyeColor color) {
        float dx = toX - fromX, dy = toY - fromY;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.5F) return;
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(fromX, fromY);
        pose.rotate((float) Math.atan2(dy, dx));
        pose.scale(0.5F, 0.5F);
        graphics.fill(0, -5, Math.round(length * 2), 5, 0xFF000000 | ChannelColors.firework(color));
        pose.popMatrix();
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int i = 0; i < 16; i++) {
                int x = this.guiLeft + 9 + i * 14;
                DyeColor color = DyeColor.byId(i);
                if (inside(event.x(), event.y(), x, this.guiTop + 105, 12, 11)) {
                    playClick();
                    this.inverterStates[i] = !this.inverterStates[i];
                    for (Setting setting : List.copyOf(this.entity.settings())) {
                        if (setting.output() == color) addSetting(new Setting(setting.input(), this.inverterStates[i], color));
                    }
                    return true;
                }
                if (inside(event.x(), event.y(), x, this.guiTop + 30, 12, 12)) {
                    playClick();
                    this.clickedInput = color;
                    return true;
                }
                if (inside(event.x(), event.y(), x, this.guiTop + 86, 12, 12)) {
                    playClick();
                    if (this.clickedInput != null) {
                        addSetting(new Setting(this.clickedInput, this.inverterStates[i], color));
                        this.clickedInput = null;
                    } else removeSetting(color);
                    return true;
                }
            }
        }
        if (super.mouseClicked(event, doubleClick)) return true;
        if (this.clickedInput != null) {
            this.clickedInput = null;
            return true;
        }
        return false;
    }

    private void addSetting(Setting setting) {
        this.entity.addSetting(setting);
        ClientPlayNetworking.send(new RedstoneConfigPayload(this.entity.getBlockPos(), "addSetting", setting.encode()));
    }

    /** Tira o cabo da saída e o deixa na mão, preso à entrada de onde vinha. */
    private void removeSetting(DyeColor output) {
        for (Setting setting : this.entity.settings()) {
            if (setting.output() == output) this.clickedInput = setting.input();
        }
        this.entity.removeSetting(output);
        ClientPlayNetworking.send(new RedstoneConfigPayload(this.entity.getBlockPos(), "removeSetting", output.getId()));
    }

    private void playClick() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK));
        }
    }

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
}
