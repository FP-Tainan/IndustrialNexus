package net.industrialnexus.steelworks.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity.Config;
import net.industrialnexus.steelworks.logic.MachineInterface;
import net.industrialnexus.steelworks.network.RedstoneConfigPayload;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * Tela da interface de máquina ({@code MachineInterfaceScreen}): uma linha por condição, com o botão de apagar, a cor em
 * que ela sai e duas caixas de escolha, a da verificação e a da condição ({@code GuiSelectBox}). A largura segue o
 * texto mais comprido; seis linhas por vez, com as setas à direita. Embaixo, "Adicionar" e a cor que vai à máquina.
 * Sem máquina válida, só o aviso.
 */
public class MachineInterfaceScreen extends Screen {
    private static final Identifier TEXTURE = Steelworks.id("textures/gui/steelworks/machine_interface.png");
    private static final Identifier COLOR_BUTTON = sprite("color_button"), ADD_BUTTON = sprite("add_button"), SELECT_BOX = sprite("select_box"),
            SELECT_BUTTON = sprite("select_button"), UP = sprite("up"), UP_HOVERED = sprite("up_hovered"), DOWN = sprite("down"),
            DOWN_HOVERED = sprite("down_hovered"), DELETE = sprite("delete"), DELETE_HOVERED = sprite("delete_hovered");
    private static final int WIDTH_LEFT = 23, WIDTH_MIDDLE = 16, WIDTH_RIGHT = 41, WIDTH_SLOT = 28;
    private static final int ROW_HEIGHT = 24, MAX_ROWS = 6, BOX_HEIGHT = 16, BOX_BUTTON = 10;
    private static final int TEXT = 0xFFE0E0E0, TEXT_HOVERED = 0xFFF78034, BOX_TEXT = 0xFF555555;

    private final MachineInterfaceBlockEntity entity;
    private final int ySize = 186;
    private int xSize = 144;
    private int guiLeft, guiTop;
    private @Nullable List<MachineInterface.Check> checks;
    private final List<Config> configs = new ArrayList<>();
    private DyeColor inputColor;
    private int scroll;
    private int checkWidth, optionWidth;
    /** A caixa aberta: a linha e qual das duas (0 a verificação, 1 a condição), ou nenhuma. */
    private int openRow = -1, openBox = -1;

    public MachineInterfaceScreen(MachineInterfaceBlockEntity entity, Component title) {
        super(title);
        this.entity = entity;
        this.inputColor = entity.inputColor();
    }

    private static Identifier sprite(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/machine_interface/" + name + ".png");
    }

    @Override
    protected void init() {
        super.init();
        this.xSize = 144;
        this.guiLeft = (this.width - this.xSize) / 2;
        this.guiTop = (this.height - this.ySize) / 2;
        List<MachineInterface.Check> available = this.entity.checks();
        this.checks = available.isEmpty() ? null : available;
        if (this.checks == null) return;
        int longestCheck = 0, longestOption = 0;
        for (MachineInterface.Check check : this.checks) {
            longestCheck = Math.max(longestCheck, this.font.width(check.displayName()));
            for (MachineInterface.Option option : check.options()) longestOption = Math.max(longestOption, this.font.width(option.displayName()));
        }
        this.checkWidth = 20 + longestCheck;
        this.optionWidth = 20 + longestOption;
        this.configs.clear();
        this.configs.addAll(this.entity.configurations());
        int rowWidth = 16 + 4 + 16 + 4 + this.checkWidth + 4 + this.optionWidth;
        int middle = (int) Math.ceil((rowWidth - WIDTH_SLOT) / 16.0F);
        this.xSize = WIDTH_LEFT + WIDTH_MIDDLE * middle + WIDTH_RIGHT;
        this.guiLeft = (this.width - this.xSize) / 2;
    }

    /** A borda esquerda da tela (a largura segue os textos); as provas do cliente clicam a partir dela. */
    public int guiLeft() {
        return this.guiLeft;
    }

    // ── posições ────────────────────────────────────────────────────────────────────────

    private int rowX() {
        return this.guiLeft + 10;
    }

    private int rowY(int row) {
        return this.guiTop + 10 + (row - this.scroll) * ROW_HEIGHT;
    }

    private boolean rowVisible(int row) {
        return row >= this.scroll && row < this.scroll + MAX_ROWS && row < this.configs.size();
    }

