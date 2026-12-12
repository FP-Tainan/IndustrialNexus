package net.industrialnexus.steelworks.client.render;

import org.jetbrains.annotations.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.SawbladeShot;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/**
 * O disco de serra em voo ({@code SawbladeRenderer}): a lâmina da malha da serra circular, a 3/4, deitada no rumo do
 * tiro e girando uma volta a cada 10 tiques enquanto não crava.
 */
public class SawbladeShotRenderer extends EntityRenderer<SawbladeShot, SawbladeShotRenderer.State> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/buzzsaw.obj");
    private @Nullable ObjMesh blade;

    public static class State extends ArrowRenderState {
        public boolean inGround;
    }

    public SawbladeShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private ObjMesh blade() {
        if (this.blade == null) this.blade = ObjMesh.loadGroups(MESH).get("blade");
        return this.blade;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SawbladeShot entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.xRot = entity.getXRot(partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.inGround = entity.inGround();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        ObjMesh mesh = blade();
        if (mesh != null) {
            pose.pushPose();
            pose.scale(0.75F, 0.75F, 0.75F);
            pose.rotateDegrees(Axis.YP, state.yRot - 90.0F);
            pose.rotateDegrees(Axis.ZP, state.xRot);
            if (!state.inGround) pose.rotateDegrees(Axis.YP, state.ageInTicks % 10.0F / 10.0F * 360.0F);
            int light = state.lightCoords;
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(SWItems.SAWBLADE.get().texture()),
                    (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            pose.popPose();
        }
        super.submit(state, pose, collector, camera);
    }
}
