package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.Map;

/**
 * Espremedora ({@code squeezer_split} e {@code SqueezerRenderer} do IE): a malha {@code squeezer.obj} parada, nas
 * coordenadas do mestre, e o pistão {@code squeezer_piston.obj} subindo e descendo com a suavização do IE.
 */
public class SqueezerRenderer implements BlockEntityRenderer<SqueezerBlockEntity, SqueezerRenderer.State> {
    private static final Identifier SQUEEZER = Steelworks.id("textures/block/steelworks/multiblocks/squeezer.png");
    private static final Identifier BASE = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_base.png");
    private static final Identifier COMPONENTS = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_components.png");
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(2, 1, 1), new BlockPos(1, 3, 1), new BlockPos(1, 1, -1),
            new BlockPos(-1, 1, 1), new BlockPos(1, 1, 3)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        float piston;
    }

    private final Map<String, ObjMesh> body;
    private final ObjMesh piston;

    public SqueezerRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadMaterials(Steelworks.id("models/steelworks/squeezer.obj"));
        this.piston = ObjMesh.load(Steelworks.id("models/steelworks/squeezer_piston.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SqueezerBlockEntity squeezer, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(squeezer, state, crumbling);
        BlockState block = squeezer.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        float piston = squeezer.piston();
        state.piston = piston * piston * (3.0F - 2.0F * piston);
        Level level = squeezer.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, squeezer::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        for (Map.Entry<String, ObjMesh> entry : this.body.entrySet()) {
            Identifier texture = switch (entry.getKey()) {
                case "multiblock_base" -> BASE;
                case "multiblock_components" -> COMPONENTS;
                default -> SQUEEZER;
            };
            ObjMesh mesh = entry.getValue();
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
        pose.translate(0.0F, state.piston, 0.0F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(SQUEEZER), (matrix, consumer) -> this.piston.draw(matrix, consumer, light));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
