package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.SampleDrillBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * A broca do meio da sonda ({@code SampleDrillRenderer}): durante a sondagem gira 22,5° por batida e desce até 2,8
 * blocos no meio do caminho, voltando a subir na segunda metade.
 */
public class SampleDrillRenderer implements BlockEntityRenderer<SampleDrillBlockEntity, SampleDrillRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/metal_device/coresample_drill.png");

    public static final class State extends BlockEntityRenderState {
        int process;
        float partial;
        boolean running;
    }

    private final ObjMesh drill;

    public SampleDrillRenderer(BlockEntityRendererProvider.Context context) {
        this.drill = ObjMesh.load(Steelworks.id("models/steelworks/core_drill_center.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SampleDrillBlockEntity drill, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(drill, state, crumbling);
        state.process = drill.process;
        state.running = drill.isRunning();
        state.partial = partialTick;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        int max = SampleDrillBlockEntity.TOTAL_TIME;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (state.process > 0 && state.process < max) {
            float current = state.process + (state.running ? state.partial : 0);
            pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(current * 22.5F % 360F)));
            float push = state.process / (float) max;
            if (state.process > max / 2) push = 1 - push;
            pose.translate(0, -2.8F * push, 0);
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.drill.draw(matrix, consumer, light));
        pose.popPose();
    }

    /** A broca desce chão adentro: sem isto some quando a parte de baixo sai da tela. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
