package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.Map;

/**
 * Observador ressonante ({@code chunk_loader_split} e {@code ChunkLoaderCallbacks} do IE): a malha parada nas
 * coordenadas do mestre, o vidro translúcido, a ametista do sensor com a figura do próprio jogo e, só enquanto ele
 * trabalha, a folha de papel correndo (a textura animada do bloco, 7 quadros de 10 tiques).
 */
public class ResonanzObserverRenderer implements BlockEntityRenderer<ResonanzObserverBlockEntity, ResonanzObserverRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/chunk_loader.png");
    private static final Identifier BASE = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_base.png");
    private static final Identifier COMPONENTS = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_components.png");
    private static final Identifier PAPER = Steelworks.id("block/steelworks/multiblocks/chunk_loader_paper");
    private static final Identifier AMETHYST = Identifier.withDefaultNamespace("block/calibrated_sculk_sensor_amethyst");
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 2, 3), new BlockPos(1, 3, 3), new BlockPos(-1, 2, 1),
            new BlockPos(3, 2, 1), new BlockPos(1, 5, 1), new BlockPos(1, 2, -1)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        boolean active;
    }

    private final Map<String, ObjMesh> body;

    public ResonanzObserverRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadObjectMaterials(Steelworks.id("models/steelworks/resonanz_observer.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ResonanzObserverBlockEntity observer, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(observer, state, crumbling);
        BlockState block = observer.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        state.active = block.getBlock() instanceof StoneMultiblockBlock && block.getValue(StoneMultiblockBlock.ACTIVE);
        Level level = observer.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, observer::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        for (Map.Entry<String, ObjMesh> entry : this.body.entrySet()) {
            String key = entry.getKey();
            ObjMesh mesh = entry.getValue();
            if (key.startsWith("paper/")) {
                if (!state.active) continue;
                TextureAtlasSprite paper = atlas.getSprite(PAPER);
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) ->
                        mesh.draw(matrix, consumer, light, paper.getU0(), paper.getU1(), paper.getV0(), paper.getV1()));
            } else if (key.startsWith("amethyst/")) {
                TextureAtlasSprite amethyst = atlas.getSprite(AMETHYST);
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) ->
                        mesh.draw(matrix, consumer, light, amethyst.getU0(), amethyst.getU1(), amethyst.getV0(), amethyst.getV1()));
            } else if (key.startsWith("glass/")) {
                collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            } else {
                Identifier texture = key.endsWith("/multiblock_base") ? BASE : key.endsWith("/multiblock_components") ? COMPONENTS : TEXTURE;
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            }
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
