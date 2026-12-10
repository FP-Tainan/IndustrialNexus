package net.industrialnexus.nexus.client;

import net.industrialnexus.nexus.GuideContents;
import net.industrialnexus.nexus.GuideContents.Part;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * O livro-guia do Industrial Nexus: seis abas no alto (Bem-vindo, Energia, Nuclear, Core, Build e
 * Following), capítulos à esquerda e páginas à direita. As abas e os capítulos estão em
 * {@link GuideContents}. Cada página de tradução que não cabe no papel continua na página seguinte da
 * tela, então o texto nunca passa da borda.
 */
public class GuideBookScreen extends Screen {
    private static final int WIDTH = 296;
    private static final int HEIGHT = 180;
    private static final int LIST_WIDTH = 104;
    private static final int ROW = 11;
    private static final int TAB_HEIGHT = 14;
    private static final int TEXT_TOP = 42;
    private static final int PAPER = 0xFFEFE6CF;
    private static final int INK = 0xFF3A2E1F;

    /** A aba aberta da última vez fica aberta enquanto o jogo roda. */
    private static int lastPart;

    private int part = lastPart;
    private int chapter;
    private int page;
    private int scroll;
    private int left;
    private int top;
    /** O capítulo aberto já quebrado em linhas, uma lista por página da tela. */
    private List<List<FormattedCharSequence>> pages = List.of();

    public GuideBookScreen() {
        super(Component.translatableWithFallback("gui.industrialnexus.guide.title", "Industrial Nexus"));
    }

    private Part current() {
        return GuideContents.PARTS[this.part];
    }

    private String key(int chapter, String suffix) {
        return "guide.industrialnexus." + current().key() + "." + current().chapters()[chapter][0] + "." + suffix;
    }

    private ItemStack icon(int chapter) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse(current().chapters()[chapter][1])).orElse(Items.BOOK));
    }

    private static int textWidth() {
        return WIDTH - LIST_WIDTH - 22;
    }

    private static int linesPerPage() {
        return (HEIGHT - 28 - TEXT_TOP) / 9;
    }

    private static int visibleRows() {
        return (HEIGHT - 26) / ROW;
    }

    /** Quebra as páginas do capítulo em linhas e corta em páginas que cabem no papel. */
    private void layoutPages() {
        List<List<FormattedCharSequence>> result = new ArrayList<>();
        for (int i = 1; Language.getInstance().has(key(this.chapter, String.valueOf(i))); i++) {
            List<FormattedCharSequence> lines = this.font.split(Component.translatable(key(this.chapter, String.valueOf(i))), textWidth());
            for (int from = 0; from < lines.size(); from += linesPerPage()) {
                result.add(lines.subList(from, Math.min(lines.size(), from + linesPerPage())));
            }
        }
        if (result.isEmpty()) result.add(List.of());
        this.pages = result;
        this.page = Math.min(this.page, result.size() - 1);
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = Math.max(TAB_HEIGHT + 4, (this.height - HEIGHT + TAB_HEIGHT) / 2);
        this.chapter = Math.min(this.chapter, current().chapters().length - 1);
        this.scroll = Math.max(0, Math.min(this.scroll, current().chapters().length - visibleRows()));
        layoutPages();

        // abas do tamanho do nome; se não couberem, encolhem todas por igual
        Part[] parts = GuideContents.PARTS;
        Component[] names = new Component[parts.length];
        int[] widths = new int[parts.length];
        int total = 0;
        for (int i = 0; i < parts.length; i++) {
            names[i] = Component.translatableWithFallback("gui.industrialnexus.guide.part." + parts[i].key(), parts[i].key());
            widths[i] = this.font.width(names[i]) + 12;
            total += widths[i] + 2;
        }
        float shrink = Math.min(1.0F, (WIDTH - 8) / (float) total);
        int x = this.left + 4;
        for (int i = 0; i < parts.length; i++) {
            int index = i;
            int width = Math.round(widths[i] * shrink);
            Button tab = Button.builder(names[i], button -> {
                this.part = index;
                lastPart = index;
                this.chapter = 0;
                this.page = 0;
                this.scroll = 0;
                rebuildWidgets();
            }).bounds(x, this.top - TAB_HEIGHT - 2, width, TAB_HEIGHT).build();
            tab.active = i != this.part; // a aba aberta fica apagada, como uma aba de verdade
            addRenderableWidget(tab);
            x += width + Math.round(2 * shrink);
        }

        String[][] chapters = current().chapters();
        int rows = Math.min(visibleRows(), chapters.length);
        for (int row = 0; row < rows; row++) {
            int index = row + this.scroll;
            Button button = Button.builder(Component.translatableWithFallback(key(index, "title"), chapters[index][0]), b -> {
                this.chapter = index;
                this.page = 0;
                rebuildWidgets();
            }).bounds(this.left + 6, this.top + 20 + row * ROW, LIST_WIDTH - 6, ROW).build();
            button.active = index != this.chapter;
            addRenderableWidget(button);
        }

        addRenderableWidget(Button.builder(Component.literal("<"), button -> this.page = Math.max(0, this.page - 1))
                .bounds(this.left + WIDTH - 56, this.top + HEIGHT - 20, 22, 14).build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> this.page = Math.min(this.pages.size() - 1, this.page + 1))
                .bounds(this.left + WIDTH - 30, this.top + HEIGHT - 20, 22, 14).build());
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int hidden = current().chapters().length - visibleRows();
        if (hidden > 0 && x < this.left + LIST_WIDTH) {
            int next = Math.max(0, Math.min(hidden, this.scroll - (int) Math.signum(scrollY)));
            if (next != this.scroll) {
                this.scroll = next;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, current().background());
        graphics.fill(this.left + LIST_WIDTH + 4, this.top + 18, this.left + WIDTH - 6, this.top + HEIGHT - 24, PAPER);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.text(this.font, this.title, this.left + 8, this.top + 6, 0xFFFFD27A, true);
        int pageLeft = this.left + LIST_WIDTH + 10;
        graphics.item(icon(this.chapter), pageLeft, this.top + 21);
        graphics.text(this.font, Component.translatableWithFallback(key(this.chapter, "title"), current().chapters()[this.chapter][0]),
                pageLeft + 20, this.top + 25, INK, false);
        int y = this.top + TEXT_TOP;
        for (FormattedCharSequence line : this.pages.get(this.page)) {
            graphics.text(this.font, line, pageLeft, y, INK, false);
            y += 9;
        }
        graphics.text(this.font, Component.literal((this.page + 1) + " / " + this.pages.size()),
                pageLeft, this.top + HEIGHT - 17, 0xFFD8C8A8, false);
        int hidden = current().chapters().length - visibleRows();
        if (hidden > 0) {
            // setinhas de rolagem da lista de capítulos
            if (this.scroll > 0) graphics.text(this.font, Component.literal("▲"), this.left + LIST_WIDTH - 8, this.top + 8, 0xFFD8C8A8, false);
            if (this.scroll < hidden) graphics.text(this.font, Component.literal("▼"), this.left + LIST_WIDTH - 8, this.top + HEIGHT - 9, 0xFFD8C8A8, false);
        }
    }
}
