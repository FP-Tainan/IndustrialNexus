package net.industrialnexus.machines.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.machines.IndustrialMachines;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Slime vanilla com a textura rosa, inclusive na casca translúcida (a camada vanilla usa a textura verde fixa). */
public class PinkSlimeRenderer extends SlimeRenderer {
    public static final Identifier TEXTURE = IndustrialMachines.id("textures/entity/pink_slime.png");

    public PinkSlimeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.layers.clear();
        addLayer(new OuterLayer(this, context.getModelSet()));
    }

    @Override
    public Identifier getTextureLocation(SlimeRenderState state) {
        return TEXTURE;
    }

    private static final class OuterLayer extends RenderLayer<SlimeRenderState, SlimeModel> {
        private final SlimeModel model;

        OuterLayer(RenderLayerParent<SlimeRenderState, SlimeModel> parent, EntityModelSet models) {
            super(parent);
            this.model = new SlimeModel(models.bakeLayer(ModelLayers.SLIME_OUTER));
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SlimeRenderState state, float yRot, float xRot) {
            boolean outlineOnly = state.appearsGlowing() && state.isInvisible;
            if (state.isInvisible && !outlineOnly) return;
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
            collector.order(1).submitModel(this.model, state, poseStack,
                    outlineOnly ? RenderTypes.outline(TEXTURE) : RenderTypes.entityTranslucent(TEXTURE),
                    light, overlay, state.outlineColor, null);
        }
    }
}
