package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.FloodlightBlockEntity;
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
import org.joml.Quaternionf;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * O holofote inteiro ({@code FloodlightCallbacks} do IE): o pé virado para a face presa, o eixo girando em volta dele e
 * a cabeça (luz, tampa e vidro) também inclinada. O vidro vai translúcido; o resto, com a textura apagada ou acesa.
 */
public class FloodlightRenderer implements BlockEntityRenderer<FloodlightBlockEntity, FloodlightRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        Direction side = Direction.UP;
        Direction facing = Direction.NORTH;
        float rotX;
        float rotY;
        boolean active;
    }

    private static final Identifier OFF = Steelworks.id("textures/block/steelworks/metal_device/floodlight.png");
    private static final Identifier ON = Steelworks.id("textures/block/steelworks/metal_device/floodlight_on.png");
    private final Map<String, ObjMesh> groups;

    public FloodlightRenderer(BlockEntityRendererProvider.Context context) {
        this.groups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/floodlight.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FloodlightBlockEntity floodlight, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(floodlight, state, crumbling);
        state.side = floodlight.side();
        state.facing = floodlight.facing();
        state.rotX = floodlight.rotX();
        state.rotY = floodlight.rotY();
        state.active = floodlight.active();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Identifier texture = state.active ? ON : OFF;
        int light = state.lightCoords;
        this.groups.forEach((group, mesh) -> {
            pose.pushPose();
            transform(pose, group, state.side, state.facing, state.rotX, state.rotY);
            var type = group.equals("glass") ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
            collector.submitCustomGeometry(pose, type, (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            pose.popPose();
        });
    }

    /**
     * {@code applyTransformations}: a malha do IE é centrada na origem; vai para o meio do bloco, um oitavo para fora
     * da face presa, girada por guinada, arfagem e rolagem ({@code degreeToQuaterion}: guinada × rolagem × arfagem).
     */
    public static void transform(PoseStack pose, String group, Direction side, Direction facing, float rotX, float rotY) {
        double yaw = 0.0, pitch = 0.0, roll = 0.0;
        if (side.getAxis() == Direction.Axis.Y) {
            yaw = facing == Direction.SOUTH ? 180.0 : facing == Direction.WEST ? 90.0 : facing == Direction.EAST ? -90.0 : 0.0;
            if (side == Direction.DOWN) roll = 180.0;
        } else {
            if (side == Direction.NORTH) {
                pitch = 90.0;
                yaw = 180.0;
            }
            if (side == Direction.SOUTH) pitch = 90.0;
            if (side == Direction.WEST) {
                pitch = 90.0;
                yaw = -90.0;
            }
            if (side == Direction.EAST) {
                pitch = 90.0;
                yaw = 90.0;
            }
            if (facing == Direction.DOWN) {
                roll += 180.0;
            } else if (side.getAxis() == Direction.Axis.X && facing.getAxis() == Direction.Axis.Z) {
                roll += 90 * facing.getAxisDirection().getStep() * side.getAxisDirection().getStep();
            } else if (side.getAxis() == Direction.Axis.Z && facing.getAxis() == Direction.Axis.X) {
                roll += -90 * facing.getAxisDirection().getStep() * side.getAxisDirection().getStep();
            }
        }
        if (group.equals("axis") || group.equals("light") || group.equals("off") || group.equals("glass")) {
            if (side.getAxis() == Direction.Axis.Y) yaw += rotY;
            else roll += rotY;
            if (!group.equals("axis")) pitch += rotX;
        }
        pose.translate(0.5F + side.getStepX() * 0.125F, 0.5F + side.getStepY() * 0.125F, 0.5F + side.getStepZ() * 0.125F);
        pose.rotate(quaternion(pitch, yaw, roll));
    }

    /** {@code ClientUtils.degreeToQuaterion}. */
    private static Quaternionf quaternion(double x, double y, double z) {
        x = Math.toRadians(x);
        y = Math.toRadians(y);
        z = Math.toRadians(z);
        Quaternionf yaw = new Quaternionf(0.0F, (float) Math.sin(y / 2.0), 0.0F, (float) Math.cos(y / 2.0));
        Quaternionf pitch = new Quaternionf((float) Math.sin(x / 2.0), 0.0F, 0.0F, (float) Math.cos(x / 2.0));
        Quaternionf roll = new Quaternionf(0.0F, 0.0F, (float) Math.sin(z / 2.0), (float) Math.cos(z / 2.0));
        yaw.mul(roll);
        yaw.mul(pitch);
        return yaw;
    }
}
