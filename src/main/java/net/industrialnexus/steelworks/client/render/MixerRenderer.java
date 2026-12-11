package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.MixerBlockEntity;
import net.industrialnexus.steelworks.fluid.MultiFluidTank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Misturador ({@code mixer_split} e {@code MixerRenderer} do IE): a malha parada nas coordenadas do mestre; a pá
 * {@code mixer_agitator.obj} girando no meio da cuba; e o fluido de cada camada do tanque, do de baixo para o de
 * cima, como um quadro de 26/16 de lado na altura em que a camada acaba.
 */
public class MixerRenderer implements BlockEntityRenderer<MixerBlockEntity, MixerRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/mixer.png");
    private static final Identifier BASE = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_base.png");
    private static final Identifier COMPONENTS = Steelworks.id("textures/block/steelworks/multiblocks/multiblock_components.png");
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 2, 0), new BlockPos(2, 2, 1), new BlockPos(1, 1, -1),
            new BlockPos(3, 1, 1), new BlockPos(1, 1, 2)};

    /** Uma camada: o fluido e a fração do tanque que ocupa. */
    record Layer(FluidVariant fluid, float fraction) {}

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        float agitator;
        /** Do de baixo (desenhado primeiro) para o de cima. */
        final List<Layer> layers = new ArrayList<>();
    }

    private final Map<String, ObjMesh> body;
    private final ObjMesh agitator;

    public MixerRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadMaterials(Steelworks.id("models/steelworks/mixer.obj"));
        this.agitator = ObjMesh.load(Steelworks.id("models/steelworks/mixer_agitator.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MixerBlockEntity mixer, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(mixer, state, crumbling);
        BlockState block = mixer.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        state.agitator = mixer.agitatorRotation(partialTick);
        state.layers.clear();
        List<MultiFluidTank.Entry> fluids = mixer.tank().fluids();
        for (int i = fluids.size() - 1; i >= 0; i--) {
            MultiFluidTank.Entry entry = fluids.get(i);
            state.layers.add(new Layer(entry.variant(), (float) entry.amount() / mixer.tank().capacity()));
        }
        Level level = mixer.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, mixer::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        for (Map.Entry<String, ObjMesh> entry : this.body.entrySet()) {
            Identifier texture = switch (entry.getKey()) {
                case "multiblock_base" -> BASE;
                case "multiblock_components" -> COMPONENTS;
                default -> TEXTURE;
            };
            ObjMesh mesh = entry.getValue();
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
        // a pá: no meio da cuba (o canto entre as quatro chapas), girando em volta do eixo de pé
        pose.pushPose();
        pose.translate(1.0F, 0.5F, 0.0F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(state.agitator)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.agitator.draw(matrix, consumer, light));
        pose.popPose();
        // o fluido: do fundo da cuba para cima, cada camada no topo da sua altura
        pose.translate(1.0F, -0.125F, 0.0F);
        float height = 0.0F;
        boolean first = true;
        for (Layer layer : state.layers) {
            float own = layer.fraction() * 1.0625F;
            height += own;
            float half = (first && own < 0.125F ? 16.0F + own / 0.0125F : 26.0F) / 32.0F;
            first = false;
            if (layer.fluid().isBlank()) continue;
            TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                    .get(layer.fluid().getFluid().defaultFluidState()).stillMaterial().sprite();
            int color = 0xFF000000 | FluidVariantRendering.getColor(layer.fluid());
            int fluidLight = FluidVariantAttributes.getLuminance(layer.fluid()) > 0 ? 0xF000F0 : light;
            float y = height;
            collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) ->
                    surface(matrix, consumer, sprite, color, fluidLight, -half, half, y));
        }
        pose.popPose();
    }

    /** {@code drawRepeatedFluidSprite}: a textura parada repetida a cada bloco, num quadro deitado virado para cima. */
    private static void surface(PoseStack.Pose m, VertexConsumer c, TextureAtlasSprite sprite, int color, int light, float from, float to, float y) {
        for (float x0 = from; x0 < to; x0 += 1.0F) {
            float x1 = Math.min(to, x0 + 1.0F);
            for (float z0 = from; z0 < to; z0 += 1.0F) {
                float z1 = Math.min(to, z0 + 1.0F);
                float u0 = sprite.getU0(), v0 = sprite.getV0();
                float u1 = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * (x1 - x0);
                float v1 = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * (z1 - z0);
                vertex(m, c, color, light, x0, y, z0, u0, v0);
                vertex(m, c, color, light, x0, y, z1, u0, v1);
                vertex(m, c, color, light, x1, y, z1, u1, v1);
                vertex(m, c, color, light, x1, y, z0, u1, v0);
            }
        }
    }

    private static void vertex(PoseStack.Pose m, VertexConsumer c, int color, int light, float x, float y, float z, float u, float v) {
        c.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, 0, 1, 0);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
