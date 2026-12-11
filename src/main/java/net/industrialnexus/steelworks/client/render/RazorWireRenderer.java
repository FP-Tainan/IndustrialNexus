package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.RazorWireBlock;
import net.industrialnexus.steelworks.block.entity.RazorWireBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * O arame farpado ({@code RazorWireCallbacks} do IE): solto no ar, só o rolo; no chão, postes de madeira nas pontas da
 * fileira no lugar das voltas da beirada; empilhado sobre outro, os postes de cabeça para baixo. O estado gira a malha
 * como o {@code blockstates/razor_wire.json} do IE.
 */
public class RazorWireRenderer implements BlockEntityRenderer<RazorWireBlockEntity, RazorWireRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        boolean stacked;
        boolean onGround;
        boolean leftWall = true;
        boolean rightWall = true;
    }

    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/metal_decoration/razor_wire.png");
    private final Map<String, ObjMesh> groups;

    public RazorWireRenderer(BlockEntityRendererProvider.Context context) {
        this.groups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/razor_wire.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RazorWireBlockEntity razorWire, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(razorWire, state, crumbling);
        state.facing = razorWire.facing();
        Level level = razorWire.getLevel();
        BlockPos pos = razorWire.getBlockPos();
        if (level == null) return;
        state.stacked = RazorWireBlock.stacked(level, pos);
        state.onGround = RazorWireBlock.onGround(level, pos);
        state.leftWall = RazorWireBlock.wall(level, pos, state.facing, true);
        state.rightWall = RazorWireBlock.wall(level, pos, state.facing, false);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        var type = RenderTypes.entityCutout(TEXTURE);
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotateDegrees(Axis.YP, -yRotation(state.facing));
        pose.translate(-0.5F, 0.0F, -0.5F);
        this.groups.forEach((group, mesh) -> {
            if (visible(state, group)) collector.submitCustomGeometry(pose, type, (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        });
        pose.popPose();
    }

    /** O {@code y} de cada variante do {@code blockstates/razor_wire.json} do IE. */
    private static float yRotation(Direction facing) {
        return switch (facing) {
            case EAST -> 270.0F;
            case NORTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
    }

    /** {@code shouldRenderGroup}. */
    static boolean visible(State state, String group) {
        if (!state.stacked && !state.onGround) return !group.startsWith("wood");
        if (group.startsWith("wood") && group.endsWith("inverted") != state.stacked) return false;
        if (group.startsWith("wood_left")) return state.leftWall;
        if (group.equals("wire_left") || group.equals("barbs_left")) return !state.leftWall;
        if (group.startsWith("wood_right")) return state.rightWall;
        return !group.equals("wire_right") && !group.equals("barbs_right") || !state.rightWall;
    }
}
