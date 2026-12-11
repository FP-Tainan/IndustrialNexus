package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity;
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

/**
 * Bancada de circuitos ({@code circuit_table.obj} num modelo dividido em duas casas): a malha inteira desenhada pelo
 * mestre, como a prancheta, porque passa das duas casas e tem a luminária inclinada.
 */
public class CircuitTableRenderer implements BlockEntityRenderer<CircuitTableBlockEntity, CircuitTableRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/wooden_device/circuit_table.png");

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
    }

    private final ObjMesh table;

    public CircuitTableRenderer(BlockEntityRendererProvider.Context context) {
        this.table = ObjMesh.load(Steelworks.id("models/steelworks/circuit_table.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CircuitTableBlockEntity table, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(table, state, crumbling);
        state.facing = table.facing();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        // a malha tem a frente ao norte; os estados do IE giram como os modelos de bloco
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(180.0F - state.facing.toYRot())));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.table.draw(matrix, consumer, light));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
