package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.FeedthroughBlockEntity;
import net.industrialnexus.steelworks.wire.Feedthroughs;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Isolador de passagem ({@code FeedthroughModel} do IE). A casa do meio mostra o bloco do meio como ele era, com a luz e a
 * tinta do lugar; as dos lados mostram o conector, preso para o meio, e uma placa com um pedaço da textura dele encostada
 * na face do bloco do meio.
 */
public class FeedthroughRenderer implements BlockEntityRenderer<FeedthroughBlockEntity, FeedthroughRenderer.State> {
    private static final float INSET = 0.001F;

    public static final class State extends BlockEntityRenderState {
        @Nullable MovingBlockRenderState block;
        @Nullable Identifier plate;
        float[] uvs = new float[4];
        Direction toward = Direction.DOWN;
    }

    public FeedthroughRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FeedthroughBlockEntity feedthrough, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(feedthrough, state, crumbling);
        state.block = null;
        state.plate = null;
        if (!(feedthrough.getLevel() instanceof ClientLevel level)) return;
        BlockPos pos = feedthrough.getBlockPos();
        BlockState shown = feedthrough.offset() == 0 ? feedthrough.middle() : feedthrough.connectorState();
        MovingBlockRenderState block = new MovingBlockRenderState();
        block.randomSeedPos = pos;
        block.blockPos = pos;
        block.blockState = shown;
        block.biome = level.getBiome(pos);
        block.cardinalLighting = level.cardinalLighting();
        block.lightEngine = level.getLightEngine();
        state.block = block;
        if (feedthrough.offset() != 0) {
            WireType wire = feedthrough.reference();
            String name = switch (wire) {
                case ELECTRUM -> "connector_mv";
                case STEEL -> "connector_hv";
                case REDSTONE -> "connector_redstone";
                default -> "connector_lv";
            };
            state.plate = Steelworks.id("textures/block/steelworks/connector/" + name + ".png");
            state.uvs = Feedthroughs.plateUvs(wire);
            state.toward = feedthrough.offset() < 0 ? feedthrough.facing() : feedthrough.facing().getOpposite();
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.block != null) collector.submitMovingBlock(pose, state.block, 0);
        if (state.plate == null) return;
        Direction toward = state.toward;
        Direction normal = toward.getOpposite();
        float[] uvs = state.uvs;
        int light = state.lightCoords;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.plate), (matrix, consumer) -> {
            // a placa: o quadrado de 0,25 a 0,75 na face encostada no bloco do meio, recuada um milésimo para dentro da casa
            float[][] corners = {{0.75F, 0.75F}, {0.75F, 0.25F}, {0.25F, 0.25F}, {0.25F, 0.75F}};
            float[][] uv = {{uvs[0], uvs[1]}, {uvs[0], uvs[3]}, {uvs[2], uvs[3]}, {uvs[2], uvs[1]}};
            float depth = toward.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F - INSET : INSET;
            for (int i = 0; i < 4; i++) {
                float a = corners[i][0], b = corners[i][1];
                float x, y, z;
                switch (toward.getAxis()) {
                    case X -> { x = depth; y = a; z = b; }
                    case Y -> { x = a; y = depth; z = b; }
                    default -> { x = a; y = b; z = depth; }
                }
                consumer.addVertex(matrix, x, y, z).setColor(-1).setUv(uv[i][0] / 16.0F, uv[i][1] / 16.0F)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(matrix, normal.getStepX(), normal.getStepY(), normal.getStepZ());
            }
        });
    }
}
