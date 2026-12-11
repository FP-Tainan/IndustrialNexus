package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Os raios da bobina de Tesla ({@code TeslaCoilRenderer} do IE): cada raio em duas passadas de linha, uma roxa grossa e
 * meio transparente e uma branca fina por cima. O corpo também vem daqui: a malha {@code teslacoil.obj} inteira, base e
 * ponta, girada como os estados do IE (a ponta da malha aponta para o norte), porque a ponta tem faces em trapézio.
 */
public class TeslaCoilRenderer implements BlockEntityRenderer<TeslaCoilBlockEntity, TeslaCoilRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final List<Vec3[]> bolts = new ArrayList<>();
        Direction facing = Direction.UP;
    }

    private static final int PURPLE = argb(0.75F, 0.3019608F, 0.2901961F, 0.59607846F);
    private static final int WHITE = 0xFFFFFFFF;
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/metal_device/teslacoil.png");
    private final RandomSource random = RandomSource.create();
    private final ObjMesh mesh;

    public TeslaCoilRenderer(BlockEntityRendererProvider.Context context) {
        this.mesh = ObjMesh.load(Steelworks.id("models/steelworks/large_tesla_coil.obj"));
    }

    private static int argb(float a, float r, float g, float b) {
        return (Math.round(a * 255) << 24) | (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TeslaCoilBlockEntity coil, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(coil, state, crumbling);
        state.facing = coil.facing();
        state.bolts.clear();
        Vec3 origin = Vec3.atLowerCornerOf(coil.getBlockPos());
        for (TeslaCoilBlockEntity.LightningAnimation animation : coil.effects) {
            if (animation.shouldRecalculate()) animation.createLightning(this.random);
            Vec3[] points = new Vec3[animation.subPoints.size() + 2];
            points[0] = animation.startPos.subtract(origin);
            for (int i = 0; i < animation.subPoints.size(); i++) points[i + 1] = animation.subPoints.get(i).subtract(origin);
            points[points.length - 1] = animation.end().subtract(origin);
            state.bolts.add(points);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        // os giros do estado de bloco do IE: down x90, up x-90, east y90, south y180, west y270
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        switch (state.facing) {
            case UP -> pose.rotateDegrees(Axis.XP, 90.0F);
            case DOWN -> pose.rotateDegrees(Axis.XP, -90.0F);
            case EAST -> pose.rotateDegrees(Axis.YP, -90.0F);
            case SOUTH -> pose.rotateDegrees(Axis.YP, 180.0F);
            case WEST -> pose.rotateDegrees(Axis.YP, 90.0F);
            default -> {
            }
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
        int light = state.lightCoords;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, out) -> this.mesh.draw(matrix, out, light));
        pose.popPose();
        for (Vec3[] bolt : state.bolts) {
            collector.submitCustomGeometry(pose, RenderTypes.linesTranslucent(), (matrix, out) -> draw(matrix, out, bolt, PURPLE, 4.0F));
            collector.submitCustomGeometry(pose, RenderTypes.lines(), (matrix, out) -> draw(matrix, out, bolt, WHITE, 1.0F));
        }
    }

    /** {@code drawAnimation}: os segmentos do começo à ponta, cada um com a normal da sua direção. */
    private static void draw(PoseStack.Pose matrix, VertexConsumer out, Vec3[] bolt, int color, float width) {
        for (int i = 0; i + 1 < bolt.length; i++) {
            Vec3 start = bolt[i], end = bolt[i + 1];
            Vec3 normal = start.subtract(end).normalize();
            out.addVertex(matrix, (float) start.x, (float) start.y, (float) start.z).setColor(color)
                    .setNormal(matrix, (float) normal.x, (float) normal.y, (float) normal.z).setLineWidth(width);
            out.addVertex(matrix, (float) end.x, (float) end.y, (float) end.z).setColor(color)
                    .setNormal(matrix, (float) normal.x, (float) normal.y, (float) normal.z).setLineWidth(width);
        }
    }

    /** {@code getRenderBoundingBox}: os raios vão até 8 blocos da bobina. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
