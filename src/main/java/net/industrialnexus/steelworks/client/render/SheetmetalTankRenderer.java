package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.SheetmetalTankBlockEntity;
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
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * Tanque de chapa ({@code SheetmetalTankRenderer} e o modelo {@code tank_split} do IE): a malha {@code tank.obj} e, nas
 * quatro faces, o mostrador — um quadro escuro de 1,5 bloco com o fluido subindo no quadrado de dentro, na altura da
 * terceira e da quarta camada.
 */
public class SheetmetalTankRenderer implements BlockEntityRenderer<SheetmetalTankBlockEntity, SheetmetalTankRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/tank.png");
    /** O fundo do mostrador: concreto branco tingido de cinza-escuro dá o 34, 34, 34 do IE. */
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/block/white_concrete.png");
    private static final int BACKGROUND_COLOR = 0xFF292929;
    /** Distância do meio do tanque até o mostrador (a face de fora fica em 1,5). */
    private static final float FACE = 1.496F;
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 5, 1), new BlockPos(1, 2, 3), new BlockPos(1, 2, -1),
            new BlockPos(-1, 2, 1), new BlockPos(3, 2, 1), new BlockPos(1, 0, 2)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        FluidVariant fluid = FluidVariant.blank();
        float ratio;
    }

    private final ObjMesh body;

    public SheetmetalTankRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.load(Steelworks.id("models/steelworks/tank.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SheetmetalTankBlockEntity tank, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(tank, state, crumbling);
        BlockState block = tank.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        state.fluid = tank.fluid();
        state.ratio = tank.ratio();
        Level level = tank.getLevel();
        if (level != null) state.lightCoords = probeLight(level, tank::world, LIGHT_PROBES);
    }

    /** A luz mais forte das casas de fora encostadas na estrutura. */
    static int probeLight(Level level, java.util.function.Function<BlockPos, BlockPos> world, BlockPos[] probes) {
        int blockLight = 0, skyLight = 0;
        for (BlockPos probe : probes) {
            int coords = LightCoordsUtil.getLightCoords(level, world.apply(probe));
            blockLight = Math.max(blockLight, LightCoordsUtil.block(coords));
            skyLight = Math.max(skyLight, LightCoordsUtil.sky(coords));
        }
        return LightCoordsUtil.pack(blockLight, skyLight);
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

        boolean filled = !state.fluid.isBlank() && state.ratio > 0.0F;
        TextureAtlasSprite sprite = filled ? Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(state.fluid.getFluid().defaultFluidState()).stillMaterial().sprite() : null;
        int color = filled ? 0xFF000000 | FluidVariantRendering.getColor(state.fluid) : 0;
        int fluidLight = filled && FluidVariantAttributes.getLuminance(state.fluid) > 0 ? 0xF000F0 : light;
        float height = Math.min(1.0F, state.ratio);
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.rotate(new Quaternionf().rotateY((float) (side * Math.PI / 2)));
            collector.submitCustomGeometry(pose, RenderTypes.entitySolid(BACKGROUND), (matrix, consumer) ->
                    quad(matrix, consumer, BACKGROUND_COLOR, light, -0.75F, 2.25F, 0.75F, 3.75F, FACE, 0.0F, 0.0F, 1.0F, 1.0F));
            if (sprite != null) {
                float v0 = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * (1.0F - height);
                collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) ->
                        quad(matrix, consumer, color, fluidLight, -0.5F, 2.5F, 0.5F, 2.5F + height, FACE + 0.0005F,
                                sprite.getU0(), v0, sprite.getU1(), sprite.getV1()));
            }
            pose.popPose();
        }
    }

    /** Quadro virado para +z, no plano {@code z}; UV de cima para baixo. */
    private static void quad(PoseStack.Pose m, VertexConsumer c, int color, int light, float x0, float y0, float x1, float y1,
                             float z, float u0, float vTop, float u1, float vBottom) {
        vertex(m, c, color, light, x0, y0, z, u0, vBottom);
        vertex(m, c, color, light, x1, y0, z, u1, vBottom);
        vertex(m, c, color, light, x1, y1, z, u1, vTop);
        vertex(m, c, color, light, x0, y1, z, u0, vTop);
    }

    private static void vertex(PoseStack.Pose m, VertexConsumer c, int color, int light, float x, float y, float z, float u, float v) {
        c.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, 0, 0, 1);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
