package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.StructuralArmBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * O braço estrutural ({@code StructuralArmCallbacks} do IE): a rampa é um prisma cuja face de cima vai da altura da
 * posição no pé até a da posição seguinte na frente, com os lados em trapézio e, só no topo, a face da frente. Cada
 * face vai dos dois lados, a de dentro encolhida 0,999 para não brigar com a de fora (o {@code SHRINK} do IE), porque o
 * andaime é vazado e se vê o lado de dentro.
 */
public class StructuralArmRenderer implements BlockEntityRenderer<StructuralArmBlockEntity, StructuralArmRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        int position;
        int length = 1;
        boolean ceiling;
        boolean aluminum;
        Direction facing = Direction.NORTH;
    }

    private static final Identifier STEEL = Steelworks.id("textures/block/steelworks/metal_decoration/steel_scaffolding.png");
    private static final Identifier ALUMINUM = Steelworks.id("textures/block/steelworks/metal_decoration/aluminum_scaffolding.png");

    public StructuralArmRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StructuralArmBlockEntity arm, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(arm, state, crumbling);
        state.position = arm.position();
        state.length = arm.length();
        state.ceiling = arm.ceiling();
        state.facing = arm.facing();
        state.aluminum = arm.getBlockState().is(SWBlocks.ALUMINUM_SLOPE.get());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        // {@code new Matrix4(facing)}: o norte é a malha como está
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotateDegrees(Axis.YP, switch (state.facing) {
            case SOUTH -> 180.0F;
            case EAST -> -90.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        });
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.aluminum ? ALUMINUM : STEEL),
                (matrix, consumer) -> draw(matrix, consumer, light, state.position, state.length, state.ceiling));
        pose.popPose();
    }

    /** As faces do {@code modifyQuads}, de fora e de dentro. */
    static void draw(PoseStack.Pose pose, VertexConsumer consumer, int light, int position, int length, boolean ceiling) {
        float lower = (float) position / length;
        float upper = (position + 1.0F) / length;
        float lowerV = 16.0F * lower, upperV = 16.0F * upper;
        float y03 = ceiling ? 1.0F : upper;
        float y12 = ceiling ? 1.0F : lower;
        float y47 = ceiling ? 1.0F - upper : 0.0F;
        float y56 = ceiling ? 1.0F - lower : 0.0F;
        Vector3f[] v = {
                new Vector3f(0, y03, 0), new Vector3f(0, y12, 1), new Vector3f(1, y12, 1), new Vector3f(1, y03, 0),
                new Vector3f(0, y47, 0), new Vector3f(0, y56, 1), new Vector3f(1, y56, 1), new Vector3f(1, y47, 0)};
        float[] full = {0, 0, 0, 16, 16, 16, 16, 0};
        doubleSided(pose, consumer, light, new Vector3f[]{v[0], v[1], v[2], v[3]}, full);
        doubleSided(pose, consumer, light, new Vector3f[]{v[7], v[6], v[5], v[4]}, full);
        // os lados: oeste com o pé à esquerda, leste ao contrário
        side(pose, consumer, light, new Vector3f[]{v[5], v[1], v[0], v[4]}, lowerV, upperV, ceiling);
        side(pose, consumer, light, new Vector3f[]{v[7], v[3], v[2], v[6]}, upperV, lowerV, ceiling);
        if (position + 1 == length) doubleSided(pose, consumer, light, new Vector3f[]{v[0], v[3], v[7], v[4]}, full);
    }

    /** {@code createSide}: o V de cada canto segue a altura da rampa naquele canto (no teto, a partir de baixo). */
    private static void side(PoseStack.Pose pose, VertexConsumer consumer, int light, Vector3f[] corners, float leftV, float rightV, boolean ceiling) {
        float[] uv = {
                0, ceiling ? 16 - leftV : 0,
                0, ceiling ? 16 : leftV,
                16, ceiling ? 16 : rightV,
                16, ceiling ? 16 - rightV : 0};
        doubleSided(pose, consumer, light, corners, uv);
    }

    /** A face e, encolhida para dentro e com a volta invertida, o avesso dela. */
    private static void doubleSided(PoseStack.Pose pose, VertexConsumer consumer, int light, Vector3f[] corners, float[] uv) {
        quad(pose, consumer, light, corners, uv);
        Vector3f[] inner = new Vector3f[4];
        float[] innerUv = new float[8];
        for (int i = 0; i < 4; i++) {
            Vector3f c = corners[3 - i];
            inner[i] = new Vector3f(c).sub(0.5F, 0.5F, 0.5F).mul(0.999F).add(0.5F, 0.5F, 0.5F);
            innerUv[2 * i] = uv[2 * (3 - i)];
            innerUv[2 * i + 1] = uv[2 * (3 - i) + 1];
        }
        quad(pose, consumer, light, inner, innerUv);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer consumer, int light, Vector3f[] corners, float[] uv) {
        Vector3f normal = new Vector3f(corners[2]).sub(corners[1]).cross(new Vector3f(corners[0]).sub(corners[1]));
        if (normal.lengthSquared() < 1.0E-8F) normal = new Vector3f(corners[3]).sub(corners[0]).cross(new Vector3f(corners[1]).sub(corners[0]));
        if (normal.lengthSquared() < 1.0E-8F) return;
        normal.normalize();
        for (int i = 0; i < 4; i++) {
            Vector3f c = corners[i];
            consumer.addVertex(pose, c.x, c.y, c.z).setColor(-1).setUv(uv[2 * i] / 16.0F, uv[2 * i + 1] / 16.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, normal.x, normal.y, normal.z);
        }
    }
}
