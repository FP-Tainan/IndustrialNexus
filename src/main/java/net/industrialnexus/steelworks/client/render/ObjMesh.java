package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Malha de um {@code .obj} do IE, lida como o carregador do NeoForge lê com {@code flip_v}: v de cabeça para baixo,
 * cada face vira um quadrilátero (triângulo repete o último canto). Desenhada com a textura inteira, sem atlas.
 */
public final class ObjMesh {
    /** Por canto: x, y, z, u, v, nx, ny, nz. Quatro cantos por face. */
    private static final int STRIDE = 8;
    private final float[] vertices;

    private ObjMesh(float[] vertices) {
        this.vertices = vertices;
    }

    /** A malha inteira, todos os objetos juntos. */
    public static ObjMesh load(Identifier location) {
        List<Float> all = new ArrayList<>();
        for (List<Float> group : read(location).values()) all.addAll(group);
        return of(all);
    }

    /** Cada objeto ({@code o}) da malha à parte, pelo nome; o IE mostra ou esconde objetos conforme o estado. */
    public static Map<String, ObjMesh> loadGroups(Identifier location) {
        Map<String, ObjMesh> groups = new LinkedHashMap<>();
        read(location).forEach((name, group) -> groups.put(name, of(group)));
        return groups;
    }

    /** A malha separada por material ({@code usemtl}): cada um vai com a sua textura. */
    public static Map<String, ObjMesh> loadMaterials(Identifier location) {
        Map<String, ObjMesh> materials = new LinkedHashMap<>();
        read(location, MATERIALS).forEach((name, group) -> materials.put(name, of(group)));
        return materials;
    }

    /**
     * Cada objeto separado também por material, com a chave {@code objeto/material}: o vidro da envasadora usa a mesma
     * textura do corpo e só ele vai translúcido.
     */
    public static Map<String, ObjMesh> loadObjectMaterials(Identifier location) {
        Map<String, ObjMesh> parts = new LinkedHashMap<>();
        read(location, BOTH).forEach((name, group) -> parts.put(name, of(group)));
        return parts;
    }

    private static final int OBJECTS = 0, MATERIALS = 1, BOTH = 2;

    private static ObjMesh of(List<Float> out) {
        float[] vertices = new float[out.size()];
        for (int i = 0; i < vertices.length; i++) vertices[i] = out.get(i);
        return new ObjMesh(vertices);
    }

    private static Map<String, List<Float>> read(Identifier location) {
        return read(location, OBJECTS);
    }

