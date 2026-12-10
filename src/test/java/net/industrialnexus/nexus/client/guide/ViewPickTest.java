package net.industrialnexus.nexus.client.guide;

import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A mira do mouse na vista em 3D do livro: o nome que aparece tem de ser o do bloco desenhado ali. */
class ViewPickTest {
    private static final float SCALE = 20.0F;
    private static final ViewPick.Boxes CUBE = (x, y, z) -> List.of(ViewPick.Box.FULL);

    private static ViewPick.Boxes only(int bx, int by, int bz) {
        return (x, y, z) -> x == bx && y == by && z == bz ? List.of(ViewPick.Box.FULL) : null;
    }

    @Test
    void theBlockDrawnUnderTheMouseIsTheOnePicked() {
        // ida e volta: o meio de cada bloco vai para a tela pelo giro do desenho, e a mira ali acha o mesmo bloco
        for (float yaw : new float[]{0, 37, 90, 225, 300}) {
            for (float pitch : new float[]{-10, 0, 30, 60, 90}) {
                Quaternionf rotation = ViewPick.rotation(yaw, pitch);
                for (int x = 0; x < 3; x++) {
                    for (int y = 0; y < 3; y++) {
                        for (int z = 0; z < 3; z++) {
                            float[] screen = ViewPick.project(3, 3, 3, rotation, SCALE, x + 0.5F, y + 0.5F, z + 0.5F);
                            int[] hit = ViewPick.pick(3, 3, 3, 3, rotation, SCALE, screen[0], screen[1], only(x, y, z));
                            assertArrayEquals(new int[]{x, y, z}, hit, "rumo " + yaw + ", inclinação " + pitch);
                        }
                    }
                }
            }
        }
    }

    @Test
    void theNearestBlockWins() {
        // de frente (quem olha fica ao norte), o meio de um cubo 3×3×3 é a face norte; de cima, a camada de cima
        assertArrayEquals(new int[]{1, 1, 0}, ViewPick.pick(3, 3, 3, 3, ViewPick.rotation(0, 0), SCALE, 0, 0, CUBE));
        assertArrayEquals(new int[]{1, 2, 1}, ViewPick.pick(3, 3, 3, 3, ViewPick.rotation(0, 90), SCALE, 0, 0, CUBE));
        // com só duas camadas à mostra, a de cima não conta
        assertArrayEquals(new int[]{1, 1, 1}, ViewPick.pick(3, 3, 3, 2, ViewPick.rotation(0, 90), SCALE, 0, 0, CUBE));
    }

    @Test
    void airShowsNothing() {
        assertNull(ViewPick.pick(3, 3, 3, 3, ViewPick.rotation(225, 30), SCALE, 200, 200, CUBE));
        assertNull(ViewPick.pick(1, 1, 1, 1, ViewPick.rotation(225, 30), SCALE, 0, 0, (x, y, z) -> null));
    }

    @Test
    void thinBlocksAreHitOnlyWhereTheyAreDrawn() {
        // um cabo fino no meio da casa: o canto da casa é ar
        ViewPick.Boxes cable = (x, y, z) -> List.of(new ViewPick.Box(0.375F, 0.375F, 0.375F, 0.625F, 0.625F, 0.625F));
        Quaternionf front = ViewPick.rotation(0, 0);
        assertArrayEquals(new int[]{0, 0, 0}, ViewPick.pick(1, 1, 1, 1, front, SCALE, 0, 0, cable));
        assertNull(ViewPick.pick(1, 1, 1, 1, front, SCALE, 0.4F * SCALE, 0.4F * SCALE, cable));
    }

    @Test
    void theStartingViewMatchesThePhoto() {
        // na foto da primeira instalação (rumo 225, inclinação 30) o triturador, na ponta leste, fica em cima à
        // direita, e o gerador, na ponta oeste, embaixo à esquerda
        Quaternionf rotation = ViewPick.rotation(225, 30);
        float[] east = ViewPick.project(5, 1, 1, rotation, SCALE, 4.5F, 0.5F, 0.5F);
        float[] west = ViewPick.project(5, 1, 1, rotation, SCALE, 0.5F, 0.5F, 0.5F);
        assertTrue(east[0] > 0 && east[1] < 0, "o leste deveria ir para cima e para a direita");
        assertTrue(west[0] < 0 && west[1] > 0, "o oeste deveria ir para baixo e para a esquerda");
    }
}
