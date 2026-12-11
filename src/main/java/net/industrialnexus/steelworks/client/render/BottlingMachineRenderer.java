package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity;
import net.minecraft.client.Minecraft;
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
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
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
 * Envasadora ({@code bottling_machine_split} e {@code BottlingMachineRenderer} do IE): a malha parada nas coordenadas do
 * mestre, com a esteira animada e o vidro translúcido; o elevador ({@code bottling_machine_animated}) subindo até 2
 * pixels debaixo de cada item; o fluido do tanque como uma caixa de 7 pixels no vidro sobre a esteira do meio; e os
 * itens de pé andando da casa de entrada à de saída, trocados pelo resultado no ponto de troca.
 *
 * <p>Desvio: o IE, com stencil, mostra o recipiente enchendo de baixo para cima; aqui vale o que ele mesmo faz sem
 * stencil, o item inteiro.
 */
public class BottlingMachineRenderer implements BlockEntityRenderer<BottlingMachineBlockEntity, BottlingMachineRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/bottling_machine.png");
    private static final Identifier BASE = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_base.png");
    private static final Identifier COMPONENTS = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_components.png");
    private static final Identifier CONVEYOR = Steelworks.id("textures/block/steelworks/conveyor/conveyor.png");
    /** Quadros da tira da esteira, um por tique ({@code conveyor.png.mcmeta}). */
    private static final int FRAMES = 16;
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 2, 1), new BlockPos(1, 1, 2), new BlockPos(0, 2, 1),
            new BlockPos(2, 2, 1), new BlockPos(1, 3, 0), new BlockPos(-1, 1, 1), new BlockPos(3, 1, 1)};

    /** Um item na esteira: as pilhas que se veem e onde estão (x ao longo da esteira, y com o elevador). */
    record Shown(List<ItemStackRenderState> stacks, float x, float y) {}

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        int frame;
        float lift;
        FluidVariant fluid = FluidVariant.blank();
        float fraction;
        final List<Shown> items = new ArrayList<>();
    }

    private final Map<String, ObjMesh> body;
    private final ObjMesh lift;
    private final ItemModelResolver resolver;

    public BottlingMachineRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadObjectMaterials(Steelworks.id("models/steelworks/bottling_machine.obj"));
        this.lift = ObjMesh.load(Steelworks.id("models/steelworks/bottling_machine_animated.obj"));
        this.resolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** {@code getTransportTime}/{@code getLiftTime}: com os 60 tiques de sempre, 20 e 3,75. */
    @Override
    public void extractRenderState(BottlingMachineBlockEntity machine, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(machine, state, crumbling);
        BlockState block = machine.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        Level level = machine.getLevel();
        state.frame = level == null ? 0 : (int) (level.getGameTime() % FRAMES);
        state.fluid = machine.fluid();
        state.fraction = (float) machine.amount() / BottlingMachineBlockEntity.TANK;
        float time = BottlingMachineBlockEntity.TIME;
        float transport = BottlingMachineBlockEntity.TRANSPORT_TIME, liftTime = BottlingMachineBlockEntity.LIFT_TIME;
        float lift = 0.0F;
        state.items.clear();
        int seed = (int) machine.getBlockPos().asLong();
        int n = 0;
        for (BottlingMachineBlockEntity.Process process : machine.queue()) {
            float tick = Math.min(time, process.tick() + (machine.working() ? partialTick : 0.0F));
            float itemX, itemY = 0.0F;
            if (tick < transport) {
                itemX = 0.5F * tick / transport;
            } else if (tick < time - transport) {
                itemX = 0.5F;
                if (tick < transport + liftTime) lift = (tick - transport) / liftTime;
                else if (tick < time - (transport + liftTime)) lift = 1.0F;
                else lift = 1.0F - (tick - (time - transport - liftTime)) / liftTime;
                lift *= 0.125F;
                if (lift > 0.0625F) itemY += lift - 0.0625F;
            } else {
                itemX = 0.5F + 0.5F * (tick - (time - transport)) / transport;
            }
            List<ItemStackRenderState> stacks = new ArrayList<>();
            for (ItemStack stack : process.display()) {
                ItemStackRenderState render = new ItemStackRenderState();
                this.resolver.updateForTopItem(render, stack, ItemDisplayContext.FIXED, level, null, seed + n++);
                stacks.add(render);
            }
            state.items.add(new Shown(stacks, itemX, itemY));
        }
        state.lift = Math.clamp(lift, 0.0F, 0.125F);
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, machine::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        float vScale = 1.0F / FRAMES, vOffset = state.frame / (float) FRAMES;
        for (Map.Entry<String, ObjMesh> entry : this.body.entrySet()) {
            String key = entry.getKey();
            ObjMesh mesh = entry.getValue();
            if (key.endsWith("/conveyor")) {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(CONVEYOR), (matrix, consumer) -> mesh.draw(matrix, consumer, light, vScale, vOffset));
            } else if (key.startsWith("glass/")) {
                collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            } else {
                Identifier texture = key.endsWith("/multiblock_base") ? BASE : key.endsWith("/multiblock_components") ? COMPONENTS : TEXTURE;
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            }
        }
        // o elevador sobe junto com o item que está debaixo do bico
        pose.pushPose();
        pose.translate(0.0F, state.lift, 0.0F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(COMPONENTS), (matrix, consumer) -> this.lift.draw(matrix, consumer, light));
        pose.popPose();
        // o fluido: uma caixa de 7 pixels de lado no vidro, com até 9 pixels de altura
        if (!state.fluid.isBlank() && state.fraction > 0.0F) {
            TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                    .get(state.fluid.getFluid().defaultFluidState()).stillMaterial().sprite();
            int color = 0xFF000000 | FluidVariantRendering.getColor(state.fluid);
            int fluidLight = FluidVariantAttributes.getLuminance(state.fluid) > 0 ? 0xF000F0 : light;
            float height = state.fraction * 9.0F / 16.0F;
            collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) ->
                    box(matrix, consumer, sprite, color, fluidLight, 0.28125F, 0.876F, 1.28125F, 0.71875F, 0.876F + height, 1.71875F));
        }
        // os itens de pé, do meio da casa de entrada (x 0,25) ao da de saída (x 2,75), no meio da fila de esteiras
        for (Shown shown : state.items) {
            pose.pushPose();
            pose.translate(0.5F + (shown.x() - 0.5F) * 2.5F, 0.5F + shown.y() - 0.15625F, 1.5F);
            pose.scale(0.4375F, 0.4375F, 0.4375F);
            for (ItemStackRenderState item : shown.stacks()) {
                if (!item.isEmpty()) item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /** {@code drawRepeatedFluidSprite} nas seis faces: a textura parada num pedaço do tamanho de cada face. */
    private static void box(PoseStack.Pose m, VertexConsumer c, TextureAtlasSprite sprite, int color, int light,
                            float x0, float y0, float z0, float x1, float y1, float z1) {
        float du = sprite.getU1() - sprite.getU0(), dv = sprite.getV1() - sprite.getV0();
        float u0 = sprite.getU0(), v0 = sprite.getV0();
        float uw = u0 + du * (x1 - x0), vd = v0 + dv * (z1 - z0), vh = v0 + dv * (y1 - y0);
        // em cima e embaixo
        quad(m, c, color, light, 0, 1, 0, x0, y1, z0, u0, v0, x0, y1, z1, u0, vd, x1, y1, z1, uw, vd, x1, y1, z0, uw, v0);
        quad(m, c, color, light, 0, -1, 0, x0, y0, z1, u0, vd, x0, y0, z0, u0, v0, x1, y0, z0, uw, v0, x1, y0, z1, uw, vd);
        // os quatro lados
        quad(m, c, color, light, 0, 0, -1, x1, y1, z0, u0, v0, x1, y0, z0, u0, vh, x0, y0, z0, uw, vh, x0, y1, z0, uw, v0);
        quad(m, c, color, light, 0, 0, 1, x0, y1, z1, u0, v0, x0, y0, z1, u0, vh, x1, y0, z1, uw, vh, x1, y1, z1, uw, v0);
        quad(m, c, color, light, -1, 0, 0, x0, y1, z0, u0, v0, x0, y0, z0, u0, vh, x0, y0, z1, uw, vh, x0, y1, z1, uw, v0);
        quad(m, c, color, light, 1, 0, 0, x1, y1, z1, u0, v0, x1, y0, z1, u0, vh, x1, y0, z0, uw, vh, x1, y1, z0, uw, v0);
    }

    private static void quad(PoseStack.Pose m, VertexConsumer c, int color, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float au, float av, float bx, float by, float bz, float bu, float bv,
                             float cx, float cy, float cz, float cu, float cv, float dx, float dy, float dz, float du, float dv) {
        c.addVertex(m, ax, ay, az).setColor(color).setUv(au, av).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        c.addVertex(m, bx, by, bz).setColor(color).setUv(bu, bv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        c.addVertex(m, cx, cy, cz).setColor(color).setUv(cu, cv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        c.addVertex(m, dx, dy, dz).setColor(color).setUv(du, dv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
