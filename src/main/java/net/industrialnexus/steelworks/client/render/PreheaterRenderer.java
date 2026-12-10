package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.PreheaterBlock;
import net.industrialnexus.steelworks.block.entity.PreheaterBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/** Hélice do pré-aquecedor ({@code BlastFurnacePreheaterRenderer}): gira 20° por batida enquanto ele está aceso. */
public class PreheaterRenderer implements BlockEntityRenderer<PreheaterBlockEntity, PreheaterRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/metal_device/blast_furnace_preheater.png");

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        float angle;
    }

    private final ObjMesh fan;

    public PreheaterRenderer(BlockEntityRendererProvider.Context context) {
        this.fan = ObjMesh.load(Steelworks.id("models/steelworks/blastfurnace_fan.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PreheaterBlockEntity heater, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(heater, state, crumbling);
        BlockState block = heater.getBlockState();
        state.facing = block.getBlock() instanceof PreheaterBlock ? block.getValue(PreheaterBlock.FACING) : Direction.NORTH;
        state.angle = heater.angle + PreheaterBlockEntity.ANGLE_PER_TICK * (heater.isActive() ? partialTick : 0.0F);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(180.0F - state.facing.toYRot())));
        pose.rotate(new Quaternionf().rotateZ(state.angle));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.fan.draw(matrix, consumer, light));
        pose.popPose();
    }
}
