package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity;
import net.industrialnexus.steelworks.recipe.SWRecipes;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Prensa de metal ({@code MetalPressRenderer} e o modelo {@code metal_press_split} do IE): a malha {@code metal_press.obj}
 * com a esteira animada, o pistão descendo e subindo a cada item, o molde preso embaixo dele e os itens da fila andando
 * da esquerda para a direita. A malha está nas coordenadas do mestre com a frente do molde em +z.
 */
public class MetalPressRenderer implements BlockEntityRenderer<MetalPressBlockEntity, MetalPressRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/metal_press.png");
    private static final Identifier CONVEYOR = Steelworks.id("textures/block/steelworks/conveyor/conveyor.png");
    /** Quadros da tira da esteira, um por tick ({@code conveyor.png.mcmeta}). */
    private static final int FRAMES = 16;
    private static final float PISTON_TRAVEL = 0.6875F;
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 3, 0), new BlockPos(1, 1, 1), new BlockPos(1, 1, -1),
            new BlockPos(-1, 1, 0), new BlockPos(3, 1, 0), new BlockPos(0, 2, 0), new BlockPos(2, 2, 0)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        float piston;
        int frame;
        final ItemStackRenderState mold = new ItemStackRenderState();
        final List<ItemStackRenderState> items = new ArrayList<>();
        final List<Float> shifts = new ArrayList<>();
    }

    private final Map<String, ObjMesh> body;
    private final ObjMesh piston;
    private final ItemModelResolver resolver;

    public MetalPressRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadMaterials(Steelworks.id("models/steelworks/metal_press.obj"));
        this.piston = ObjMesh.load(Steelworks.id("models/steelworks/metal_press_piston.obj"));
        this.resolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MetalPressBlockEntity press, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(press, state, crumbling);
        BlockState block = press.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        Level level = press.getLevel();
        state.frame = level == null ? 0 : (int) (level.getGameTime() % FRAMES);
        ItemStack mold = press.mold();
        int seed = (int) press.getBlockPos().asLong();
        this.resolver.updateForTopItem(state.mold, mold, ItemDisplayContext.FIXED, level, null, seed);
        // {@code MetalPressRenderer.render}: o deslocamento de cada item e a descida do pistão
        float time = SWRecipes.MetalPress.TIME;
        float transport = MetalPressBlockEntity.TRANSPORT_TIME, pressTime = MetalPressBlockEntity.PRESS_TIME;
        float piston = 0.0F;
        List<MetalPressBlockEntity.Process> queue = press.queue();
        while (state.items.size() < queue.size()) state.items.add(new ItemStackRenderState());
        state.shifts.clear();
        for (int i = 0; i < queue.size(); i++) {
            MetalPressBlockEntity.Process process = queue.get(i);
            float tick = process.tick() + (press.working() ? partialTick : 0.0F);
            float shift;
            if (tick < transport) shift = 0.5F * tick / transport;
            else if (tick < time - transport) shift = 0.5F;
            else shift = 0.5F + 0.5F * (tick - (time - transport)) / transport;
            state.shifts.add(Math.min(1.0F, shift));
            if (!mold.isEmpty() && tick >= transport && tick < time - transport) {
                if (tick < transport + pressTime) piston = (tick - transport) / pressTime;
                else if (tick < time - transport - pressTime) piston = 1.0F;
                else piston = 1.0F - (tick - (time - transport - pressTime)) / pressTime;
            }
            this.resolver.updateForTopItem(state.items.get(i), process.input(), ItemDisplayContext.FIXED, level, null, seed + i);
        }
        state.piston = Math.clamp(piston, 0.0F, 1.0F);
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, press::world, LIGHT_PROBES);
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
            if (material.equals("conveyor")) {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(CONVEYOR),
                        (matrix, consumer) -> mesh.draw(matrix, consumer, light, vScale, vOffset));
            } else {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            }
        });
        // o pistão desce até 11 pixels; o molde vai preso embaixo dele, deitado
        pose.pushPose();
        pose.translate(0.0F, -state.piston * PISTON_TRAVEL, 0.0F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.piston.draw(matrix, consumer, light));
        if (!state.mold.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5F, 0.84F, 0.5F);
            pose.rotate(new Quaternionf().rotateX((float) (-Math.PI / 2)));
            pose.scale(0.75F, 0.75F, 1.0F);
            state.mold.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.popPose();
        // os itens deitados na esteira, da casa de entrada (x -0,75) à de saída (x 1,75)
        for (int i = 0; i < state.shifts.size() && i < state.items.size(); i++) {
            ItemStackRenderState item = state.items.get(i);
            if (item.isEmpty()) continue;
            pose.pushPose();
            float y = 0.15F + (state.piston > 0.92F ? 0.92F - state.piston : 0.0F);
            pose.translate(-0.75F + 2.5F * state.shifts.get(i), y, 0.5F);
            pose.rotate(new Quaternionf().rotateX((float) (-Math.PI / 2)));
            pose.scale(0.625F, 0.625F, 1.0F);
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
