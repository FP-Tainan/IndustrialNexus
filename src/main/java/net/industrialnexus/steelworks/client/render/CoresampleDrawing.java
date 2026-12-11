package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.industrialnexus.steelworks.item.CoresampleItem;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A coluna do testemunho ({@code ModelCoresample} do IE): um prisma de 4×4×16 pixels no meio do bloco, com uma faixa
 * por minério das misturas — mais alta quanto maior a chance — pintada com a textura do bloco do minério. Em cima e
 * embaixo, a pedra da mistura; sem veio nenhum, pedra por toda a volta.
 *
 * <p>As faces guardam o bloco, não a textura: a textura é procurada a cada quadro, e um atlas novo (troca de pacote
 * de recursos) não deixa nada velho no cache.
 */
public final class CoresampleDrawing {
    private static final float WIDTH = 0.25F, DEPTH = 0.25F;
    private static final float W_OFF = (1 - WIDTH) / 2, D_OFF = (1 - DEPTH) / 2;
    private static final Map<List<Identifier>, List<Face>> CACHE = new ConcurrentHashMap<>();

    /**
     * Uma face: os quatro cantos, as UVs em pixels ({@code u0, v0, u1, v1}, na ordem de {@code createBakedQuad} do
     * IE) e o sombreado de face que o IE grava na cor ({@code QuadLighter.calculateShade}).
     */
    record Face(Block block, float[] corners, float[] uvs, float nx, float ny, float nz) {
        float shade() {
            if (this.ny < 0) return 0.5F;
            if (this.ny > 0) return 1.0F;
            return this.nz != 0 ? 0.8F : 0.6F;
        }
    }

    private CoresampleDrawing() {
    }

    /** As misturas de um testemunho, na ordem dos veios, só as que existem ({@code getMineralMixes}). */
    public static List<Identifier> minerals(ItemStack stack) {
        CoresampleItem.Data data = stack.getOrDefault(SWComponents.CORESAMPLE.get(), CoresampleItem.Data.EMPTY);
        List<Identifier> out = new ArrayList<>();
        for (CoresampleItem.VeinSample vein : data.veins()) {
            if (SWRecipes.mineral(vein.mineral()) != null) out.add(vein.mineral());
        }
        return List.copyOf(out);
    }

    /** As misturas mudaram (recarga dos datapacks, entrada num servidor): as colunas se refazem. */
    public static void clear() {
        CACHE.clear();
    }

    public static void draw(List<Identifier> minerals, PoseStack.Pose pose, VertexConsumer consumer, int light, int overlay) {
        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        for (Face face : CACHE.computeIfAbsent(minerals, CoresampleDrawing::build)) {
            TextureAtlasSprite sprite = models.getParticleMaterial(face.block().defaultBlockState()).sprite();
            float shade = face.shade();
            int grey = Math.round(shade * 255);
            int color = 0xFF000000 | grey << 16 | grey << 8 | grey;
            float[] c = face.corners(), uv = face.uvs();
            // createBakedQuad sem inverter: (u0,v0) (u0,v1) (u1,v1) (u1,v0)
            float[][] corner = {{uv[0], uv[1]}, {uv[0], uv[3]}, {uv[2], uv[3]}, {uv[2], uv[1]}};
            for (int i = 0; i < 4; i++) {
                consumer.addVertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(color)
                        .setUv(sprite.getU(corner[i][0] / 16F), sprite.getV(corner[i][1] / 16F))
                        .setOverlay(overlay).setLight(light).setNormal(pose, face.nx(), face.ny(), face.nz());
            }
        }
    }

    private static List<Face> build(List<Identifier> ids) {
        List<Face> faces = new ArrayList<>();
        List<SWRecipes.MineralMix> mixes = new ArrayList<>();
        for (Identifier id : ids) {
            SWRecipes.MineralMix mix = SWRecipes.mineral(id);
            if (mix != null) mixes.add(mix);
        }
        int pixelLength = 0;
        List<Block> oreBlocks = new ArrayList<>();
        List<Integer> oreWeights = new ArrayList<>();
        Block stone = Blocks.STONE;
        if (!mixes.isEmpty()) {
            int allocated = 16 / mixes.size();
            for (SWRecipes.MineralMix mix : mixes) {
                for (SWRecipes.MineralChance ore : mix.ores()) {
                    if (ore.item() == null) continue;
                    int weight = Math.round(allocated * ore.chance());
                    Block block = Block.byItem(ore.item());
                    if (block == Blocks.AIR) block = mix.background();
                    oreBlocks.add(block);
                    oreWeights.add(weight);
                    pixelLength += weight;
                }
                stone = mix.background();
            }
        } else {
            pixelLength = 16;
        }
        float x0 = W_OFF, x1 = W_OFF + WIDTH, z0 = D_OFF, z1 = D_OFF + DEPTH;
        float[] stoneUvs = {16 * W_OFF, 16 * D_OFF, 16 * (W_OFF + WIDTH), 16 * (D_OFF + DEPTH)};
        faces.add(new Face(stone, new float[]{x0, 0, z0, x1, 0, z0, x1, 0, z1, x0, 0, z1}, stoneUvs, 0, -1, 0));
        faces.add(new Face(stone, new float[]{x0, 1, z0, x0, 1, z1, x1, 1, z1, x1, 1, z0}, stoneUvs, 0, 1, 0));
        if (oreBlocks.isEmpty()) {
            sides(faces, stone, 0, 1, 0, 16);
        } else {
            float h = 0;
            for (int i = 0; i < oreBlocks.size(); i++) {
                int weight = oreWeights.get(i);
                int v = weight > 8 ? 16 - weight : 8;
                float h1 = weight / (float) pixelLength;
                sides(faces, oreBlocks.get(i), h, h + h1, v, v + weight);
                h += h1;
            }
        }
        return List.copyOf(faces);
    }

    /** As quatro faces de lado de uma faixa, de {@code y0} a {@code y1}; cada uma com um quarto da largura da textura. */
    private static void sides(List<Face> faces, Block block, float y0, float y1, float v0, float v1) {
        float x0 = W_OFF, x1 = W_OFF + WIDTH, z0 = D_OFF, z1 = D_OFF + DEPTH;
        faces.add(new Face(block, new float[]{x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0}, new float[]{0, v0, 4, v1}, 0, 0, -1));
        faces.add(new Face(block, new float[]{x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1}, new float[]{8, v0, 12, v1}, 0, 0, 1));
        faces.add(new Face(block, new float[]{x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0}, new float[]{12, v0, 16, v1}, -1, 0, 0));
        faces.add(new Face(block, new float[]{x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}, new float[]{4, v0, 8, v1}, 1, 0, 0));
    }
}
