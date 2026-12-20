package net.industrialnexus.storage.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.storage.block.entity.CableFacadesBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Desenha cada fachada do cabo como o bloco que ela copia, achatado numa placa de um pixel na face. */
public class CableFacadesRenderer implements BlockEntityRenderer<CableFacadesBlockEntity, CableFacadesRenderer.State> {
    private static final Direction[] FACES = Direction.values();
    private static final float THIN = 1 / 16F;

    public static final class State extends BlockEntityRenderState {
        final MovingBlockRenderState[] blocks = new MovingBlockRenderState[FACES.length];
        final boolean[] shown = new boolean[FACES.length];
        final MovingBlockRenderState[] parts = new MovingBlockRenderState[FACES.length];
        final boolean[] partShown = new boolean[FACES.length];

        State() {
            for (int i = 0; i < this.blocks.length; i++) {
                this.blocks[i] = new MovingBlockRenderState();
                this.parts[i] = new MovingBlockRenderState();
            }
        }
    }

    public CableFacadesRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CableFacadesBlockEntity facades, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(facades, state, crumbling);
        for (int i = 0; i < FACES.length; i++) {
            BlockState partState = facades.partState(FACES[i]);
            state.partShown[i] = partState != null && facades.getLevel() instanceof ClientLevel;
            if (state.partShown[i] && facades.getLevel() instanceof ClientLevel partLevel) {
                MovingBlockRenderState part = state.parts[i];
                part.blockPos = facades.getBlockPos();
                part.randomSeedPos = facades.getBlockPos();
                part.blockState = partState;
                part.biome = partLevel.getBiome(facades.getBlockPos());
                part.cardinalLighting = partLevel.cardinalLighting();
                part.lightEngine = partLevel.getLightEngine();
            }
            BlockState look = facades.look(FACES[i]);
            state.shown[i] = look != null && facades.getLevel() instanceof ClientLevel;
            if (!state.shown[i] || !(facades.getLevel() instanceof ClientLevel level)) continue;
            MovingBlockRenderState block = state.blocks[i];
            block.blockPos = facades.getBlockPos();
            block.randomSeedPos = facades.getBlockPos();
            block.blockState = look;
            block.biome = level.getBiome(facades.getBlockPos());
            block.cardinalLighting = level.cardinalLighting();
            block.lightEngine = level.getLightEngine();
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        // as peças presas ao cabo: o modelo do próprio bloco da peça, já virado para a face
        for (int i = 0; i < FACES.length; i++) {
            if (state.partShown[i]) collector.submitMovingBlock(pose, state.parts[i], 0);
        }
        for (int i = 0; i < FACES.length; i++) {
            if (!state.shown[i]) continue;
            Direction face = FACES[i];
            pose.pushPose();
            // a placa encosta na face: desloca até ela e achata o bloco no eixo da face
            float far = 1 - THIN;
            pose.translate(face == Direction.EAST ? far : 0, face == Direction.UP ? far : 0, face == Direction.SOUTH ? far : 0);
            pose.scale(face.getAxis() == Direction.Axis.X ? THIN : 1, face.getAxis() == Direction.Axis.Y ? THIN : 1, face.getAxis() == Direction.Axis.Z ? THIN : 1);
            collector.submitMovingBlock(pose, state.blocks[i], 0);
            pose.popPose();
        }
    }
}
