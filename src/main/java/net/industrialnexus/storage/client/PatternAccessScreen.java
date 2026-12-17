package net.industrialnexus.storage.client;

import net.industrialnexus.storage.menu.PatternAccessMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A tela do Terminal de Acesso a Padrões: os padrões de todos os provedores numa grade só, uma linha por provedor com
 * o nome da máquina que ele atende em cima. A roda do mouse rola a lista e a busca filtra pelo nome da máquina.
 */
public class PatternAccessScreen extends AbstractContainerScreen<PatternAccessMenu> {
    private static final int TEXT = 0xFF404040;
    private static final int ESCAPE = 256;
    private EditBox search;
    private String query = "";
    private int scroll;

    public PatternAccessScreen(PatternAccessMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PatternAccessMenu.WIDTH, PatternAccessMenu.INVENTORY_Y + 82);
    }

    @Override
    protected void init() {
        super.init();
        this.search = new EditBox(this.font, this.leftPos + 81, this.topPos + 5, 87, 10, Component.translatable("gui.industrialnexus.terminal.search"));
        this.search.setHint(Component.translatable("gui.industrialnexus.terminal.search").withStyle(ChatFormatting.DARK_GRAY));
        this.search.setMaxLength(40);
        this.search.setValue(this.query);
        this.search.setResponder(value -> {
            this.query = value.toLowerCase(Locale.ROOT).trim();
            this.scroll = 0;
        });
        addRenderableWidget(this.search);
    }

    private Component name(int provider) {
        return BuiltInRegistries.BLOCK.byId(this.menu.served(provider)).getName();
    }

    /** Os provedores que passam na busca, na ordem da rede. */
    private List<Integer> matches() {
        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < this.menu.count(); i++) {
            if (this.query.isEmpty() || name(i).getString().toLowerCase(Locale.ROOT).contains(this.query)) found.add(i);
        }
        return found;
    }

    /** Põe em cada linha o provedor que a rolagem e a busca escolheram, e avisa o servidor do que mudou. */
    private void arrange() {
        List<Integer> found = matches();
        this.scroll = Math.clamp(this.scroll, 0, Math.max(0, found.size() - PatternAccessMenu.ROWS));
        for (int row = 0; row < PatternAccessMenu.ROWS; row++) {
            int index = this.scroll + row < found.size() ? found.get(this.scroll + row) : -1;
            if (this.menu.shown(row) == index) continue;
            this.menu.assign(row, index);
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, PatternAccessMenu.button(row, index));
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        arrange();
        super.extractRenderState(graphics);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int x = this.leftPos, y = this.topPos;
        TerminalScreen.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        for (int row = 0; row < PatternAccessMenu.ROWS; row++) {
            if (this.menu.shown(row) < 0) continue;
            for (int column = 0; column < PatternAccessMenu.COLUMNS; column++) {
                TerminalScreen.slot(graphics, x + 7 + column * 18, y + PatternAccessMenu.GRID_Y + 10 + row * PatternAccessMenu.ROW_HEIGHT);
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) TerminalScreen.slot(graphics, x + 7 + column * 18, y + PatternAccessMenu.INVENTORY_Y - 1 + row * 18);
        }
        for (int column = 0; column < 9; column++) TerminalScreen.slot(graphics, x + 7 + column * 18, y + PatternAccessMenu.INVENTORY_Y + 57);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, Component.translatable("gui.industrialnexus.pattern_access.title"), 8, 7, TEXT, false);
        boolean any = false;
        for (int row = 0; row < PatternAccessMenu.ROWS; row++) {
            int provider = this.menu.shown(row);
            if (provider < 0) continue;
            any = true;
            graphics.text(this.font, name(provider), 8, PatternAccessMenu.GRID_Y + 1 + row * PatternAccessMenu.ROW_HEIGHT, TEXT, false);
        }
        if (!any) graphics.text(this.font, Component.translatable("gui.industrialnexus.pattern_access.none"), 8, PatternAccessMenu.GRID_Y + 12, 0xFF5A5A6A, false);
        int total = matches().size();
        if (total > PatternAccessMenu.ROWS) {
            Component page = Component.literal((this.scroll + 1) + "-" + Math.min(total, this.scroll + PatternAccessMenu.ROWS) + " / " + total);
            graphics.text(this.font, page, PatternAccessMenu.WIDTH - 8 - this.font.width(page), PatternAccessMenu.INVENTORY_Y - 11, 0xFF5A5A6A, false);
        }
        graphics.text(this.font, this.playerInventoryTitle, 8, PatternAccessMenu.INVENTORY_Y - 11, TEXT, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) this.scroll = Math.max(0, this.scroll - (int) Math.signum(scrollY));
        return true;
    }

    /** Com a busca em foco, as teclas são texto: a tecla do inventário não fecha a tela. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.search != null && this.search.isFocused() && event.key() != ESCAPE) {
            this.search.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }
}
