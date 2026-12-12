package net.industrialnexus.steelworks.client.render;

import org.jetbrains.annotations.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.steelworks.entity.ChemthrowerShot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.LightCoordsUtil;

/**
 * A gota em voo ({@code ChemthrowerShotRenderer} do IE): um quadradinho de frente para a câmara, com um quarto da
 * textura parada do fluido, tingido com a cor dele. Acesa, brilha.
 */
public class ChemthrowerShotRenderer extends EntityRenderer<ChemthrowerShot, ChemthrowerShotRenderer.State> {
    public static class State extends EntityRenderState {
        public @Nullable TextureAtlasSprite sprite;
        public int colour = -1;
    }

    public ChemthrowerShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ChemthrowerShot entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        FluidVariant fluid = entity.fluid();
        if (fluid.isBlank()) {
            state.sprite = null;
            return;
        }
        state.sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.getFluid().defaultFluidState())
                .stillMaterial().sprite();
        state.colour = 0xFF000000 | FluidVariantRendering.getColor(fluid);
        // a luz da gota por cima da do lugar
        int light = state.lightCoords;
        state.lightCoords = LightCoordsUtil.pack(Math.max(entity.brightness(), LightCoordsUtil.block(light)), LightCoordsUtil.sky(light));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        TextureAtlasSprite sprite = state.sprite;
        if (sprite != null) {
            pose.pushPose();
            pose.rotate(camera.orientation);
            pose.scale(0.25F, 0.25F, 0.25F);
            int colour = state.colour;
            int light = state.lightCoords;
            collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) -> {
                vertex(consumer, matrix, -0.25F, -0.25F, sprite.getU(0.25F), sprite.getV(0.25F), colour, light);
                vertex(consumer, matrix, 0.25F, -0.25F, sprite.getU(0.0F), sprite.getV(0.25F), colour, light);
                vertex(consumer, matrix, 0.25F, 0.25F, sprite.getU(0.0F), sprite.getV(0.0F), colour, light);
                vertex(consumer, matrix, -0.25F, 0.25F, sprite.getU(0.25F), sprite.getV(0.0F), colour, light);
            });
            pose.popPose();
        }
        super.submit(state, pose, collector, camera);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v, int colour, int light) {
        consumer.addVertex(pose, x, y, 0.0F).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
