package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity;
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
 * Gerador a diesel ({@code diesel_generator_split} e {@code DieselGeneratorRenderer} do IE): a malha parada nas
 * coordenadas do mestre, e a hélice do radiador girando em volta do eixo da frente, a 11/16 de altura do mestre.
 */
public class DieselGeneratorRenderer implements BlockEntityRenderer<DieselGeneratorBlockEntity, DieselGeneratorRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/diesel_generator.png");
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(0, 2, 1), new BlockPos(1, 3, 2), new BlockPos(1, 1, -1),
            new BlockPos(-1, 1, 2), new BlockPos(3, 1, 2)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        float fan;
    }

    private final ObjMesh body;
    private final ObjMesh fan;

    public DieselGeneratorRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.load(Steelworks.id("models/steelworks/diesel_generator.obj"));
        this.fan = ObjMesh.load(Steelworks.id("models/steelworks/diesel_generator_fan.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DieselGeneratorBlockEntity generator, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(generator, state, crumbling);
        BlockState block = generator.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        state.fan = generator.fanRotation(partialTick);
        Level level = generator.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, generator::world, LIGHT_PROBES);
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
        // a hélice: o giro em volta do eixo da frente vem antes do giro da frente, como no IE, cuja frente é o oposto
        // do nosso facing (o radiador)
        pose.pushPose();
        pose.translate(0.5F, 0.6875F, 0.5F);
        pose.rotate(new Quaternionf().rotateAxis((float) Math.toRadians(state.fan), -state.facing.getStepX(), 0.0F, -state.facing.getStepZ()));
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.fan.draw(matrix, consumer, light));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
