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
 * casa abre o capítulo em páginas duplas ({@link GuideChapterScreen}). O mapa que não couber na folha
 * arrasta-se com o mouse. As abas e os capítulos estão em {@link GuideContents}.
 */
public class GuideBookScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 180;
    private static final int TAB_HEIGHT = 14;
    private static final int NODE = 22;
    private static final int COLUMN = 18;
    private static final int ROW = 28;
    private static final int MARGIN = 6;
    /** Altura do carimbo no canto de baixo, que o mapa evita. */
    private static final int STAMP = 26;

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

    /** Quando o mapa cabe na folha (acima do carimbo) ele fica no meio, parado; senão, arrasta-se até as bordas. */
    private static int clampAxis(int value, int area, int content) {
        if (content + 8 <= area) return Math.max(4, (area - content) / 2);
        return Math.clamp(value, area - content - 4, 4);
    }

    private void centerMap() {
        this.offsetX = clampAxis(4, areaWidth(), contentWidth());
        this.offsetY = clampAxis(4, areaHeight() - STAMP, contentHeight());
    }

    private void clampMap() {
        this.offsetX = clampAxis(this.offsetX, areaWidth(), contentWidth());
        this.offsetY = clampAxis(this.offsetY, areaHeight() - STAMP, contentHeight());
    }

    private int nodeX(Chapter chapter) {
        return this.left + MARGIN + this.offsetX + chapter.column() * COLUMN;
    }

    private int nodeY(Chapter chapter) {
        return this.top + MARGIN + this.offsetY + chapter.row() * ROW;
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = Math.max(TAB_HEIGHT + 4, (this.height - HEIGHT + TAB_HEIGHT) / 2);
        centerMap();

        // abas do tamanho do nome; se não couberem, encolhem todas por igual
        int count = GuideContents.PARTS.size();
        Component[] names = new Component[count];
        int[] widths = new int[count];
        int total = 0;
        for (int i = 0; i < count; i++) {
            names[i] = partName(i);
            widths[i] = this.font.width(names[i]) + 12;
            total += widths[i] + 2;
        }
        float shrink = Math.min(1.0F, (WIDTH - 8) / (float) total);
        int x = this.left + 4;
        for (int i = 0; i < count; i++) {
            int index = i;
            int width = Math.round(widths[i] * shrink);
            Button tab = Button.builder(names[i], button -> {
                this.part = index;
                lastPart = index;
                rebuildWidgets();
            }).bounds(x, this.top - TAB_HEIGHT - 2, width, TAB_HEIGHT).build();
            tab.active = i != this.part; // a aba aberta fica apagada, como uma aba de verdade
            addRenderableWidget(tab);
            x += width + Math.round(2 * shrink);
        }
    }

    private static Component partName(int index) {
        String key = GuideContents.PARTS.get(index).key();
        return Component.translatableWithFallback("gui.industrialnexus.guide.part." + key, key);
    }

    private Chapter chapterAt(double mouseX, double mouseY) {
        if (!insideMap(mouseX, mouseY)) return null;
        for (Chapter chapter : current().chapters()) {
            int x = nodeX(chapter);
            int y = nodeY(chapter);
            if (mouseX >= x && mouseY >= y && mouseX < x + NODE && mouseY < y + NODE) return chapter;
        }
        return null;
    }

    private boolean insideMap(double mouseX, double mouseY) {
        return mouseX >= this.left + MARGIN && mouseY >= this.top + MARGIN
                && mouseX < this.left + WIDTH - MARGIN && mouseY < this.top + HEIGHT - MARGIN;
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
        Chapter hovered = this.dragging ? null : chapterAt(mouseX, mouseY);

        graphics.enableScissor(this.left + MARGIN, this.top + MARGIN, this.left + WIDTH - MARGIN, this.top + HEIGHT - MARGIN);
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

        Blueprint.titleBlock(graphics, this.font, this.left + WIDTH - MARGIN - 2, this.top + HEIGHT - MARGIN - 2,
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
        Chapter chapter = chapterAt(event.x(), event.y());
        if (chapter != null && this.minecraft != null) {
            READ.add(current().key() + "." + chapter.key());
            this.minecraft.setScreenAndShow(new GuideChapterScreen(this, current(), chapter));
            return true;
        }
        if (insideMap(event.x(), event.y())) {
            this.dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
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
        return super.mouseReleased(event);
    }
}
