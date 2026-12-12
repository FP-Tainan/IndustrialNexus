package net.industrialnexus.steelworks.client.wire;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.wire.Connection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Os fios ({@code ConnectionRenderer} do IE): 16 pedaços pela catenária, cada um com duas fitas em cruz (uma deitada,
 * uma em pé), as duas com frente e verso, na cor do tipo sobre a textura {@code wire} inteira. A luz de cada ponta do
 * pedaço é a do bloco onde ela está.
 *
 * <p>No IE o fio é geometria do chunk; aqui é desenhado a cada quadro, a partir dos pedaços guardados por ligação.
 */
public final class WireRenderer {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/wire.png");
    private static final int SEGMENTS = 16;
    private static final float[][] UV = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
    private static final Map<Connection, List<Vertex>> CACHE = new HashMap<>();

    private WireRenderer() {}

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(WireRenderer::render);
    }

    public static void clear() {
        CACHE.clear();
    }

    /** Esquece os pedaços das ligações que saíram. */
    static void retain() {
        CACHE.keySet().retainAll(ClientWires.all());
    }

    private static void render(LevelSubmitContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || ClientWires.all().isEmpty()) return;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        double reach = (minecraft.options.getEffectiveRenderDistance() + 1) * 16.0;
        RenderType type = RenderTypes.entitySolid(TEXTURE);
        PoseStack pose = context.poseStack();
        for (Connection connection : ClientWires.all()) {
            BlockPos origin = connection.endA().pos();
            Vec3 start = Vec3.atLowerCornerOf(origin);
            if (start.distanceToSqr(camera) > reach * reach && Vec3.atLowerCornerOf(connection.endB().pos()).distanceToSqr(camera) > reach * reach) continue;
            List<Vertex> vertices = CACHE.computeIfAbsent(connection, WireRenderer::build);
            int[] light = new int[SEGMENTS + 1];
            for (int i = 0; i <= SEGMENTS; i++) {
                light[i] = LightCoordsUtil.getLightCoords(level, origin.offset(BlockPos.containing(connection.catenary().renderPoint(i))));
            }
            int color = 0xFF000000 | connection.type().color();
            pose.pushPose();
            pose.translate(start.x - camera.x, start.y - camera.y, start.z - camera.z);
            context.submitNodeCollector().submitCustomGeometry(pose, type, (matrix, out) -> draw(vertices, light, color, matrix, out));
            pose.popPose();
        }
    }

    private static void draw(List<Vertex> vertices, int[] light, int color, PoseStack.Pose matrix, VertexConsumer out) {
        for (Vertex v : vertices) {
            out.addVertex(matrix, v.x, v.y, v.z).setColor(color).setUv(v.u, v.v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light[v.segment + (v.start ? 0 : 1)]).setNormal(matrix, v.nx, v.ny, v.nz);
        }
    }

    /**
     * Um tubo pela curva com uma luz só ({@code ConnectionRenderer.renderConnection}), na pose dada: a antena e os cabos
     * da mochila acumuladora.
     */
    public static void submitTube(PoseStack pose, SubmitNodeCollector collector, Connection.CatenaryData catenary, double radius,
                                  int color, int light) {
        List<Vertex> vertices = build(catenary, radius);
        int[] lights = new int[SEGMENTS + 1];
        java.util.Arrays.fill(lights, light);
        int argb = 0xFF000000 | color;
        collector.submitCustomGeometry(pose, RenderTypes.entitySolid(TEXTURE), (matrix, out) -> draw(vertices, lights, argb, matrix, out));
    }

    /** {@code renderSectionForCache}, para a ligação inteira. */
    private static List<Vertex> build(Connection connection) {
        return build(connection.catenary(), connection.type().renderDiameter() / 2.0);
    }

    private static List<Vertex> build(Connection.CatenaryData catenary, double radius) {
        List<Vertex> vertices = new ArrayList<>(SEGMENTS * 16);
        for (int i = 0; i < SEGMENTS; i++) {
            Vec3 start = catenary.renderPoint(i);
            Vec3 end = catenary.renderPoint(i + 1);
            Vec3 horNormal = catenary.vertical() ? new Vec3(1.0, 0.0, 0.0)
                    : new Vec3(-catenary.delta().z, 0.0, catenary.delta().x).normalize();
            Vec3 verticalNormal = start.subtract(end).cross(horNormal).normalize();
            quad(vertices, i, start, end, horNormal.scale(radius), verticalNormal);
            quad(vertices, i, start, end, verticalNormal.scale(-radius), horNormal);
        }
        return vertices;
    }

    /** {@code renderBidirectionalQuad}: a fita de frente e de verso (ordem invertida, normal virada). */
    private static void quad(List<Vertex> out, int segment, Vec3 start, Vec3 end, Vec3 radius, Vec3 normal) {
        Vec3[] corners = {start.add(radius), end.add(radius), end.subtract(radius), start.subtract(radius)};
        for (int i = 0; i < 4; i++) out.add(new Vertex(segment, corners[i], UV[i], normal, i == 0 || i == 3));
        for (int i = 3; i >= 0; i--) out.add(new Vertex(segment, corners[i], UV[i], normal.scale(-1.0), i == 0 || i == 3));
    }

    private record Vertex(int segment, float x, float y, float z, float u, float v, float nx, float ny, float nz, boolean start) {
        Vertex(int segment, Vec3 pos, float[] uv, Vec3 normal, boolean start) {
            this(segment, (float) pos.x, (float) pos.y, (float) pos.z, uv[0], uv[1], (float) normal.x, (float) normal.y, (float) normal.z, start);
        }
    }
}
