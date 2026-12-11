package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Redoma de cultivo ({@code cloche_split}, {@code ClocheCallbacks} e {@code ClocheRenderer} do IE): a malha dos três
 * andares virada para a frente, a terra com a figura de cima do solo (a terra arada molhada para terra, terra grossa,
 * grama e caminho; sem solo, a madeira tratada da malha), o vidro translúcido e a planta crescendo no meio, sem girar.
 */
public class GardenClocheRenderer implements BlockEntityRenderer<GardenClocheBlockEntity, GardenClocheRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/metal_device/cloche.png");
    private static final Identifier TREATED_WOOD = Steelworks.id("block/steelworks/wooden_decoration/treated_wood_vertical");
    private static final Identifier FARMLAND = Identifier.withDefaultNamespace("block/farmland_moist");
    /** {@code registerSoilTexture}: os solos que viram terra arada. */
    private static final Set<Item> TILLED = Set.of(Items.DIRT, Items.COARSE_DIRT, Items.GRASS_BLOCK, Items.DIRT_PATH);
    /**
     * Os quads de cada estado, guardados como no {@code plantQuads} do IE; refeitos quando o modelo do estado muda (uma
     * recarga dos recursos troca o objeto).
     */
    private static final Map<BlockState, Quads> QUADS = new HashMap<>();

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        ItemStack soil = ItemStack.EMPTY;
        float scale;
        List<ClochePlants.Part> plants = List.of();
    }

    private record Quads(BlockStateModel model, List<BakedQuad> quads, int[] tints) {
    }

    private final Map<String, ObjMesh> body;

    public GardenClocheRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadObjectMaterials(Steelworks.id("models/steelworks/garden_cloche.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GardenClocheBlockEntity cloche, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(cloche, state, crumbling);
        state.facing = cloche.facing();
        state.soil = cloche.inventory().getItem(GardenClocheBlockEntity.SLOT_SOIL).copy();
        state.plants = List.of();
        SWRecipes.Cloche recipe = cloche.recipe();
        if (recipe != null) {
            float growth = Math.clamp(cloche.renderGrowth / recipe.time(), 0.0F, 1.0F);
            state.scale = ClochePlants.scale(recipe.render());
            state.plants = ClochePlants.parts(recipe.render(), growth);
        }
        Level level = cloche.getLevel();
        // a planta fica no andar do meio: a luz dele
        if (level != null) state.lightCoords = LightCoordsUtil.getLightCoords(level, cloche.getBlockPos().above());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        pose.pushPose();
        // a malha olha para o norte; o resto gira no sentido do relógio, como o "y" do estado do bloco no IE
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-(state.facing.toYRot() + 180.0F))));
        pose.translate(-0.5F, 0.0F, -0.5F);
        for (Map.Entry<String, ObjMesh> entry : this.body.entrySet()) {
            String key = entry.getKey();
            ObjMesh mesh = entry.getValue();
            if (key.startsWith("glass/")) {
                collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            } else if (key.endsWith("/farmland")) {
                TextureAtlasSprite soil = soilSprite(state.soil);
                if (soil == null) soil = atlas.getSprite(TREATED_WOOD);
                TextureAtlasSprite sprite = soil;
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) ->
                        mesh.draw(matrix, consumer, light, sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1()));
            } else {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            }
        }
        pose.popPose();
        if (state.plants.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.0F, 1.0625F, 0.0F);
        pose.translate((1.0F - state.scale) / 2.0F, 0.0F, (1.0F - state.scale) / 2.0F);
        pose.scale(state.scale, state.scale, state.scale);
        for (ClochePlants.Part part : state.plants) {
            pose.pushPose();
            pose.mulPose(part.transform());
            drawBlock(pose, collector, part.state(), light);
            pose.popPose();
        }
        pose.popPose();
    }

    /** A figura de cima do bloco do solo ({@code getSoilTexture}); nada para o que não é bloco. */
    private static @Nullable TextureAtlasSprite soilSprite(ItemStack soil) {
        if (soil.isEmpty()) return null;
        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (TILLED.contains(soil.getItem())) {
            return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(FARMLAND);
        }
        if (!(soil.getItem() instanceof BlockItem item)) return null;
        BlockState state = item.getBlock().defaultBlockState();
        List<BlockStateModelPart> parts = new ArrayList<>();
        models.get(state).collectParts(RandomSource.create(42L), parts);
        for (BlockStateModelPart part : parts) {
            List<BakedQuad> up = part.getQuads(Direction.UP);
            if (!up.isEmpty()) return up.getFirst().materialInfo().sprite();
        }
        return models.getParticleMaterial(state).sprite();
    }

    private static Quads quads(BlockState state) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockStateModel model = minecraft.getModelManager().getBlockStateModelSet().get(state);
        Quads cached = QUADS.get(state);
        if (cached != null && cached.model() == model) return cached;
        BlockState key = state;
        {
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(RandomSource.create(42L), parts);
            List<BakedQuad> quads = new ArrayList<>();
            for (BlockStateModelPart part : parts) {
                quads.addAll(part.getQuads(null));
                for (Direction direction : Direction.values()) quads.addAll(part.getQuads(direction));
            }
            int[] tints = new int[quads.size()];
            for (int i = 0; i < tints.length; i++) {
                int tintIndex = quads.get(i).materialInfo().tintIndex();
                BlockTintSource source = tintIndex < 0 ? null : minecraft.getBlockColors().getTintSource(key, tintIndex);
                tints[i] = source == null ? -1 : 0xFF000000 | source.color(key);
            }
            Quads made = new Quads(model, List.copyOf(quads), tints);
            QUADS.put(state, made);
            return made;
        }
    }

    /** Os quads do modelo do bloco, com a cor de cada um ({@code renderModelTESRFancy}). */
    private static void drawBlock(PoseStack pose, SubmitNodeCollector collector, BlockState state, int light) {
        Quads quads = quads(state);
        for (int q = 0; q < quads.quads().size(); q++) {
            BakedQuad quad = quads.quads().get(q);
            Identifier atlas = quad.materialInfo().sprite().atlasLocation();
            boolean translucent = "TRANSLUCENT".equals(quad.materialInfo().layer().name());
            int tint = quads.tints()[q];
            Direction normal = quad.direction();
            collector.submitCustomGeometry(pose, translucent ? RenderTypes.entityTranslucent(atlas) : RenderTypes.entityCutout(atlas), (m, c) -> {
                for (int i = 0; i < 4; i++) {
                    Vector3fc position = quad.position(i);
                    long uv = quad.packedUV(i);
                    c.addVertex(m, position.x(), position.y(), position.z()).setColor(tint)
                            .setUv(UVPair.unpackU(uv), UVPair.unpackV(uv))
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                            .setNormal(m, normal.getStepX(), normal.getStepY(), normal.getStepZ());
                }
            });
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
