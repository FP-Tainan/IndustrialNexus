package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity;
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
 * Torre de rádio ({@code radio_tower_split} do IE): a malha {@code radio_tower.obj}, parada, nas coordenadas do mestre
 * (oito blocos acima do chão) — a base e as tomadas com a textura comum das estruturas, a coluna, a cabine e o mastro
 * com a da torre.
 */
public class RadioTowerRenderer implements BlockEntityRenderer<RadioTowerBlockEntity, RadioTowerRenderer.State> {
    private static final String TEXTURES = "textures/block/steelworks/multiblocks/";
    /** Onde medir a luz: na frente das tomadas, dos lados da coluna e ao lado do mastro. */
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(2, 2, 5), new BlockPos(-1, 5, 2), new BlockPos(5, 5, 2),
            new BlockPos(2, 5, -1), new BlockPos(2, 12, 5), new BlockPos(1, 16, 2)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
    }

    private final Map<String, ObjMesh> body;

    public RadioTowerRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadMaterials(Steelworks.id("models/steelworks/radio_tower.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RadioTowerBlockEntity tower, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(tower, state, crumbling);
        BlockState block = tower.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        Level level = tower.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, tower::world, LIGHT_PROBES);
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
        pose.popPose();
    }

    private static Identifier texture(String material) {
        return Steelworks.id(TEXTURES + material + ".png");
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
