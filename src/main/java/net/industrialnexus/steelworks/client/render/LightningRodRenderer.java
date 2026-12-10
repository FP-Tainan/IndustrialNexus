package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.LightningRodBlockEntity;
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

/**
 * Para-raios ({@code lightningrod_split} do IE): a malha {@code lightningrod.obj}, parada, nas coordenadas do mestre —
 * capacitores e andaimes embaixo, postes e engenharia leve no meio, as bobinas em cima.
 */
public class LightningRodRenderer implements BlockEntityRenderer<LightningRodBlockEntity, LightningRodRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/lightningrod.png");
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 3, 1), new BlockPos(1, 1, -1), new BlockPos(1, 1, 3),
            new BlockPos(-1, 1, 1), new BlockPos(3, 1, 1)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
    }

    private final ObjMesh body;

    public LightningRodRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.load(Steelworks.id("models/steelworks/lightningrod.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LightningRodBlockEntity rod, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(rod, state, crumbling);
        BlockState block = rod.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        Level level = rod.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, rod::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.body.draw(matrix, consumer, light));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
