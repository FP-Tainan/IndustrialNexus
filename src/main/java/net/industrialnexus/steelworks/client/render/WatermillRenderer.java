package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.WatermillBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/** Roda d'água ({@code WatermillRenderer}): a malha inteira, desenhada pelo centro, girando em volta do eixo. */
public class WatermillRenderer implements BlockEntityRenderer<WatermillBlockEntity, WatermillRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/wooden_device/watermill.png");

    public static final class State extends BlockEntityRenderState {
        boolean xAxis;
        float angle;
    }

    private final ObjMesh mesh;

    public WatermillRenderer(BlockEntityRendererProvider.Context context) {
        this.mesh = ObjMesh.load(Steelworks.id("models/steelworks/watermill.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WatermillBlockEntity wheel, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(wheel, state, crumbling);
        state.xAxis = wheel.facing().getAxis() == Direction.Axis.X;
        state.angle = (float) (Math.PI * 2 * (wheel.rotation() + partialTick * wheel.speed()));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (state.xAxis) pose.rotate(new Quaternionf().rotateY((float) (Math.PI / 2)));
        pose.rotate(new Quaternionf().rotateZ(state.angle));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.mesh.draw(matrix, consumer, light));
        pose.popPose();
    }

    /** A roda passa do bloco duas casas e meia para cada lado. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
