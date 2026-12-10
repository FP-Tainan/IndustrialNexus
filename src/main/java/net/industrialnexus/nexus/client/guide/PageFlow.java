package net.industrialnexus.nexus.client.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Paginação em fluxo do capítulo: texto, receitas, lista de materiais e vista em 3D vão uma atrás da outra,
 * cada peça na página em que ainda couber, sem página começada à força. Só faz contas de altura (nada do
 * Minecraft aqui), para a prova JUnit poder conferir a paginação sem abrir o jogo.
 *
 * @param <T> o que se guarda de cada peça posta (a tela guarda o que vai desenhar)
 */
public final class PageFlow<T> {
    /** Onde começa o conteúdo de uma página comum, e o da primeira, abaixo do título do capítulo. */
    public static final int TOP = 4;
    public static final int FIRST_TOP = 28;
    /**
     * Onde acaba o conteúdo: abaixo fica o número da página. As medidas são as que deixam duas receitas de nome
     * em duas linhas dividirem uma página (2 × 74 + 4 = 152).
     */
    public static final int BOTTOM = 156;
    /** Espaço entre peças diferentes (entre linhas do mesmo texto não há). */
    public static final int GAP = 4;
    public static final int LINE = 9;
    /** Uma receita de nome curto: o nome, a grade 3×3 e, ao lado da saída, o tipo (nome comprido soma uma linha). */
    public static final int RECIPE = 65;
    /** A lista de materiais: título com linha e casas de 18 px, seis por fileira, com folga para a quantidade. */
    public static final int MATERIALS_PER_ROW = 6;
    public static final int MATERIALS_STEP = 22;
    /** A vista: o nome em cima, e embaixo a fileira de camadas quando a estrutura tem mais de uma. */
    public static final int VIEW_TITLE = 12;
    public static final int LAYER_ROW = 14;
    /** A vista nunca fica mais baixa que isto; se não couber, vai para a página seguinte. */
    public static final int VIEW_MIN = 70;

    /** Uma peça posta: o que é, a altura em que começa na página e quanto ocupa. */
    public record Placed<T>(T item, int y, int height) {}

    private final List<List<Placed<T>>> pages = new ArrayList<>();
    private int cursor;
    /** O que veio por último na página: nada, texto ou outra peça (para saber se leva espaço antes). */
    private boolean empty = true;
    private boolean lastWasText;

    public PageFlow() {
        this.pages.add(new ArrayList<>());
        this.cursor = FIRST_TOP;
    }

    public static int materialsHeight(int count) {
        int rows = Math.max(1, (count + MATERIALS_PER_ROW - 1) / MATERIALS_PER_ROW);
        return 14 + rows * MATERIALS_STEP - (MATERIALS_STEP - 18);
    }

    public static int viewFixed(boolean layered) {
        return VIEW_TITLE + (layered ? LAYER_ROW : 0);
    }

    public List<List<Placed<T>>> pages() {
        return this.pages;
    }

    private List<Placed<T>> current() {
        return this.pages.getLast();
    }

    private boolean leftPage() {
        return (this.pages.size() - 1) % 2 == 0;
    }

    private void newPage() {
        this.pages.add(new ArrayList<>());
        this.cursor = TOP;
        this.empty = true;
        this.lastWasText = false;
    }

    /** Quanto ainda cabe na página, já descontado o espaço que a peça leva antes dela. */
    private int room(boolean text) {
        return BOTTOM - this.cursor - spacing(text);
    }

    private int spacing(boolean text) {
        if (this.empty) return 0;
        return text && this.lastWasText ? 0 : GAP;
    }

    private void put(T item, int height, boolean text) {
        this.cursor += spacing(text);
        current().add(new Placed<>(item, this.cursor, height));
        this.cursor += height;
        this.empty = false;
        this.lastWasText = text;
    }

    /** Uma linha de texto. A linha em branco entre parágrafos some quando cairia no alto da página. */
    public void line(T line, boolean blank) {
        if (room(true) < LINE) newPage();
        if (blank && this.empty) return;
        put(line, LINE, true);
    }

    /** Uma peça inteira (receita): na página atual se couber, senão na seguinte. */
    public void block(T item, int height) {
        if (!this.empty && room(false) < height) newPage();
        put(item, height, false);
    }

    /**
     * Uma estrutura: a vista em 3D, que estica para ocupar o que sobra da página, e a lista de materiais.
     * A lista vai antes, aproveitando o fim da página atual, quando a vista cabe logo abaixo dela ou na página
     * da frente (as duas ficam à vista juntas); se não, vista e lista dividem uma página, a vista em cima.
     *
     * @param view recebe a altura da caixa da vista e devolve a peça
     */
    public void structure(T materials, int materialsHeight, IntFunction<T> view, boolean layered) {
        int fixed = viewFixed(layered);
        if (!this.empty && room(false) >= materialsHeight) {
            int below = room(false) - materialsHeight - GAP - fixed;
            if (below >= VIEW_MIN) {
                put(materials, materialsHeight, false);
                put(view.apply(below), fixed + below, false);
                return;
            }
            if (leftPage()) {
                put(materials, materialsHeight, false);
                newPage();
                int box = room(false) - fixed;
                put(view.apply(box), fixed + box, false);
                return;
            }
        }
        if (!this.empty && room(false) - fixed - GAP - materialsHeight < VIEW_MIN) newPage();
        int box = room(false) - fixed - GAP - materialsHeight;
        put(view.apply(box), fixed + box, false);
        put(materials, materialsHeight, false);
    }
}
