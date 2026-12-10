package net.industrialnexus.nexus.client.guide;

import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

import java.util.List;

/**
 * As contas da vista em 3D do livro: o giro que o {@link StructureRenderer} usa para desenhar e o caminho de
 * volta, do ponto da tela até o bloco que está ali, o mais perto de quem olha. Nada do Minecraft aqui (só JOML),
 * para a prova JUnit conferir a mira contra o próprio giro do desenho.
 *
 * <p>Na vista, um ponto da estrutura vai para a tela assim: tira-se o meio da estrutura, aplica-se
 * {@link #rotation}, e a tela fica em {@code meio − escala · (x, y)}: o meio giro em Z do desenho troca o sinal dos
 * dois. Quem olha está no Z negativo desse espaço girado, olhando para o Z positivo.
 */
public final class ViewPick {
    /** Uma caixa de um bloco, de 0 a 1 dentro dele. */
    public record Box(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        public static final Box FULL = new Box(0, 0, 0, 1, 1, 1);
    }

    /** As caixas do bloco numa casa da estrutura; vazia (ou nula) é ar. */
    @FunctionalInterface
    public interface Boxes {
        List<Box> at(int x, int y, int z);
    }

    private ViewPick() {}

    /** O giro da vista: a inclinação (negativa, para o topo deitar para a frente) depois do rumo. */
    public static Quaternionf rotation(float yaw, float pitch) {
        return new Quaternionf().rotationX((float) Math.toRadians(-pitch)).rotateY((float) Math.toRadians(yaw));
    }

    /** Onde o canto (x, y, z) da estrutura cai na tela, contado do meio da vista (para as provas). */
    public static float[] project(int sizeX, int sizeY, int sizeZ, Quaternionfc rotation, float scale, float x, float y, float z) {
        Vector3f point = rotation.transform(new Vector3f(x - sizeX / 2.0F, y - sizeY / 2.0F, z - sizeZ / 2.0F));
        return new float[]{-scale * point.x, -scale * point.y};
    }

    /**
     * O bloco debaixo do ponto da tela, só entre as camadas à mostra.
     *
     * @param dx distância do mouse ao meio da vista, para a direita
     * @param dy distância do mouse ao meio da vista, para baixo
     * @return {x, y, z} da casa, ou {@code null} se ali só há ar
     */
    public static int[] pick(int sizeX, int sizeY, int sizeZ, int layers, Quaternionfc rotation, float scale,
                             float dx, float dy, Boxes boxes) {
        Vector3f origin = rotation.transformInverse(new Vector3f(-dx / scale, -dy / scale, -1000.0F))
                .add(sizeX / 2.0F, sizeY / 2.0F, sizeZ / 2.0F);
        Vector3f direction = rotation.transformInverse(new Vector3f(0.0F, 0.0F, 1.0F));
        int[] best = null;
        float nearest = Float.POSITIVE_INFINITY;
        for (int y = 0; y < Math.min(layers, sizeY); y++) {
            for (int z = 0; z < sizeZ; z++) {
                for (int x = 0; x < sizeX; x++) {
                    List<Box> shape = boxes.at(x, y, z);
                    if (shape == null) continue;
                    for (Box box : shape) {
                        float hit = hit(origin, direction, x + box.minX(), y + box.minY(), z + box.minZ(),
                                x + box.maxX(), y + box.maxY(), z + box.maxZ());
                        if (hit < nearest) {
                            nearest = hit;
                            best = new int[]{x, y, z};
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Distância ao longo do raio até entrar na caixa (método das placas), ou infinito se não acerta. */
    private static float hit(Vector3f origin, Vector3f direction, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        float near = Float.NEGATIVE_INFINITY;
        float far = Float.POSITIVE_INFINITY;
        float[] o = {origin.x, origin.y, origin.z};
        float[] d = {direction.x, direction.y, direction.z};
        float[] min = {minX, minY, minZ};
        float[] max = {maxX, maxY, maxZ};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(d[axis]) < 1.0E-7F) {
                if (o[axis] < min[axis] || o[axis] > max[axis]) return Float.POSITIVE_INFINITY;
                continue;
            }
            float t1 = (min[axis] - o[axis]) / d[axis];
            float t2 = (max[axis] - o[axis]) / d[axis];
            near = Math.max(near, Math.min(t1, t2));
            far = Math.min(far, Math.max(t1, t2));
        }
        return near <= far && far >= 0.0F ? near : Float.POSITIVE_INFINITY;
    }
}
