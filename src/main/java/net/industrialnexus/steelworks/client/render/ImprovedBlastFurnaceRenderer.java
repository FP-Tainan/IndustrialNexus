package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.ImprovedBlastFurnaceBlockEntity;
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

/**
 * Corpo do alto-forno aprimorado: a malha {@code blastfurnace_advanced.obj} do IE, que tem rampas e não cabe num
 * modelo de bloco. Desenhada a partir do mestre, com a frente da malha (+z) virada para a frente da estrutura.
 */
public class ImprovedBlastFurnaceRenderer implements BlockEntityRenderer<ImprovedBlastFurnaceBlockEntity, ImprovedBlastFurnaceRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/blast_furnace_advanced.png");
    /** Onde ler a luz: casas de fora encostadas na estrutura (dentro dela é tudo bloco). */
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 1, 3), new BlockPos(1, 4, 1), new BlockPos(-1, 1, 1),
            new BlockPos(3, 1, 1), new BlockPos(1, 1, -1)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
    }

    private final ObjMesh mesh;

    public ImprovedBlastFurnaceRenderer(BlockEntityRendererProvider.Context context) {
        this.mesh = ObjMesh.load(Steelworks.id("models/steelworks/blastfurnace_advanced.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ImprovedBlastFurnaceBlockEntity furnace, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(furnace, state, crumbling);
        BlockState block = furnace.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        Level level = furnace.getLevel();
        if (level != null) {
            int blockLight = 0, skyLight = 0;
            for (BlockPos probe : LIGHT_PROBES) {
                int coords = LightCoordsUtil.getLightCoords(level, furnace.world(probe));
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
        pose.rotateDegrees(Axis.YP, -state.facing.toYRot());
        pose.translate(-0.5F, 0.0F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.mesh.draw(matrix, consumer, light));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