    /** Agrupa as faces por objeto ({@code o}/{@code g}), por material ({@code usemtl}) ou pelos dois. */
    private static Map<String, List<Float>> read(Identifier location, int mode) {
        String object = "", material = "";
        List<float[]> positions = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        Map<String, List<Float>> groups = new LinkedHashMap<>();
        List<Float> out = groups.computeIfAbsent("", k -> new ArrayList<>());
        // duas voltas: as malhas do IE às vezes citam vértices e coordenadas de textura que só vêm depois (serraria)
        List<String[]> lines = new ArrayList<>();
        try (BufferedReader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(location).openAsReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.trim().split("\\s+");
                switch (parts[0]) {
                    case "v" -> positions.add(new float[]{Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Float.parseFloat(parts[3])});
                    case "vt" -> uvs.add(new float[]{Float.parseFloat(parts[1]), 1.0F - Float.parseFloat(parts[2])});
                    case "o", "g", "usemtl", "f" -> lines.add(parts);
                    default -> {}
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("malha " + location, e);
        }
        for (String[] parts : lines) {
            switch (parts[0]) {
                case "o", "g" -> {
                    object = parts.length > 1 ? parts[1] : "";
                    if (mode != MATERIALS) out = groups.computeIfAbsent(mode == BOTH ? object + "/" + material : object, k -> new ArrayList<>());
                }
                case "usemtl" -> {
                    material = parts.length > 1 ? parts[1] : "";
                    if (mode != OBJECTS) out = groups.computeIfAbsent(mode == BOTH ? object + "/" + material : material, k -> new ArrayList<>());
                }
                case "f" -> face(parts, positions, uvs, out);
                default -> {}
            }
        }
        groups.values().removeIf(List::isEmpty);
        return groups;
    }

    private static void face(String[] parts, List<float[]> positions, List<float[]> uvs, List<Float> out) {
        int count = parts.length - 1;
        float[][] p = new float[count][];
        float[][] t = new float[count][];
        for (int i = 0; i < count; i++) {
            String[] ids = parts[i + 1].split("/");
            p[i] = positions.get(Integer.parseInt(ids[0]) - 1);
            t[i] = ids.length > 1 && !ids[1].isEmpty() ? uvs.get(Integer.parseInt(ids[1]) - 1) : new float[2];
        }
        // leque de quadriláteros: 0, i, i+1, i+2 (o último repete quando falta canto)
        for (int i = 1; i + 1 < count; i += 2) {
            int[] corners = {0, i, i + 1, Math.min(i + 2, count - 1)};
            float[] a = p[corners[0]], b = p[corners[1]], c = p[corners[2]];
            float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
            float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
            float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (length > 0) {
                nx /= length;
                ny /= length;
                nz /= length;
            }
            for (int corner : corners) {
                out.add(p[corner][0]);
                out.add(p[corner][1]);
                out.add(p[corner][2]);
                out.add(t[corner][0]);
                out.add(t[corner][1]);
                out.add(nx);
                out.add(ny);
                out.add(nz);
            }
        }
    }

    /** Como {@link #draw}, com o v levado a uma faixa da textura: um quadro de uma tira animada (a esteira da prensa). */
    public void draw(PoseStack.Pose pose, VertexConsumer consumer, int light, float vScale, float vOffset) {
        float[] v = this.vertices;
        for (int i = 0; i < v.length; i += STRIDE) {
            consumer.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor(-1).setUv(v[i + 3], vOffset + v[i + 4] * vScale)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }

    /**
     * Como {@link #draw}, com a textura trocada por uma figura do atlas ({@code getTextureReplacement} do IE): o uv da
     * malha, de 0 a 1, cai dentro de {@code u0..u1} e {@code v0..v1}.
     */
    public void draw(PoseStack.Pose pose, VertexConsumer consumer, int light, float u0, float u1, float v0, float v1) {
        float[] v = this.vertices;
        for (int i = 0; i < v.length; i += STRIDE) {
            consumer.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor(-1).setUv(u0 + v[i + 3] * (u1 - u0), v0 + v[i + 4] * (v1 - v0))
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }

    public boolean isEmpty() {
        return this.vertices.length == 0;
    }

    /**
     * Só o que o modelo de bloco da 26.4 não desenha: os quadriláteros fora dos planos de eixo e os que, retos, não são
     * retângulos alinhados (a escora do suporte da sirene). O mesmo critério do gerador ({@code objSloped} e
     * {@code objAxisRect}).
     */
    public ObjMesh sloped() {
        List<Float> out = new ArrayList<>();
        float[] v = this.vertices;
        for (int quad = 0; quad < v.length; quad += 4 * STRIDE) {
            float nx = Math.abs(v[quad + 5]), ny = Math.abs(v[quad + 6]), nz = Math.abs(v[quad + 7]);
            // o mesmo critério do gerador (objSloped): fora do eixo se outra componente passa de 1e-4 da maior
            float max = Math.max(nx, Math.max(ny, nz));
            int off = (nx > 1e-4F * max ? 1 : 0) + (ny > 1e-4F * max ? 1 : 0) + (nz > 1e-4F * max ? 1 : 0);
            if (off <= 1 && axisRect(v, quad, nx >= ny && nx >= nz ? 0 : ny >= nz ? 1 : 2)) continue;
            for (int i = quad; i < quad + 4 * STRIDE; i++) out.add(v[i]);
        }
        return of(out);
    }

    /** Os quatro cantos tomam só dois valores em cada um dos eixos do plano. */
    private static boolean axisRect(float[] v, int quad, int normalAxis) {
        for (int axis = 0; axis < 3; axis++) {
            if (axis == normalAxis) continue;
            java.util.Set<Integer> values = new java.util.HashSet<>();
            for (int corner = 0; corner < 4; corner++) values.add(Math.round(v[quad + corner * STRIDE + axis] * 1e4F));
            if (values.size() > 2) return false;
        }
        return true;
    }

    /** Como {@link #draw}, tingida ({@code getRenderColor} do IE): a cor multiplica a textura. */
    public void draw(PoseStack.Pose pose, VertexConsumer consumer, int light, int color) {
        float[] v = this.vertices;
        for (int i = 0; i < v.length; i += STRIDE) {
            consumer.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor(color).setUv(v[i + 3], v[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }

    /**
     * Tingida e com o V do OBJ cru, sem a virada da leitura: o {@code useAbsoluteUV} do IE, em que a coordenada da
     * malha vai direto para a textura de outro lugar (o pano do estandarte na mochila lê o rosto do escudo).
     */
    public void drawAbsoluteUv(PoseStack.Pose pose, VertexConsumer consumer, int light, int color) {
        float[] v = this.vertices;
        for (int i = 0; i < v.length; i += STRIDE) {
            consumer.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor(color).setUv(v[i + 3], 1.0F - v[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }

    public void draw(PoseStack.Pose pose, VertexConsumer consumer, int light) {
        float[] v = this.vertices;
        for (int i = 0; i < v.length; i += STRIDE) {
            consumer.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor(-1).setUv(v[i + 3], v[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }
}
