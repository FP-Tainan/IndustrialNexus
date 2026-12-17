package net.industrialnexus.nexus.client;

import net.industrialnexus.nexus.GuideContents;
import net.industrialnexus.nexus.GuideContents.Chapter;
import net.industrialnexus.nexus.GuideContents.Part;
import net.industrialnexus.nexus.client.guide.Blueprint;
import net.industrialnexus.nexus.client.guide.GuideChapterScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * O livro-guia do Industrial Nexus: uma planta de engenharia por aba (Bem-vindo, Energia, Nuclear, Core, Build e
 * Following), com os capítulos em casas ligadas por linhas em ângulo reto, como trilhas de circuito. Clicar numa
 * casa abre o capítulo em páginas duplas ({@link GuideChapterScreen}). O mapa que não couber na folha ganha barras
 * de rolagem embaixo e do lado, e anda também com a roda do mouse (Shift para os lados) ou arrastado com o mouse.
 * O carimbo da folha fica numa plaquinha embaixo do livro. As abas e os capítulos estão em {@link GuideContents}.
 */
public class GuideBookScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 184;
    private static final int TAB_HEIGHT = 14;
    private static final int TAB_GAP = 2;
    private static final int NODE = 22;
    private static final int COLUMN = 18;
    private static final int ROW = 28;
    private static final int MARGIN = 6;
    /** Espessura das barras de rolagem e a folga entre elas e o mapa. */
    private static final int BAR = 5;
    private static final int BAR_GAP = 3;
    /** O menor polegar de barra, para não sumir num mapa muito comprido. */
    private static final int MIN_THUMB = 12;
    /** Quantos pontos o mapa anda a cada clique da roda do mouse. */
    private static final int WHEEL_STEP = 16;
    /** Folga entre a moldura do livro e a do carimbo. */
    private static final int STAMP_GAP = 4;
    /** Quanto o livro ocupa abaixo da folha: a moldura dele, a folga e o carimbo com a sua moldura. */
    private static final int BELOW = Blueprint.FRAME_WIDTH + STAMP_GAP + Blueprint.TITLE_BLOCK_HEIGHT + 2 * Blueprint.FRAME_WIDTH;

    private enum Bar { HORIZONTAL, VERTICAL }

    /** A aba aberta da última vez fica aberta enquanto o jogo roda. */
    private static int lastPart;
    /** Os capítulos já abertos nesta sessão ganham a marca de lido. */
    private static final Set<String> READ = new HashSet<>();

    private int part = lastPart;
    private int left;
    private int top;
    private int offsetX;
    private int offsetY;
    private boolean dragging;
    private boolean horizontalBar;
    private boolean verticalBar;
    /** A barra cujo polegar está sendo arrastado, e em que ponto do polegar o mouse o pegou. */
    private Bar barDrag;
    private int grab;

    public GuideBookScreen() {
        super(Component.translatableWithFallback("gui.industrialnexus.guide.title", "Industrial Nexus"));
    }

    /** O livro aberto direto numa aba (as provas de tela usam para fotografar cada mapa). */
    public GuideBookScreen(int part) {
        this();
        this.part = part;
        lastPart = part;
    }

    private Part current() {
        return GuideContents.PARTS.get(this.part);
    }

    private int contentWidth() {
        int columns = 0;
        for (Chapter chapter : current().chapters()) columns = Math.max(columns, chapter.column());
        return columns * COLUMN + NODE;
    }

    private int contentHeight() {
        int rows = 0;
        for (Chapter chapter : current().chapters()) rows = Math.max(rows, chapter.row());
        return rows * ROW + NODE;
    }

    private int areaWidth() {
        return WIDTH - 2 * MARGIN;
    }

    private int areaHeight() {
        return HEIGHT - 2 * MARGIN;
    }

    /** A janela por onde se vê o mapa: a área da folha menos as barras de rolagem que houver. */
    private int viewWidth() {
        return areaWidth() - (this.verticalBar ? BAR + BAR_GAP : 0);
    }

    private int viewHeight() {
        return areaHeight() - (this.horizontalBar ? BAR + BAR_GAP : 0);
    }

    private static boolean overflows(int content, int view) {
        return content + 8 > view;
    }

    /** Uma barra para cada eixo em que o mapa não cabe; a de um eixo come espaço do outro, daí a segunda conta. */
    private void layoutBars() {
        this.verticalBar = overflows(contentHeight(), areaHeight());
        this.horizontalBar = overflows(contentWidth(), areaWidth() - (this.verticalBar ? BAR + BAR_GAP : 0));
        if (this.horizontalBar && !this.verticalBar) this.verticalBar = overflows(contentHeight(), areaHeight() - BAR - BAR_GAP);
    }

    /** Quando o mapa cabe na janela ele fica no meio, parado; senão, anda até as bordas. */
    private static int clampAxis(int value, int view, int content) {
        if (!overflows(content, view)) return Math.max(4, (view - content) / 2);
        return Math.clamp(value, view - content - 4, 4);
    }

    private void centerMap() {
        this.offsetX = clampAxis(4, viewWidth(), contentWidth());
        this.offsetY = clampAxis(4, viewHeight(), contentHeight());
    }

    private void clampMap() {
        this.offsetX = clampAxis(this.offsetX, viewWidth(), contentWidth());
        this.offsetY = clampAxis(this.offsetY, viewHeight(), contentHeight());
    }

    private int nodeX(Chapter chapter) {
        return this.left + MARGIN + this.offsetX + chapter.column() * COLUMN;
    }

    private int nodeY(Chapter chapter) {
        return this.top + MARGIN + this.offsetY + chapter.row() * ROW;
    }

    @Override
    protected void init() {
        // abas em coluna à esquerda da folha, todas da largura do nome mais comprido; folha e abas juntas no meio da tela
        int count = GuideContents.PARTS.size();
        Component[] names = new Component[count];
        int tabWidth = 0;
        for (int i = 0; i < count; i++) {
            names[i] = partName(i);
            tabWidth = Math.max(tabWidth, this.font.width(names[i]) + 12);
        }
        // em tela estreita a coluna encolhe até onde der, antes de empurrar a folha para fora
        tabWidth = Math.max(24, Math.min(tabWidth, this.width - WIDTH - TAB_GAP - 4));
        this.left = (this.width - WIDTH + tabWidth + TAB_GAP) / 2;
        this.top = Math.max(4, (this.height - (HEIGHT + BELOW)) / 2);
        layoutBars();
        centerMap();
        this.barDrag = null;
        this.dragging = false;

        // se as abas não couberem na altura da folha, apertam o passo por igual
        int pitch = Math.min(TAB_HEIGHT + 2, (HEIGHT - 8) / Math.max(1, count));
        int x = this.left - TAB_GAP - tabWidth;
        for (int i = 0; i < count; i++) {
            int index = i;
            Button tab = Button.builder(names[i], button -> {
                this.part = index;
                lastPart = index;
                rebuildWidgets();
            }).bounds(x, this.top + 4 + i * pitch, tabWidth, Math.min(TAB_HEIGHT, pitch)).build();
            tab.active = i != this.part; // a aba aberta fica apagada, como uma aba de verdade
            addRenderableWidget(tab);
        }
    }

    private static Component partName(int index) {
        String key = GuideContents.PARTS.get(index).key();
        return Component.translatableWithFallback("gui.industrialnexus.guide.part." + key, key);
    }

    private Chapter chapterAt(double mouseX, double mouseY) {
        if (!insideView(mouseX, mouseY)) return null;
        for (Chapter chapter : current().chapters()) {
            int x = nodeX(chapter);
            int y = nodeY(chapter);
            if (mouseX >= x && mouseY >= y && mouseX < x + NODE && mouseY < y + NODE) return chapter;
        }
        return null;
    }

    /** Dentro da folha, contando as barras de rolagem. */
    private boolean insideArea(double mouseX, double mouseY) {
        return mouseX >= this.left + MARGIN && mouseY >= this.top + MARGIN
                && mouseX < this.left + WIDTH - MARGIN && mouseY < this.top + HEIGHT - MARGIN;
    }

    /** Dentro da janela do mapa, fora das barras. */
    private boolean insideView(double mouseX, double mouseY) {
        return mouseX >= this.left + MARGIN && mouseY >= this.top + MARGIN
                && mouseX < this.left + MARGIN + viewWidth() && mouseY < this.top + MARGIN + viewHeight();
    }

    // ---- barras de rolagem ----

    private int view(Bar bar) {
        return bar == Bar.HORIZONTAL ? viewWidth() : viewHeight();
    }

    private int content(Bar bar) {
        return bar == Bar.HORIZONTAL ? contentWidth() : contentHeight();
    }

    private int offset(Bar bar) {
        return bar == Bar.HORIZONTAL ? this.offsetX : this.offsetY;
    }

    /** Onde o trilho começa no eixo da barra (por dentro do contorno) e quanto mede. */
    private int trackStart(Bar bar) {
        return (bar == Bar.HORIZONTAL ? this.left : this.top) + MARGIN + 1;
    }

    private int trackLength(Bar bar) {
        return view(bar) - 2;
    }

    /** O polegar é do tamanho da parte do mapa que aparece, nunca menor que {@link #MIN_THUMB}. */
    private int thumbLength(Bar bar) {
        int track = trackLength(bar);
        return Math.min(track, Math.max(MIN_THUMB, track * view(bar) / (content(bar) + 8)));
    }

    /** O polegar no começo do trilho com o mapa no começo, no fim com o mapa no fim. */
    private int thumbStart(Bar bar) {
        int free = trackLength(bar) - thumbLength(bar);
        int range = content(bar) + 8 - view(bar);
        return Math.round((4 - offset(bar)) * free / (float) range);
    }

    /** Põe o polegar em {@code position} do trilho, e o mapa vai junto. */
    private void moveThumb(Bar bar, int position) {
        int free = Math.max(1, trackLength(bar) - thumbLength(bar));
        int range = content(bar) + 8 - view(bar);
        int offset = 4 - Math.round(position * range / (float) free);
        if (bar == Bar.HORIZONTAL) this.offsetX = offset;
        else this.offsetY = offset;
        clampMap();
    }

    /** A barra debaixo do mouse; a folga até o mapa também conta, para a barra fina ser fácil de pegar. */
    private Bar barAt(double mouseX, double mouseY) {
        int x0 = this.left + MARGIN;
        int y0 = this.top + MARGIN;
        if (this.horizontalBar && mouseX >= x0 && mouseX < x0 + viewWidth()
                && mouseY >= y0 + viewHeight() && mouseY < y0 + areaHeight()) return Bar.HORIZONTAL;
        if (this.verticalBar && mouseY >= y0 && mouseY < y0 + viewHeight()
                && mouseX >= x0 + viewWidth() && mouseX < x0 + areaWidth()) return Bar.VERTICAL;
        return null;
    }

    private int along(Bar bar, double mouseX, double mouseY) {
        return (int) Math.floor(bar == Bar.HORIZONTAL ? mouseX : mouseY) - trackStart(bar);
    }

    private void drawBar(GuiGraphicsExtractor graphics, Bar bar, boolean lit) {
        int start = trackStart(bar) + thumbStart(bar);
        int length = thumbLength(bar);
        if (bar == Bar.HORIZONTAL) {
            int y = this.top + HEIGHT - MARGIN - BAR;
            Blueprint.scrollbar(graphics, this.left + MARGIN, y, viewWidth(), BAR, start, y + 1, length, BAR - 2, lit);
        } else {
            int x = this.left + WIDTH - MARGIN - BAR;
            Blueprint.scrollbar(graphics, x, this.top + MARGIN, BAR, viewHeight(), x + 1, start, BAR - 2, length, lit);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        Blueprint.sheet(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        boolean busy = this.dragging || this.barDrag != null;
        Chapter hovered = busy ? null : chapterAt(mouseX, mouseY);

        graphics.enableScissor(this.left + MARGIN, this.top + MARGIN, this.left + MARGIN + viewWidth(), this.top + MARGIN + viewHeight());
        for (Chapter child : current().chapters()) {
            for (String key : child.after()) {
                Chapter parent = current().chapter(key);
                if (parent != null) link(graphics, parent, child, child == hovered || parent == hovered);
            }
        }
        for (Chapter chapter : current().chapters()) {
            int x = nodeX(chapter);
            int y = nodeY(chapter);
            Blueprint.cell(graphics, x, y, NODE, chapter == hovered);
            graphics.item(GuideChapterScreen.iconOf(chapter), x + 3, y + 3);
            if (READ.contains(current().key() + "." + chapter.key())) {
                // a marca de lido: um cantinho cheio
                graphics.fill(x + NODE - 4, y + 1, x + NODE - 1, y + 4, Blueprint.HIGHLIGHT);
            }
        }
        graphics.disableScissor();

        Bar lit = this.barDrag != null ? this.barDrag : busy ? null : barAt(mouseX, mouseY);
        if (this.horizontalBar) drawBar(graphics, Bar.HORIZONTAL, lit == Bar.HORIZONTAL);
        if (this.verticalBar) drawBar(graphics, Bar.VERTICAL, lit == Bar.VERTICAL);

        // o carimbo, fora do livro: embaixo dele, alinhado à direita
        Blueprint.titleBlock(graphics, this.font, this.left + WIDTH, this.top + HEIGHT + BELOW - Blueprint.FRAME_WIDTH,
                Component.literal("INDUSTRIAL NEXUS"),
                Component.translatable("gui.industrialnexus.guide.sheet", this.part + 1, GuideContents.PARTS.size(), partName(this.part)));
        if (hovered != null) {
            graphics.setTooltipForNextFrame(this.font, Component.translatableWithFallback(
                    "guide.industrialnexus." + current().key() + "." + hovered.key() + ".title", hovered.key()), mouseX, mouseY);
        }
    }

    /**
     * A linha do capítulo de onde se vem até o capítulo seguinte: sai da direita da casa, anda até o meio do
     * caminho, sobe ou desce e entra pela esquerda da outra, com um ponto em cada dobra.
     */
    private void link(GuiGraphicsExtractor graphics, Chapter from, Chapter to, boolean lit) {
        int color = lit ? Blueprint.HIGHLIGHT : Blueprint.LINE_SOFT;
        int ax = nodeX(from) + NODE;
        int ay = nodeY(from) + NODE / 2;
        int bx = nodeX(to) - 1;
        int by = nodeY(to) + NODE / 2;
        if (bx > ax) {
            int middle = ax + (bx - ax) / 2;
            Blueprint.hLine(graphics, ax, middle, ay, color);
            Blueprint.vLine(graphics, middle, ay, by, color);
            Blueprint.hLine(graphics, middle, bx, by, color);
            if (ay != by) {
                graphics.fill(middle - 1, ay - 1, middle + 2, ay + 2, color);
                graphics.fill(middle - 1, by - 1, middle + 2, by + 2, color);
            }
        } else {
            // capítulo na mesma coluna ou atrás: desce pelo meio da casa e entra por cima
            int x = nodeX(from) + NODE / 2;
            Blueprint.vLine(graphics, x, nodeY(from) + NODE, by, color);
            Blueprint.hLine(graphics, x, bx, by, color);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        Bar bar = barAt(event.x(), event.y());
        if (bar != null) {
            // pegou no polegar: ele anda junto do mouse; clicou no trilho: o polegar pula para debaixo do mouse
            int along = along(bar, event.x(), event.y());
            int start = thumbStart(bar);
            int length = thumbLength(bar);
            this.grab = along >= start && along < start + length ? along - start : length / 2;
            this.barDrag = bar;
            moveThumb(bar, along - this.grab);
            return true;
        }
        Chapter chapter = chapterAt(event.x(), event.y());
        if (chapter != null && this.minecraft != null) {
            READ.add(current().key() + "." + chapter.key());
            this.minecraft.setScreenAndShow(new GuideChapterScreen(this, current(), chapter));
            return true;
        }
        if (insideView(event.x(), event.y())) {
            this.dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.barDrag != null) {
            moveThumb(this.barDrag, along(this.barDrag, event.x(), event.y()) - this.grab);
            return true;
        }
        if (this.dragging) {
            this.offsetX += (int) Math.round(dx);
            this.offsetY += (int) Math.round(dy);
            clampMap();
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = false;
        this.barDrag = null;
        return super.mouseReleased(event);
    }

    /** A roda desce e sobe o mapa; com Shift, ou quando só há a barra de baixo, ela o leva para os lados. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if ((this.horizontalBar || this.verticalBar) && insideArea(mouseX, mouseY)) {
            double dx = scrollX;
            double dy = scrollY;
            if (!this.verticalBar || (this.minecraft != null && this.minecraft.hasShiftDown())) {
                dx += dy;
                dy = 0;
            }
            this.offsetX += (int) Math.round(dx * WHEEL_STEP);
            this.offsetY += (int) Math.round(dy * WHEEL_STEP);
            clampMap();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
