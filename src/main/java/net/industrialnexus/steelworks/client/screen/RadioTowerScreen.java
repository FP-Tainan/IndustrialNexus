package net.industrialnexus.steelworks.client.screen;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity;
import net.industrialnexus.steelworks.menu.RadioTowerMenu;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

/**
 * Tela da torre de rádio ({@code RadioTowerScreen} do IE, 240×150): a régua da frequência (128 a 384 kHz, clicar,
 * arrastar ou rolar), os 16 botões coloridos das frequências salvas (clique salva a atual, Shift + clique carrega), a
 * energia, e embaixo à direita os pontos das torres que ela ouve e o alcance em metros.
 */
public class RadioTowerScreen extends SWScreen<RadioTowerMenu> {
    private static final Identifier TEXTURE = Steelworks.id("textures/gui/steelworks/radio_tower.png");
    private static final Identifier SAVE = sprite("save"), SAVE_HOVERED = sprite("save_hovered"), SAVE_COLOR = sprite("save_color");
    private static final int SLIDER_X = 8, SLIDER_Y = 8, SLIDER_W = 204, SLIDER_H = 48, SLIDER_INNER = 12;
    private static final int ENERGY_X = 221, ENERGY_Y = 10, ENERGY_W = 7, ENERGY_H = 46;
    private static final int MAP_X = 202, MAP_Y = 96, MAP_RADIUS = 25;
    private static final int CAPACITY = (int) (RadioTowerBlockEntity.CAPACITY / Voltages.energy(1));
    private static final int WHITE = 0xFFFFFFFF, LABEL = 0xFF2D1A00;

    private boolean sliderFocused, dragging;

