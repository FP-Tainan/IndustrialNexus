package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity;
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
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.Map;

/**
 * Forno a arco ({@code arc_furnace_split} e {@code ArcFurnaceRenderer} do IE): a carcaça nas coordenadas do mestre; os
 * eletrodos que estão no lugar, pendurados da tampa da torre ({@code arc_furnace_electrodes}), com o brilho
 * ({@code active}) quando ele trabalha; e, depois de cada processo, o metal derretido escorrendo da bica para o caldeirão
 * e enchendo o fundo dele, aceso no escuro.
 */
public class ArcFurnaceRenderer implements BlockEntityRenderer<ArcFurnaceBlockEntity, ArcFurnaceRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/arc_furnace.png");
    private static final Identifier HOT_METAL_STILL = Steelworks.id("block/steelworks/fluid/hot_metal_still");
    private static final Identifier HOT_METAL_FLOW = Steelworks.id("block/steelworks/fluid/hot_metal_flow");
    private static final int FULLBRIGHT = 0xF000F0;
    /** O {@code process} e o {@code speed} do IE: 40 tiques de despejo, 5 para o jorro descer e subir. */
    private static final int POUR = ArcFurnaceBlockEntity.POUR_TIME;
    private static final float SPEED = 5.0F;
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(2, 1, 3), new BlockPos(0, 3, 2), new BlockPos(4, 3, 2),
            new BlockPos(2, 4, 3), new BlockPos(2, 1, 5), new BlockPos(2, 5, 2), new BlockPos(-1, 1, 2), new BlockPos(5, 1, 2)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        final boolean[] electrodes = new boolean[3];
        boolean active;
        int pouring;
    }

    private final Map<String, ObjMesh> body;
    private final Map<String, ObjMesh> electrodes;

    public ArcFurnaceRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadGroups(Steelworks.id("models/steelworks/arc_furnace.obj"));
        this.electrodes = ObjMesh.loadGroups(Steelworks.id("models/steelworks/arc_furnace_electrodes.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ArcFurnaceBlockEntity furnace, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(furnace, state, crumbling);
        BlockState block = furnace.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        for (int i = 0; i < 3; i++) state.electrodes[i] = furnace.hasElectrode(i);
        state.active = furnace.working();
        state.pouring = furnace.pouring();
        Level level = furnace.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, furnace::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        for (ObjMesh mesh : this.body.values()) {
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
        boolean any = false;
        for (int i = 0; i < 3; i++) {
            if (!state.electrodes[i]) continue;
            any = true;
            ObjMesh electrode = this.electrodes.get("electrode" + (i + 1));
            if (electrode != null) {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> electrode.draw(matrix, consumer, light));
            }
        }
        // o IE só desenha o brilho e o metal com algum eletrodo no lugar
        if (any) {
            ObjMesh glow = this.electrodes.get("active");
            if (state.active && glow != null) {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> glow.draw(matrix, consumer, light));
            }
            if (state.pouring > 0) pour(state, pose, collector);
        }
        pose.popPose();
    }

    /**
     * O metal: um fio de 4 pixels saindo da bica (a 1,0625 acima do mestre, duas casas à frente) que desce até o fundo do
     * caldeirão nos 5 primeiros tiques, fica 30 e sobe nos 5 últimos; e a poça do fundo, de 12 pixels, que sobe até 10
     * pixels enquanto ele cai.
     */
    private static void pour(State state, PoseStack pose, SubmitNodeCollector collector) {
        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        TextureAtlasSprite flow = atlas.getSprite(HOT_METAL_FLOW), still = atlas.getSprite(HOT_METAL_STILL);
        int pour = POUR - state.pouring;
        float h = (pour > POUR - SPEED ? (POUR - pour) / SPEED * 27.0F : (pour > SPEED ? 27.0F : pour / SPEED * 27.0F)) / 16.0F;
        float top = 1.0625F;
        if (pour > POUR - SPEED) top += -1.6875F + h;
        float bottom = top - h;
        float spout = 1.0625F;
        float puddle = pour > SPEED ? (pour > POUR - SPEED ? 0.625F : pour / (POUR - SPEED) * 0.625F) : 0.0F;
        float fallBottom = bottom, fallTop = top;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) -> {
            // o fio, em pedaços de uma casa de altura para a textura não esticar
            for (float y = fallBottom; y < fallTop - 0.0001F; y += 1.0F) {
                float y1 = Math.min(y + 1.0F, fallTop);
                box(matrix, consumer, flow, 0.375F, y, 2.375F, 0.625F, y1, 2.625F, true, 0.0F, y1 - y);
            }
            if (puddle > 0.0F) {
                float base = spout - 1.6875F;
                box(matrix, consumer, still, 0.125F, base, 2.125F, 0.875F, base + puddle, 2.875F, false, 0.0F, puddle);
            }
        });
    }

    /**
     * {@code RenderUtils.renderTexturedBox}: as seis faces com o mesmo pedaço da textura, u pelo x da caixa e v pela
     * altura ({@code yForV}) ou pelo z, aceso no escuro.
     */
    private static void box(PoseStack.Pose m, VertexConsumer c, TextureAtlasSprite tex, float x0, float y0, float z0, float x1, float y1, float z1,
                            boolean yForV, float localY0, float localY1) {
        float fx0 = x0 - (float) Math.floor(x0), fx1 = fx0 + (x1 - x0);
        float fz0 = z0 - (float) Math.floor(z0), fz1 = fz0 + (z1 - z0);
        float u0 = tex.getU(fx0), u1 = tex.getU(fx1);
        float v0 = tex.getV(yForV ? localY1 : fz0), v1 = tex.getV(yForV ? localY0 : fz1);
        vertex(m, c, x0, y0, z1, u0, v0, 0, 0, 1);
        vertex(m, c, x1, y0, z1, u1, v0, 0, 0, 1);
        vertex(m, c, x1, y1, z1, u1, v1, 0, 0, 1);
        vertex(m, c, x0, y1, z1, u0, v1, 0, 0, 1);
        vertex(m, c, x0, y1, z0, u0, v0, 0, 0, -1);
        vertex(m, c, x1, y1, z0, u1, v0, 0, 0, -1);
        vertex(m, c, x1, y0, z0, u1, v1, 0, 0, -1);
        vertex(m, c, x0, y0, z0, u0, v1, 0, 0, -1);
        vertex(m, c, x0, y0, z0, u0, v0, 0, -1, 0);
        vertex(m, c, x1, y0, z0, u1, v0, 0, -1, 0);
        vertex(m, c, x1, y0, z1, u1, v1, 0, -1, 0);
        vertex(m, c, x0, y0, z1, u0, v1, 0, -1, 0);
        vertex(m, c, x0, y1, z1, u0, v0, 0, 1, 0);
        vertex(m, c, x1, y1, z1, u1, v0, 0, 1, 0);
        vertex(m, c, x1, y1, z0, u1, v1, 0, 1, 0);
        vertex(m, c, x0, y1, z0, u0, v1, 0, 1, 0);
        vertex(m, c, x0, y0, z0, u0, v0, -1, 0, 0);
        vertex(m, c, x0, y0, z1, u1, v0, -1, 0, 0);
        vertex(m, c, x0, y1, z1, u1, v1, -1, 0, 0);
        vertex(m, c, x0, y1, z0, u0, v1, -1, 0, 0);
        vertex(m, c, x1, y1, z0, u0, v0, 1, 0, 0);
        vertex(m, c, x1, y1, z1, u1, v0, 1, 0, 0);
        vertex(m, c, x1, y0, z1, u1, v1, 1, 0, 0);
        vertex(m, c, x1, y0, z0, u0, v1, 1, 0, 0);
    }

    private static void vertex(PoseStack.Pose m, VertexConsumer c, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        c.addVertex(m, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULLBRIGHT).setNormal(m, nx, ny, nz);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
