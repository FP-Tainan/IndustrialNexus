package net.industrialnexus.nexus.client.guide;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A paginação do capítulo, nos casos que o Tainan marcou nas fotos do livro: nada de página quase vazia
 * quando a peça seguinte cabia nela.
 */
class PageFlowTest {
    /** Página 1 leva 14 linhas abaixo do título; as outras, 16. */
    private static final int FIRST_PAGE_LINES = 14;
    private static final int PAGE_LINES = 16;

    private static void lines(PageFlow<String> flow, int count) {
        for (int i = 0; i < count; i++) flow.line("linha " + i, false);
    }

    private static List<String> page(PageFlow<String> flow, int index) {
        return flow.pages().get(index).stream().map(PageFlow.Placed::item).toList();
    }

    /** Toda peça dentro do papel, sem passar do número da página, e nenhuma vista menor que o mínimo. */
    private static void fitsThePaper(PageFlow<String> flow) {
        for (List<PageFlow.Placed<String>> page : flow.pages()) {
            for (PageFlow.Placed<String> placed : page) {
                assertTrue(placed.y() >= PageFlow.TOP, placed + " começa acima do papel");
                assertTrue(placed.y() + placed.height() <= PageFlow.BOTTOM, placed + " passa do fim do papel");
                if (placed.item().startsWith("vista ")) {
                    int box = Integer.parseInt(placed.item().substring("vista ".length()));
                    assertTrue(box >= PageFlow.VIEW_MIN, placed + " ficou pequena demais");
                }
            }
        }
    }

    @Test
    void recipeGoesRightBelowTheText() {
        // Multímetro: o texto acaba no alto da página 2, e a receita vem logo embaixo (antes ia sozinha para a 3)
        PageFlow<String> flow = new PageFlow<>();
        lines(flow, FIRST_PAGE_LINES + 3);
        flow.block("multímetro", PageFlow.RECIPE);
        assertEquals(2, flow.pages().size());
        assertEquals("multímetro", page(flow, 1).getLast());
        fitsThePaper(flow);
    }

    @Test
    void recipesNeverLeaveAHoleThatTheNextOneFits() {
        // Torque e rotores: a primeira receita sobe para a página do fim do texto, e as outras andam uma para trás
        PageFlow<String> flow = new PageFlow<>();
        lines(flow, FIRST_PAGE_LINES + 3);
        for (int i = 0; i < 7; i++) flow.block("receita " + i, PageFlow.RECIPE);
        assertEquals("receita 0", page(flow, 1).getLast());
        assertEquals(List.of("receita 1", "receita 2"), page(flow, 2));
        for (int i = 0; i + 1 < flow.pages().size(); i++) {
            PageFlow.Placed<String> last = flow.pages().get(i).getLast();
            PageFlow.Placed<String> next = flow.pages().get(i + 1).getFirst();
            int free = PageFlow.BOTTOM - last.y() - last.height() - PageFlow.GAP;
            assertTrue(free < next.height(), "na página " + (i + 1) + " cabia " + next.item());
        }
        fitsThePaper(flow);
    }

    @Test
    void materialsUseTheEndOfTheLeftPageAndTheViewFacesThem() {
        // Unidades: o fim do texto, o cabo e a lista de materiais na página 3; a vista inteira na 4, de frente
        PageFlow<String> flow = new PageFlow<>();
        lines(flow, FIRST_PAGE_LINES + PAGE_LINES + 3);
        flow.block("cabo", PageFlow.RECIPE);
        flow.structure("materiais", PageFlow.materialsHeight(4), box -> "vista " + box, false);
        assertEquals(4, flow.pages().size());
        assertEquals(List.of("cabo", "materiais"), page(flow, 2).subList(3, 5));
        assertEquals(List.of("vista " + (PageFlow.BOTTOM - PageFlow.TOP - PageFlow.VIEW_TITLE)), page(flow, 3));
        fitsThePaper(flow);
    }

    @Test
    void viewAndMaterialsShareAPageWhenTheRecipesFillTheOther() {
        // Montagem: câmara e reator enchem a página 3; a vista e a lista dividem a 4 (antes iam para a 5 e a 6)
        PageFlow<String> flow = new PageFlow<>();
        lines(flow, FIRST_PAGE_LINES + PAGE_LINES);
        flow.block("câmara", PageFlow.RECIPE);
        flow.block("reator", PageFlow.RECIPE);
        flow.structure("materiais", PageFlow.materialsHeight(2), box -> "vista " + box, true);
        assertEquals(4, flow.pages().size());
        assertEquals(List.of("câmara", "reator"), page(flow, 2));
        assertEquals(2, page(flow, 3).size());
        assertTrue(page(flow, 3).getFirst().startsWith("vista"));
        assertEquals("materiais", page(flow, 3).getLast());
        fitsThePaper(flow);
    }

    @Test
    void materialsNeverWaitAloneOnARightPage() {
        // numa página da direita, a lista só fica antes da vista se a vista couber embaixo dela
        PageFlow<String> flow = new PageFlow<>();
        lines(flow, FIRST_PAGE_LINES + 4);
        flow.block("receita", PageFlow.RECIPE);
        flow.structure("materiais", PageFlow.materialsHeight(6), box -> "vista " + box, true);
        int materials = -1;
        int view = -1;
        for (int i = 0; i < flow.pages().size(); i++) {
            if (page(flow, i).contains("materiais")) materials = i;
            if (page(flow, i).stream().anyMatch(item -> item.startsWith("vista"))) view = i;
        }
        assertEquals(view / 2, materials / 2, "a lista e a vista ficaram em pares de páginas diferentes");
        fitsThePaper(flow);
    }

    @Test
    void twoRecipesWithLongNamesShareAPage() {
        // Reator a fluido: Porta de Fluido do Reator e Porta de Redstone do Reator, nomes em duas linhas
        PageFlow<String> flow = new PageFlow<>();
        lines(flow, FIRST_PAGE_LINES + PAGE_LINES);
        flow.block("porta de fluido", PageFlow.RECIPE + PageFlow.LINE);
        flow.block("porta de redstone", PageFlow.RECIPE + PageFlow.LINE);
        assertEquals(List.of("porta de fluido", "porta de redstone"), page(flow, 2));
        fitsThePaper(flow);
    }

    @Test
    void blankLineBetweenParagraphsDoesNotOpenAPage() {
        PageFlow<String> flow = new PageFlow<>();
        lines(flow, FIRST_PAGE_LINES);
        flow.line("branco", true);
        flow.line("segundo parágrafo", false);
        assertEquals(List.of("segundo parágrafo"), page(flow, 1));
    }
}