    public RadioTowerScreen(RadioTowerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "radio_tower", 240, 150);
    }

    private static Identifier sprite(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/radio_tower/" + name + ".png");
    }

    // ── régua ─────────────────────────────────────────────────────────────────────────────

    private int innerX() {
        return this.leftPos + SLIDER_X + SLIDER_INNER;
    }

    private static int innerWidth() {
        return SLIDER_W - 2 * SLIDER_INNER;
    }

    private int mouseToValue(double mouseX) {
        double relative = (mouseX - innerX()) / innerWidth();
        return (int) Math.round(RadioTowerBlockEntity.FREQUENCY_MIN + relative * (RadioTowerBlockEntity.FREQUENCY_MAX - RadioTowerBlockEntity.FREQUENCY_MIN));
    }

    private static int valueToOffset(int value) {
        return (int) Math.round((double) (value - RadioTowerBlockEntity.FREQUENCY_MIN)
                / (RadioTowerBlockEntity.FREQUENCY_MAX - RadioTowerBlockEntity.FREQUENCY_MIN) * innerWidth());
    }

    private boolean overSlider(double mouseX, double mouseY) {
        return isHovering(SLIDER_X, SLIDER_Y, SLIDER_W, SLIDER_H, mouseX, mouseY);
    }

    private void setFrequency(int value) {
        value = Math.clamp(value, RadioTowerBlockEntity.FREQUENCY_MIN, RadioTowerBlockEntity.FREQUENCY_MAX);
        this.menu.setFrequency(value);
        sendButton(value);
    }

    private void sendButton(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
    }

    private int saveX(int color) {
        return 12 + color % 8 * 20;
    }

    private int saveY(int color) {
        return 78 + color / 8 * 22;
    }

    // ── desenho ───────────────────────────────────────────────────────────────────────────

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        // o fundo comum vai até 176; a torre tem 240 de largura
        blit(graphics, TEXTURE, 176, 0, 176, 0, 64, this.imageHeight, 256, 256);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        // o alcance e os pontos das outras torres ({@code drawContainerBackgroundPre})
        String meters = NumberFormat.getIntegerInstance(locale()).format(this.menu.range() * 16L);
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.radio_tower.range_m", meters),
                this.leftPos + 202, this.topPos + 130, WHITE);
        int centerX = this.leftPos + MAP_X, centerY = this.topPos + MAP_Y;
        for (Vec3 pos : this.menu.nearby()) {
            // como no IE, x para o lado e a altura para cima
            int x = centerX + (int) Math.ceil(pos.x * MAP_RADIUS), y = centerY + (int) Math.ceil(pos.y * MAP_RADIUS);
            graphics.fill(x, y, x + 1, y + 1, WHITE);
        }
        drawSlider(graphics, mouseX, mouseY);
        List<Component> tooltip = new ArrayList<>();
        for (DyeColor color : DyeColor.values()) {
            int x = this.leftPos + saveX(color.getId()), y = this.topPos + saveY(color.getId());
            boolean hovered = mouseX >= x && mouseY >= y && mouseX < x + 17 && mouseY < y + 17;
            graphics.blit(GuiPipeline.TEXTURED, hovered ? SAVE_HOVERED : SAVE, x, y, 0, 0, 17, 17, 17, 17);
            graphics.blit(GuiPipeline.TEXTURED, SAVE_COLOR, x, y, 0, 0, 17, 17, 18, 18, 18, 18, 0xFF000000 | ChannelColors.diffuse(color));
            if (hovered) {
                tooltip.add(Component.translatable("color.minecraft." + color.getName()));
                tooltip.add(Component.translatable("gui.industrialnexus.steelworks.radio_tower.khz", this.menu.saved(color.getId())).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("gui.industrialnexus.steelworks.radio_tower.save").withStyle(ChatFormatting.DARK_GRAY));
                tooltip.add(Component.translatable("gui.industrialnexus.steelworks.radio_tower.load").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        int energy = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - energy, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip.add(Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY));
        } else if (isHovering(78, 40, 64, 16, mouseX, mouseY)) {
            tooltip.add(Component.translatable("gui.industrialnexus.steelworks.radio_tower.frequency"));
        } else if (isHovering(175, 126, 55, 16, mouseX, mouseY)) {
            tooltip.add(Component.translatable("gui.industrialnexus.steelworks.radio_tower.range"));
        }
        if (!tooltip.isEmpty()) graphics.setComponentTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
    }

    /** {@code FrequencySlider.renderWidget}: a faixa, o realce, o cursor, as marcas de 64 em 64 e o valor. */
    private void drawSlider(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.leftPos + SLIDER_X, y = this.topPos + SLIDER_Y;
        boolean highlighted = overSlider(mouseX, mouseY) || this.sliderFocused;
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, x, y, 0, 150, SLIDER_W, SLIDER_H, 256, 256);
        if (highlighted) graphics.blit(GuiPipeline.TEXTURED, TEXTURE, x, y, 0, 150 + SLIDER_H, SLIDER_W, 32, 256, 256);
        int value = this.menu.frequency();
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, innerX() + valueToOffset(value) - 1, y + 19, highlighted ? 243 : 240, 0, 3, 6, 256, 256);
        for (int step = RadioTowerBlockEntity.FREQUENCY_MIN; step <= RadioTowerBlockEntity.FREQUENCY_MAX; step += 64) {
            int offset = valueToOffset(step);
            graphics.centeredText(this.font, Component.literal(Integer.toString(step)), innerX() + offset, y + 4, WHITE);
            graphics.fill(innerX() + offset, y + 13, innerX() + offset + 1, y + 17, WHITE);
        }
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.radio_tower.khz", value), x + 100, y + 34, WHITE);
    }

    /** Só o título das frequências salvas, como no IE (sem o nome da torre). */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.radio_tower.saved_frequencies"), 14, 61, LABEL, false);
    }

    private Locale locale() {
        String code = this.minecraft != null ? this.minecraft.getLanguageManager().getSelected() : "en_us";
        return Locale.forLanguageTag(code.replace('_', '-'));
    }

    // ── mouse ─────────────────────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mouseX = event.x(), mouseY = event.y();
            if (overSlider(mouseX, mouseY)) {
                this.sliderFocused = true;
                this.dragging = true;
                setFrequency(mouseToValue(mouseX));
                return true;
            }
            this.sliderFocused = false;
            for (DyeColor color : DyeColor.values()) {
                int x = this.leftPos + saveX(color.getId()), y = this.topPos + saveY(color.getId());
                if (mouseX >= x && mouseY >= y && mouseX < x + 17 && mouseY < y + 17) {
                    click();
                    if (event.hasShiftDown()) {
                        setFrequency(this.menu.saved(color.getId()));
                    } else {
                        this.menu.setSaved(color.getId(), this.menu.frequency());
                        sendButton(RadioTowerBlockEntity.SAVE_BUTTON + color.getId());
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.dragging && event.button() == 0) {
            setFrequency(mouseToValue(event.x()));
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (overSlider(mouseX, mouseY) && scrollY != 0.0) {
            setFrequency(this.menu.frequency() + (scrollY > 0.0 ? 1 : -1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void click() {
        if (this.minecraft != null) this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
    }
}
