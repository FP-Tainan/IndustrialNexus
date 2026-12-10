package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.CrusherBlockEntity;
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
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.Map;

/**
 * Britador ({@code CrusherRenderer} e o modelo {@code crusher_split} do IE): o corpo da malha {@code crusher.obj}, cada
 * material com a sua textura, e os dois tambores girando em sentidos opostos, 18° por tick enquanto trabalha. A malha
 * está nas coordenadas do mestre com a frente do molde em +z, como o aprimorado.
 */
public class CrusherRenderer implements BlockEntityRenderer<CrusherBlockEntity, CrusherRenderer.State> {
    private static final String TEXTURES = "textures/block/steelworks/multiblocks/";
    /** Onde ler a luz: casas de fora encostadas na estrutura, no molde. */
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(2, 3, 1), new BlockPos(2, 1, 3), new BlockPos(2, 1, -1),
            new BlockPos(-1, 1, 1), new BlockPos(5, 1, 1), new BlockPos(0, 2, 1), new BlockPos(4, 2, 1)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        float angle;
    }

    private final Map<String, ObjMesh> body;
    private final ObjMesh drumLeft;
    private final ObjMesh drumRight;

    public CrusherRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadMaterials(Steelworks.id("models/steelworks/crusher.obj"));
        this.drumLeft = ObjMesh.load(Steelworks.id("models/steelworks/crusher_drum_left.obj"));
        this.drumRight = ObjMesh.load(Steelworks.id("models/steelworks/crusher_drum_right.obj"));
    }

    private static Identifier texture(String material) {
        return Steelworks.id(TEXTURES + material + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CrusherBlockEntity crusher, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(crusher, state, crumbling);
        BlockState block = crusher.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        state.angle = crusher.barrelAngle + (crusher.working() ? CrusherBlockEntity.DEGREES_PER_TICK * partialTick : 0.0F);
        Level level = crusher.getLevel();
        if (level != null) {
            int blockLight = 0, skyLight = 0;
            for (BlockPos probe : LIGHT_PROBES) {
                int coords = LightCoordsUtil.getLightCoords(level, crusher.world(probe));
                blockLight = Math.max(blockLight, LightCoordsUtil.block(coords));
                skyLight = Math.max(skyLight, LightCoordsUtil.sky(coords));
            }
            state.lightCoords = LightCoordsUtil.pack(blockLight, skyLight);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        this.body.forEach((material, mesh) -> collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture(material)),
                (matrix, consumer) -> mesh.draw(matrix, consumer, light)));
        // os tambores: no IE a frente da estrutura é -z, e o eixo deles é x
        drum(pose, collector, this.drumLeft, 0.0F, state.angle, light);
        drum(pose, collector, this.drumRight, 1.0F, -state.angle, light);
        pose.popPose();
    }

    private static void drum(PoseStack pose, SubmitNodeCollector collector, ObjMesh mesh, float z, float angle, int light) {
        pose.pushPose();
        pose.translate(0.5F, 1.5F, z);
        pose.rotate(new Quaternionf().rotateX((float) Math.toRadians(angle)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture("crusher")), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
