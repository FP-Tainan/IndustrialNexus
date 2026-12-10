package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.SawmillBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Serraria ({@code SawmillRenderer} e o modelo {@code sawmill_split} do IE): a malha {@code sawmill.obj} com a correia
 * animada, a lâmina girando 36° por tick enquanto a serraria roda e as toras em pé andando da esquerda para a direita,
 * já descascadas ou serradas conforme o ponto do caminho. A malha está nas coordenadas do mestre.
 */
public class SawmillRenderer implements BlockEntityRenderer<SawmillBlockEntity, SawmillRenderer.State> {
    private static final Identifier SAWMILL = Steelworks.id("textures/block/steelworks/multiblocks/sawmill.png");
    private static final Identifier BASE = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_base.png");
    private static final Identifier COMPONENTS = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_components.png");
    private static final Identifier CONVEYOR = Steelworks.id("textures/block/steelworks/conveyor/conveyor.png");
    private static final Identifier BLADE = Steelworks.id("textures/item/steelworks/sawblade_blade.png");
    private static final int FRAMES = 16;
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(2, 2, 1), new BlockPos(2, 1, 2), new BlockPos(3, 1, 2),
            new BlockPos(0, 1, 0), new BlockPos(4, 1, 0), new BlockPos(5, 1, 1), new BlockPos(-1, 1, 1)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        int frame;
        boolean blade;
        float spin;
        final List<ItemStackRenderState> items = new ArrayList<>();
        final List<Float> progress = new ArrayList<>();
    }

    private final Map<String, ObjMesh> body;
    private final ObjMesh blade;
    private final ItemModelResolver resolver;

    public SawmillRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadMaterials(Steelworks.id("models/steelworks/sawmill.obj"));
        this.blade = ObjMesh.load(Steelworks.id("models/steelworks/sawmill_blade.obj"));
        this.resolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SawmillBlockEntity saw, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(saw, state, crumbling);
        BlockState block = saw.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        Level level = saw.getLevel();
        state.frame = level == null ? 0 : (int) (level.getGameTime() % FRAMES);
        boolean running = saw.activity() != SawmillBlockEntity.Activity.NOT_RUNNING;
        state.blade = !saw.blade().isEmpty();
        state.spin = saw.bladeRotation() + (running ? 36.0F * partialTick : 0.0F);
        List<SawmillBlockEntity.Process> queue = saw.queue();
        while (state.items.size() < queue.size()) state.items.add(new ItemStackRenderState());
        state.progress.clear();
        int seed = (int) saw.getBlockPos().asLong();
        for (int i = 0; i < queue.size(); i++) {
            SawmillBlockEntity.Process process = queue.get(i);
            state.progress.add(process.progress() + (running ? partialTick / net.industrialnexus.steelworks.recipe.SWRecipes.Sawmill.TIME : 0.0F));
            this.resolver.updateForTopItem(state.items.get(i), process.current(state.blade), ItemDisplayContext.FIXED, level, null, seed + i);
        }
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, saw::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        float vScale = 1.0F / FRAMES, vOffset = state.frame / (float) FRAMES;
        this.body.forEach((material, mesh) -> {
            Identifier texture = switch (material) {
                case "multiblock_base" -> BASE;
                case "multiblock_components" -> COMPONENTS;
                case "conveyor" -> CONVEYOR;
                default -> SAWMILL;
            };
            if (texture == CONVEYOR) {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture),
                        (matrix, consumer) -> mesh.draw(matrix, consumer, light, vScale, vOffset));
            } else {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            }
        });
        // a lâmina no meio da terceira esteira, de pé no sentido do caminho
        if (state.blade) {
            pose.pushPose();
            pose.translate(1.5F, 0.125F, 0.0F);
            pose.rotate(new Quaternionf().rotateZ((float) Math.toRadians(state.spin)));
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(BLADE), (matrix, consumer) -> this.blade.draw(matrix, consumer, light));
            pose.popPose();
        }
        // as toras em pé, de x -2 (casa de entrada) a x 3 (fora da saída)
        for (int i = 0; i < state.progress.size() && i < state.items.size(); i++) {
            ItemStackRenderState item = state.items.get(i);
            if (item.isEmpty()) continue;
            pose.pushPose();
            pose.translate(0.5F - 2.5F + state.progress.get(i) * 5.0F, 0.375F, 0.5F);
            pose.rotate(new Quaternionf().rotateZ((float) (Math.PI / 2)));
            item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
