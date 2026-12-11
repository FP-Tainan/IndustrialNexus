package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.ShelfBlockEntity;
import net.industrialnexus.steelworks.logic.ShelfCrates;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * Estante de caixotes ({@code shelf.obj} com o {@code ShelfCallbacks} do IE): a armação sempre, e cada um dos 24
 * caixotes só se a vaga tiver um, com a textura dele (caixote, reforçado ou a da caixa de shulker da cor certa).
 */
public class ShelfRenderer implements BlockEntityRenderer<ShelfBlockEntity, ShelfRenderer.State> {
    private static final Identifier FRAME = Steelworks.id("textures/block/steelworks/multiblocks/shelf.png");
    /** Onde medir a luz: na frente, atrás, dos lados e em cima da estante. */
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 2, 2), new BlockPos(2, 2, -1), new BlockPos(-1, 2, 0),
            new BlockPos(4, 2, 1), new BlockPos(1, 4, 0)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        final Identifier[] crates = new Identifier[ShelfBlockEntity.CRATES];
    }

    private final ObjMesh frame;
    private final ObjMesh[] crates = new ObjMesh[ShelfBlockEntity.CRATES];

    public ShelfRenderer(BlockEntityRendererProvider.Context context) {
        Map<String, ObjMesh> groups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/shelf.obj"));
        this.frame = groups.get("shelf");
        for (int i = 0; i < ShelfBlockEntity.CRATES; i++) this.crates[i] = groups.get("crate_" + i);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ShelfBlockEntity shelf, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(shelf, state, crumbling);
        BlockState block = shelf.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        for (int i = 0; i < ShelfBlockEntity.CRATES; i++) {
            ItemStack crate = shelf.crate(i);
            ShelfCrates.Variant variant = crate.isEmpty() ? null : ShelfCrates.of(crate.getItem());
            state.crates[i] = variant != null ? variant.texture() : null;
        }
        Level level = shelf.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, shelf::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        if (this.frame != null) {
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(FRAME), (matrix, consumer) -> this.frame.draw(matrix, consumer, light));
        }
        for (int i = 0; i < ShelfBlockEntity.CRATES; i++) {
            ObjMesh mesh = this.crates[i];
            if (mesh == null || state.crates[i] == null) continue;
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.crates[i]), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
