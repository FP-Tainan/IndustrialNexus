package net.industrialnexus.steelworks.client.render;

import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.RevolverShot;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * O tiro em voo ({@code RevolvershotRenderer}): três chapinhas cruzadas da textura da bala, sempre acesas, viradas para
 * onde o tiro vai. Serve também ao sinalizador, ao teleguiado e aos tiros da matilha, como no IE.
 */
public class RevolverShotRenderer<T extends RevolverShot> extends EntityRenderer<T, ArrowRenderState> {
    public static final Identifier TEXTURE = Steelworks.id("textures/entity/steelworks/bullet.png");
    private static final int FULL_BRIGHT = 0xF000F0;
    /** As três chapinhas do IE: x, y, z, u, v de cada canto. */
    private static final float[][] QUADS = {
            {0, 0, -.25F, .15625F, .3125F}, {0, 0, .25F, 0, .3125F}, {0, .5F, .25F, 0, .15625F}, {0, .5F, -.25F, .15625F, .15625F},
            {.375F, .125F, 0, .25F, .15625F}, {0, .125F, 0, 0, .15625F}, {0, .375F, 0, 0, 0}, {.375F, .375F, 0, .25F, 0},
            {.375F, .25F, -.25F, .25F, .15625F}, {0, .25F, -.25F, 0, .15625F}, {0, .25F, .25F, 0, 0}, {.375F, .25F, .25F, .25F, 0}
    };

    public RevolverShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ArrowRenderState createRenderState() {
        return new ArrowRenderState();
    }

    @Override
    public void extractRenderState(T entity, ArrowRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.xRot = entity.getXRot(partialTicks);
        state.yRot = entity.getYRot(partialTicks);
    }

    @Override
    public void submit(ArrowRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, state.yRot - 90.0F);
        pose.rotateDegrees(Axis.ZP, state.xRot);
        pose.scale(0.25F, 0.25F, 0.25F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(TEXTURE), (matrix, consumer) -> draw(matrix.pose(), consumer));
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    private static void draw(Matrix4f matrix, VertexConsumer consumer) {
        for (float[] v : QUADS) {
            consumer.addVertex(matrix, v[0], v[1], v[2]).setColor(-1).setUv(v[3], v[4]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
        }
    }
}
