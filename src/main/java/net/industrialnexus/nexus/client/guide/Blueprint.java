package net.industrialnexus.nexus.client.guide;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * O desenho de planta de engenharia do livro-guia, feito só com retângulos: papel azul de cópia heliográfica,
 * grade fina e grossa, moldura com a linha de margem e as marcas de canto, e o carimbo da folha.
 */
public final class Blueprint {
    public static final int FRAME = 0xFF0B2545;
    public static final int PAPER = 0xFF1A4A7C;
    public static final int PAPER_DARK = 0xFF143C66;
    public static final int GRID_MINOR = 0x14FFFFFF;
    public static final int GRID_MAJOR = 0x2AFFFFFF;
    public static final int LINE = 0xFFE8F1FF;
    public static final int LINE_SOFT = 0x99E8F1FF;
    public static final int TEXT = 0xFFF2F7FF;
    public static final int TEXT_DIM = 0xFFA9C4E4;
    public static final int HIGHLIGHT = 0xFF8FD8FF;
    public static final int HIGHLIGHT_FILL = 0x408FD8FF;

    private Blueprint() {}

    /** Papel azul com a grade: fina a cada 8 pontos e grossa a cada 32, presa ao canto da folha. */
    public static void paper(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0, y0, x1, y1, PAPER);
        for (int x = x0 + 8; x < x1; x += 8) {
            graphics.fill(x, y0, x + 1, y1, (x - x0) % 32 == 0 ? GRID_MAJOR : GRID_MINOR);
        }
        for (int y = y0 + 8; y < y1; y += 8) {
            graphics.fill(x0, y, x1, y + 1, (y - y0) % 32 == 0 ? GRID_MAJOR : GRID_MINOR);
        }
    }

    /** A folha inteira: moldura escura, papel, linha de margem e as marcas de canto da planta. */
    public static void sheet(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0 - FRAME_WIDTH, y0 - FRAME_WIDTH, x1 + FRAME_WIDTH, y1 + FRAME_WIDTH, FRAME);
        paper(graphics, x0, y0, x1, y1);
        graphics.outline(x0 + 3, y0 + 3, x1 - x0 - 6, y1 - y0 - 6, LINE_SOFT);
        int arm = 6;
        corner(graphics, x0 + 1, y0 + 1, arm, 1, 1);
        corner(graphics, x1 - 2, y0 + 1, arm, -1, 1);
        corner(graphics, x0 + 1, y1 - 2, arm, 1, -1);
        corner(graphics, x1 - 2, y1 - 2, arm, -1, -1);
    }

    private static void corner(GuiGraphicsExtractor graphics, int x, int y, int arm, int dx, int dy) {
        hLine(graphics, x, x + dx * arm, y, LINE);
        vLine(graphics, x, y, y + dy * arm, LINE);
    }

    public static void hLine(GuiGraphicsExtractor graphics, int xa, int xb, int y, int color) {
        graphics.fill(Math.min(xa, xb), y, Math.max(xa, xb) + 1, y + 1, color);
    }

    public static void vLine(GuiGraphicsExtractor graphics, int x, int ya, int yb, int color) {
        graphics.fill(x, Math.min(ya, yb), x + 1, Math.max(ya, yb) + 1, color);
    }

    /** Uma casa da planta: o quadrado com contorno branco, cheio de azul claro quando o mouse está em cima. */
    public static void cell(GuiGraphicsExtractor graphics, int x, int y, int size, boolean hovered) {
        graphics.fill(x, y, x + size, y + size, hovered ? HIGHLIGHT_FILL : PAPER_DARK);
        graphics.outline(x, y, size, size, hovered ? HIGHLIGHT : LINE);
    }

    /** Altura do carimbo, sem a moldura. */
    public static final int TITLE_BLOCK_HEIGHT = 22;
    /** Largura da moldura escura, da folha e do carimbo. */
    public static final int FRAME_WIDTH = 3;

    /**
     * O carimbo da planta, numa plaquinha à parte com a mesma moldura escura da folha: o nome do mod em cima e a
     * folha embaixo, em duas linhas de caixa. {@code right} e {@code bottom} são o canto de dentro da moldura.
     */
    public static void titleBlock(GuiGraphicsExtractor graphics, Font font, int right, int bottom, Component top, Component bottomLine) {
        int width = Math.max(font.width(top), font.width(bottomLine)) + 10;
        int x0 = right - width;
        int y0 = bottom - TITLE_BLOCK_HEIGHT;
        graphics.fill(x0 - FRAME_WIDTH, y0 - FRAME_WIDTH, right + FRAME_WIDTH, bottom + FRAME_WIDTH, FRAME);
        graphics.fill(x0, y0, right, bottom, PAPER_DARK);
        graphics.outline(x0, y0, width, TITLE_BLOCK_HEIGHT, LINE);
        hLine(graphics, x0, right - 1, y0 + 11, LINE_SOFT);
        graphics.text(font, top, x0 + 5, y0 + 2, TEXT, false);
        graphics.text(font, bottomLine, x0 + 5, y0 + 13, TEXT_DIM, false);
    }

    /**
     * Uma barra de rolagem da planta: o trilho escuro de contorno fino ({@code x}, {@code y}, {@code width},
     * {@code height}) e o polegar claro dentro dele, aceso quando o mouse está em cima ou o arrasta.
     */
    public static void scrollbar(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                 int thumbX, int thumbY, int thumbWidth, int thumbHeight, boolean lit) {
        graphics.fill(x, y, x + width, y + height, PAPER_DARK);
        graphics.outline(x, y, width, height, LINE_SOFT);
        graphics.fill(thumbX, thumbY, thumbX + thumbWidth, thumbY + thumbHeight, lit ? HIGHLIGHT : LINE);
    }

    /** Uma seta de planta para a direita, de {@code x} a {@code x + length}, com a ponta em ângulo. */
    public static void arrow(GuiGraphicsExtractor graphics, int x, int y, int length, int color) {
        hLine(graphics, x, x + length, y, color);
        for (int i = 1; i <= 3; i++) {
            graphics.fill(x + length - i, y - i, x + length - i + 1, y - i + 1, color);
            graphics.fill(x + length - i, y + i, x + length - i + 1, y + i + 1, color);
        }
    }
}
