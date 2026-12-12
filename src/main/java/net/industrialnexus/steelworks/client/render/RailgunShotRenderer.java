package net.industrialnexus.steelworks.client.render;

import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.industrialnexus.steelworks.entity.RailgunShot;
import net.industrialnexus.steelworks.item.railgun.RailgunProjectile;
import net.industrialnexus.steelworks.item.railgun.RailgunProjectiles;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;

/**
 * A vareta em voo ({@code RailgunShotRenderer}): uma barra de 2 por 0,1875, em anéis e faixas com as cores da munição
 * (cinza nas desconhecidas), apontada para onde o tiro vai. O IE a desenha só com cor e luz; aqui é a textura branca
 * tingida, com a luz do lugar.
 */
public class RailgunShotRenderer extends EntityRenderer<RailgunShot, RailgunShotRenderer.State> {
    private static final RailgunProjectile.RenderColors DEFAULT_COLOURS = new RailgunProjectile.RenderColors(6842472, 10790052, 10790052, 10790052, 6842472);

    public static class State extends ArrowRenderState {
        public RailgunProjectile.RenderColors colours = DEFAULT_COLOURS;
        public int light;
    }

    public RailgunShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RailgunShot entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.xRot = entity.getXRot(partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.colours = colours(entity.ammo());
        state.light = state.lightCoords;
    }

    static RailgunProjectile.RenderColors colours(ItemStack ammo) {
        if (!ammo.isEmpty() && RailgunProjectiles.get(ammo) instanceof RailgunProjectile.Standard standard && standard.colours() != null) {
            return standard.colours();
        }
        return DEFAULT_COLOURS;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, state.yRot - 90.0F);
        pose.rotateDegrees(Axis.ZP, state.xRot);
        RailgunProjectile.RenderColors colours = state.colours;
        int light = state.light;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(BlueprintDrawing.WHITE),
                (matrix, consumer) -> draw(matrix.pose(), consumer, colours, light));
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    /** {@code renderRailgunProjectile}, já em escala de 1/4 e recuada 0,85 do comprimento. */
    public static void draw(Matrix4f base, VertexConsumer consumer, RailgunProjectile.RenderColors colours, int light) {
        Matrix4f matrix = new Matrix4f(base).scale(0.25F).translate(-2.0F * 0.85F, 0.0F, 0.0F);
        float height = 0.1875F;
        float halfWidth = height / 2.0F;
        float length = 2.0F;
        int colWidth = colours.gradientLength();
        int colLength = colours.ringCount();
        float widthStep = height / colWidth;
        float lengthStep = length / colLength;
        for (int i = 0; i < colWidth; i++) {
            int rgb = colours.front(i);
            vertex(consumer, matrix, 0.0F, height, -halfWidth + widthStep * i, rgb, light);
            vertex(consumer, matrix, 0.0F, 0.0F, -halfWidth + widthStep * i, rgb, light);
            vertex(consumer, matrix, 0.0F, 0.0F, -halfWidth + widthStep * (i + 1), rgb, light);
            vertex(consumer, matrix, 0.0F, height, -halfWidth + widthStep * (i + 1), rgb, light);
            rgb = colours.back(i);
            vertex(consumer, matrix, length, 0.0F, -halfWidth + widthStep * i, rgb, light);
            vertex(consumer, matrix, length, height, -halfWidth + widthStep * i, rgb, light);
            vertex(consumer, matrix, length, height, -halfWidth + widthStep * (i + 1), rgb, light);
            vertex(consumer, matrix, length, 0.0F, -halfWidth + widthStep * (i + 1), rgb, light);
        }
        for (int i = 0; i < colLength; i++) {
            int rgb = colours.ring(i, 0);
            vertex(consumer, matrix, lengthStep * i, 0.0F, -halfWidth, rgb, light);
            vertex(consumer, matrix, lengthStep * i, height, -halfWidth, rgb, light);
            vertex(consumer, matrix, lengthStep * (i + 1), height, -halfWidth, rgb, light);
            vertex(consumer, matrix, lengthStep * (i + 1), 0.0F, -halfWidth, rgb, light);
            rgb = colours.ring(i, colWidth - 1);
            vertex(consumer, matrix, lengthStep * i, height, halfWidth, rgb, light);
            vertex(consumer, matrix, lengthStep * i, 0.0F, halfWidth, rgb, light);
            vertex(consumer, matrix, lengthStep * (i + 1), 0.0F, halfWidth, rgb, light);
            vertex(consumer, matrix, lengthStep * (i + 1), height, halfWidth, rgb, light);
        }
        for (int i = 0; i < colLength; i++) {
            for (int j = 0; j < colWidth; j++) {
                int rgb = colours.ring(i, j);
                vertex(consumer, matrix, lengthStep * (i + 1), height, -halfWidth + widthStep * j, rgb, light);
                vertex(consumer, matrix, lengthStep * i, height, -halfWidth + widthStep * j, rgb, light);
                vertex(consumer, matrix, lengthStep * i, height, -halfWidth + widthStep * (j + 1), rgb, light);
                vertex(consumer, matrix, lengthStep * (i + 1), height, -halfWidth + widthStep * (j + 1), rgb, light);
                vertex(consumer, matrix, lengthStep * i, 0.0F, -halfWidth + widthStep * j, rgb, light);
                vertex(consumer, matrix, lengthStep * (i + 1), 0.0F, -halfWidth + widthStep * j, rgb, light);
                vertex(consumer, matrix, lengthStep * (i + 1), 0.0F, -halfWidth + widthStep * (j + 1), rgb, light);
                vertex(consumer, matrix, lengthStep * i, 0.0F, -halfWidth + widthStep * (j + 1), rgb, light);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z, int rgb, int light) {
        consumer.addVertex(matrix, x, y, z).setColor(0xFF000000 | rgb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(0.0F, 1.0F, 0.0F);
    }
}