    private int colorX() {
        return rowX() + 16 + 4;
    }

    private int checkX() {
        return colorX() + 16 + 4;
    }

    private int optionX() {
        return checkX() + this.checkWidth + 4;
    }

    private int boxX(int box) {
        return box == 0 ? checkX() : optionX();
    }

    private int boxWidth(int box) {
        return box == 0 ? this.checkWidth : this.optionWidth;
    }

    private List<Component> boxEntries(int row, int box) {
        List<Component> entries = new ArrayList<>();
        if (this.checks == null) return entries;
        if (box == 0) {
            for (MachineInterface.Check check : this.checks) entries.add(check.displayName());
        } else {
            for (MachineInterface.Option option : check(row).options()) entries.add(option.displayName());
        }
        return entries;
    }

    private MachineInterface.Check check(int row) {
        List<MachineInterface.Check> list = this.checks == null ? List.of() : this.checks;
        int index = this.configs.get(row).check();
        return list.get(index >= 0 && index < list.size() ? index : 0);
    }

    private int selected(int row, int box) {
        Config config = this.configs.get(row);
        return box == 0 ? config.check() : config.option();
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
    }

    // ── desenho ────────────────────────────────────────────────────────────────────────

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        List<Component> tooltip = new ArrayList<>();
        if (this.checks == null) {
            int y = this.guiTop + (this.ySize - 74) / 2;
            graphics.blit(GuiPipeline.TEXTURED, TEXTURE, this.guiLeft, y, 112, 80, this.xSize, 106, 256, 256);
            List<FormattedCharSequence> lines = this.font.split(Component.translatable("gui.industrialnexus.steelworks.machine_interface.not_connected"), 122);
            for (int i = 0; i < lines.size(); i++) graphics.text(this.font, lines.get(i), this.guiLeft + 12, y + 14 + i * 9, BOX_TEXT, false);
            return;
        }
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, this.guiLeft, this.guiTop, 0, 0, WIDTH_LEFT, this.ySize, 256, 256);
        int offset = WIDTH_LEFT;
        for (; offset < this.xSize - WIDTH_RIGHT; offset += WIDTH_MIDDLE) {
            graphics.blit(GuiPipeline.TEXTURED, TEXTURE, this.guiLeft + offset, this.guiTop, 25, 0, WIDTH_MIDDLE, this.ySize, 256, 256);
        }
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, this.guiLeft + offset, this.guiTop, 43, 0, WIDTH_RIGHT, this.ySize, 256, 256);
        boolean boxOpen = this.openRow >= 0;
        for (int row = 0; row < this.configs.size(); row++) {
            if (!rowVisible(row)) continue;
            int y = rowY(row);
            boolean deleteHovered = !boxOpen && inside(mouseX, mouseY, rowX(), y, 16, 16);
            sprite(graphics, deleteHovered ? DELETE_HOVERED : DELETE, rowX(), y, 16, 16);
            if (deleteHovered) tooltip.add(Component.translatable("gui.industrialnexus.steelworks.machine_interface.remove"));
            DyeColor color = this.configs.get(row).color();
            colorButton(graphics, colorX(), y, color);
            if (!boxOpen && inside(mouseX, mouseY, colorX(), y, 16, 16)) colorTooltip(tooltip, color);
            for (int box = 0; box < 2; box++) {
                if (row == this.openRow && box == this.openBox) continue;
                drawClosedBox(graphics, row, box, !boxOpen && inside(mouseX, mouseY, boxX(box), y, boxWidth(box), BOX_HEIGHT));
            }
        }
        boolean addHovered = !boxOpen && inside(mouseX, mouseY, this.guiLeft + 6, this.guiTop + 162, 72, 18);
        sprite(graphics, ADD_BUTTON, this.guiLeft + 6, this.guiTop + 162, 72, 18);
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.machine_interface.add"), this.guiLeft + 6 + 36,
                this.guiTop + 162 + 5, addHovered ? TEXT_HOVERED : TEXT);
        int inputX = this.guiLeft + this.xSize - 40, inputY = this.guiTop + 163;
        colorButton(graphics, inputX, inputY, this.inputColor);
        if (!boxOpen && inside(mouseX, mouseY, inputX, inputY, 16, 16)) colorTooltip(tooltip, this.inputColor);
        Component label = Component.translatable("gui.industrialnexus.steelworks.machine_interface.input_color");
        graphics.text(this.font, label, this.guiLeft + this.xSize - 48 - this.font.width(label), this.guiTop + 167, TEXT, false);
        int arrowX = this.guiLeft + this.xSize - 20;
        sprite(graphics, !boxOpen && inside(mouseX, mouseY, arrowX, this.guiTop + 12, 16, 12) ? UP_HOVERED : UP, arrowX, this.guiTop + 12, 16, 12);
        sprite(graphics, !boxOpen && inside(mouseX, mouseY, arrowX, this.guiTop + 147, 16, 12) ? DOWN_HOVERED : DOWN, arrowX, this.guiTop + 147, 16, 12);
        // a caixa aberta por cima de tudo
        if (boxOpen && this.openRow < this.configs.size()) drawOpenBox(graphics, this.openRow, this.openBox, mouseX, mouseY);
        if (!tooltip.isEmpty()) graphics.setTooltipForNextFrame(this.font, tooltip, Optional.empty(), mouseX, mouseY);
    }

    private void drawClosedBox(GuiGraphicsExtractor graphics, int row, int box, boolean hovered) {
        int x = boxX(box), y = rowY(row), w = boxWidth(box);
        sprite(graphics, SELECT_BUTTON, x + w - BOX_BUTTON, y, BOX_BUTTON, BOX_HEIGHT);
        nineSlice(graphics, x, y, w - BOX_BUTTON, BOX_HEIGHT);
        List<Component> entries = boxEntries(row, box);
        int selected = selected(row, box);
        if (selected >= 0 && selected < entries.size()) {
            graphics.text(this.font, entries.get(selected), x + 4, y + 8 - 9 / 2, hovered ? TEXT_HOVERED : BOX_TEXT, false);
        }
    }

    private void drawOpenBox(GuiGraphicsExtractor graphics, int row, int box, int mouseX, int mouseY) {
        int x = boxX(box), y = rowY(row), w = boxWidth(box);
        List<Component> entries = boxEntries(row, box);
        sprite(graphics, SELECT_BUTTON, x + w - BOX_BUTTON, y, BOX_BUTTON, BOX_HEIGHT);
        nineSlice(graphics, x, y, w - BOX_BUTTON, 9 * entries.size() + 8 + 2);
        int highlighted = highlighted(row, box, mouseX, mouseY);
        for (int j = 0; j < entries.size(); j++) {
            graphics.text(this.font, entries.get(j), x + 4, y + 8 + j * 9, j == highlighted ? TEXT_HOVERED : BOX_TEXT, false);
        }
    }

    /** {@code getHighlightedIndex}: a linha sob o mouse, se não estiver no botão da direita. */
    private int highlighted(int row, int box, double mouseX, double mouseY) {
        int x = boxX(box), y = rowY(row), w = boxWidth(box);
        int count = boxEntries(row, box).size();
        if (!inside(mouseX, mouseY, x, y, w, BOX_HEIGHT + 9 * count) || mouseX > x + (w - BOX_BUTTON)) return -1;
        int index = (int) ((mouseY - y - 8.0) / 9.0);
        return mouseY - y - 8.0 >= 0 && index < count ? index : -1;
    }

    /** {@code GuiButtonDyeColor}: o botão e a cor por dentro. */
    private static void colorButton(GuiGraphicsExtractor graphics, int x, int y, DyeColor color) {
        sprite(graphics, COLOR_BUTTON, x, y, 16, 16);
        graphics.fill(x + 2, y + 2, x + 14, y + 14, 0xFF000000 | ChannelColors.diffuse(color));
    }

    private static void colorTooltip(List<Component> tooltip, DyeColor color) {
        tooltip.add(Component.translatable("gui.industrialnexus.steelworks.redstone_color"));
        tooltip.add(Component.translatable("color.minecraft." + color.getName()).withStyle(ChatFormatting.GRAY));
    }

    private static void sprite(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int w, int h) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, w, h, w, h);
    }

    /** A caixa de escolha em nove pedaços ({@code select_box}, 14×16 com borda de 5). */
    private static void nineSlice(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        int b = 5, tw = 14, th = 16, iw = tw - 2 * b, ih = th - 2 * b;
        int cw = Math.max(0, w - 2 * b), ch = Math.max(0, h - 2 * b);
        piece(graphics, x, y, b, b, 0, 0, b, b);
        piece(graphics, x + b + cw, y, b, b, tw - b, 0, b, b);
        piece(graphics, x, y + b + ch, b, b, 0, th - b, b, b);
        piece(graphics, x + b + cw, y + b + ch, b, b, tw - b, th - b, b, b);
        piece(graphics, x + b, y, cw, b, b, 0, iw, b);
        piece(graphics, x + b, y + b + ch, cw, b, b, th - b, iw, b);
        piece(graphics, x, y + b, b, ch, 0, b, b, ih);
        piece(graphics, x + b + cw, y + b, b, ch, tw - b, b, b, ih);
        piece(graphics, x + b, y + b, cw, ch, b, b, iw, ih);
    }

    private static void piece(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int u, int v, int uw, int vh) {
        if (w <= 0 || h <= 0) return;
        graphics.blit(GuiPipeline.TEXTURED, SELECT_BOX, x, y, u, v, w, h, uw, vh, 14, 16);
    }

    // ── cliques ────────────────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (event.button() != 0 || this.checks == null) return false;
        double mouseX = event.x(), mouseY = event.y();
        if (this.openRow >= 0) {
            // a caixa aberta fica com o clique: escolhe a linha sob o mouse e fecha
            if (this.openRow < this.configs.size()) {
                int choice = highlighted(this.openRow, this.openBox, mouseX, mouseY);
                if (choice >= 0) {
                    Config config = this.configs.get(this.openRow);
                    send(this.openRow, this.openBox == 0 ? config.withCheck(choice) : config.withOption(choice));
                }
            }
            this.openRow = this.openBox = -1;
            click();
            return true;
        }
        for (int row = 0; row < this.configs.size(); row++) {
            if (!rowVisible(row)) continue;
            int y = rowY(row);
            if (inside(mouseX, mouseY, rowX(), y, 16, 16)) {
                click();
                this.configs.remove(row);
                ClientPlayNetworking.send(new RedstoneConfigPayload(this.entity.getBlockPos(), "delete_" + row, 0));
                this.scroll = Math.max(0, Math.min(this.scroll, this.configs.size() - 1));
                return true;
            }
            if (inside(mouseX, mouseY, colorX(), y, 16, 16)) {
                click();
                Config config = this.configs.get(row);
                send(row, config.withColor(DyeColor.byId((config.color().getId() + 1) % 16)));
                return true;
            }
            for (int box = 0; box < 2; box++) {
                if (inside(mouseX, mouseY, boxX(box), y, boxWidth(box), BOX_HEIGHT)) {
                    click();
                    this.openRow = row;
                    this.openBox = box;
                    return true;
                }
            }
        }
        if (inside(mouseX, mouseY, this.guiLeft + 6, this.guiTop + 162, 72, 18) && this.configs.size() < MachineInterfaceBlockEntity.MAX_CONFIGURATIONS) {
            click();
            int index = this.configs.size();
            this.configs.add(new Config(0, 0, DyeColor.WHITE));
            send(index, this.configs.get(index));
            // {@code scrollTo}: rola até a linha nova aparecer
            while (index >= this.scroll + MAX_ROWS) this.scroll++;
            return true;
        }
        if (inside(mouseX, mouseY, this.guiLeft + this.xSize - 40, this.guiTop + 163, 16, 16)) {
            click();
            this.inputColor = DyeColor.byId((this.inputColor.getId() + 1) % 16);
            ClientPlayNetworking.send(new RedstoneConfigPayload(this.entity.getBlockPos(), "input_color", this.inputColor.getId()));
            return true;
        }
        int arrowX = this.guiLeft + this.xSize - 20;
        if (inside(mouseX, mouseY, arrowX, this.guiTop + 12, 16, 12)) {
            click();
            if (this.scroll > 0) this.scroll--;
            return true;
        }
        if (inside(mouseX, mouseY, arrowX, this.guiTop + 147, 16, 12)) {
            click();
            if (this.scroll + 1 < this.configs.size()) this.scroll++;
            return true;
        }
        return false;
    }

    private void send(int row, Config config) {
        this.configs.set(row, config);
        ClientPlayNetworking.send(new RedstoneConfigPayload(this.entity.getBlockPos(), "config_" + row, config.encode()));
    }

    private void click() {
        if (this.minecraft != null) this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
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
}
