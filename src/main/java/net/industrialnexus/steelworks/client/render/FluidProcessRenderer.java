package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.StoneMultiblockBlockEntity;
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
 * Espremedora e fermentador ({@code squeezer_split}, {@code fermenter_split} e {@code SqueezerRenderer} do IE): a malha
 * de cada um parada, nas coordenadas do mestre; na espremedora, o pistão {@code squeezer_piston.obj} subindo e descendo
 * com a suavização do IE. Na montadora ({@code assembler_split}), as esteiras da malha correm a tira animada da esteira,
 * um quadro por tique, como a textura animada do IE.
 */
public class FluidProcessRenderer<T extends StoneMultiblockBlockEntity> implements BlockEntityRenderer<T, FluidProcessRenderer.State> {
    private static final Identifier BASE = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_base.png");
    private static final Identifier COMPONENTS = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_components.png");
    private static final Identifier CONVEYOR = Steelworks.id("textures/block/steelworks/conveyor/conveyor.png");
    /** Quadros da tira da esteira ({@code conveyor.png.mcmeta}). */
    private static final int FRAMES = 16;
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(2, 1, 1), new BlockPos(1, 3, 1), new BlockPos(1, 1, -1),
            new BlockPos(-1, 1, 1), new BlockPos(1, 1, 3)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        float piston;
        int frame;
    }

    private final Map<String, ObjMesh> body;
    private final @Nullable ObjMesh piston;
    private final Identifier texture;

    /** {@code name} é a malha e a textura principal; {@code piston}, a malha do pistão, ou nada. */
    public FluidProcessRenderer(BlockEntityRendererProvider.Context context, String name, @Nullable String piston) {
        this.body = ObjMesh.loadMaterials(Steelworks.id("models/steelworks/" + name + ".obj"));
        this.piston = piston == null ? null : ObjMesh.load(Steelworks.id("models/steelworks/" + piston + ".obj"));
        this.texture = Steelworks.id("textures/block/steelworks/multiblocks/" + name + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T squeezer, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(squeezer, state, crumbling);
        BlockState block = squeezer.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        float piston = squeezer instanceof SqueezerBlockEntity press ? press.piston() : 0.0F;
        state.piston = piston * piston * (3.0F - 2.0F * piston);
        Level level = squeezer.getLevel();
        state.frame = level == null ? 0 : (int) (level.getGameTime() % FRAMES);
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
            if (entry.getKey().equals("conveyor")) {
                ObjMesh belt = entry.getValue();
                float vScale = 1.0F / FRAMES, vOffset = state.frame / (float) FRAMES;
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(CONVEYOR), (matrix, consumer) -> belt.draw(matrix, consumer, light, vScale, vOffset));
                continue;
            }
            Identifier texture = switch (entry.getKey()) {
                case "multiblock_base" -> BASE;
                case "multiblock_components" -> COMPONENTS;
                default -> this.texture;
            };
            ObjMesh mesh = entry.getValue();
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
        if (this.piston != null) {
            ObjMesh piston = this.piston;
            pose.translate(0.0F, state.piston, 0.0F);
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(this.texture), (matrix, consumer) -> piston.draw(matrix, consumer, light));
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
