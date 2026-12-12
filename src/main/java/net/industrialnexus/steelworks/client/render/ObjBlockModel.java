package net.industrialnexus.steelworks.client.render;

import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import com.google.gson.JsonArray;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.util.GsonHelper;

/**
 * Modelo de bloco feito de malha ({@code neoforge:obj} do IE), para as malhas que não cabem em caixas: a 26.4 só
 * desenha faces retangulares, e o concreto projetado é uma bola de 198 triângulos. O gerador escreve as faces no
 * próprio modelo ({@code "fabric:type": "industrialnexus:obj"}, lista {@code quads}: x, y, z, u, v de cada um dos
 * quatro cantos, em blocos e na textura inteira; o triângulo repete o último canto) e elas são assadas como as do
 * carregador do NeoForge, na textura {@code #obj}. O resto (pai, texturas, poses do item) é o modelo de sempre, então o
 * mesmo modelo serve ao item.
 */
public final class ObjBlockModel {
    private static final Vector3fc BLOCK_MIDDLE = new Vector3f(0.5F, 0.5F, 0.5F);

    private ObjBlockModel() {}

    public static void register() {
        UnbakedModelDeserializer.register(Steelworks.id("obj"), (json, context) -> {
            CuboidModel base = context.deserialize(json, CuboidModel.class);
            JsonArray array = GsonHelper.getAsJsonArray(json, "quads");
            float[][] quads = new float[array.size()][];
            for (int i = 0; i < quads.length; i++) {
                JsonArray quad = array.get(i).getAsJsonArray();
                if (quad.size() != 20) throw new JsonParseException("face " + i + " com " + quad.size() + " números (são 20)");
                quads[i] = new float[20];
                for (int j = 0; j < 20; j++) quads[i][j] = quad.get(j).getAsFloat();
            }
            return new CuboidModel(new Geometry(quads), base.guiLight(), base.ambientOcclusion(), base.transforms(), base.textureSlots(), base.parent());
        });
    }

    private record Geometry(float[][] quads) implements UnbakedGeometry {
        @Override
        public QuadCollection bake(TextureSlots slots, ModelBaker baker, ModelState state, ModelDebugName name) {
            Material.Baked material = baker.materials().resolveSlot(slots, "obj", name);
            TextureAtlasSprite sprite = material.sprite();
            Transformation transformation = state.transformation();
            Matrix4fc rotation = transformation.getMatrix();
            QuadCollection.Builder builder = new QuadCollection.Builder();
            for (float[] quad : this.quads) {
                Vector3fc[] positions = new Vector3fc[4];
                long[] uvs = new long[4];
                float minU = 1.0F, minV = 1.0F, maxU = 0.0F, maxV = 0.0F;
                for (int i = 0; i < 4; i++) {
                    Vector3f position = new Vector3f(quad[i * 5], quad[i * 5 + 1], quad[i * 5 + 2]);
                    if (transformation != Transformation.IDENTITY) {
                        position.sub(BLOCK_MIDDLE);
                        rotation.transformPosition(position);
                        position.add(BLOCK_MIDDLE);
                    }
                    positions[i] = baker.interner().vector(position);
                    float u = quad[i * 5 + 3], v = quad[i * 5 + 4];
                    minU = Math.min(minU, u);
                    minV = Math.min(minV, v);
                    maxU = Math.max(maxU, u);
                    maxV = Math.max(maxV, v);
                    uvs[i] = UVPair.pack(sprite.getU(u), sprite.getV(v));
                }
                Transparency transparency = material.forceTranslucent() ? Transparency.TRANSLUCENT
                        : sprite.contents().computeTransparency(minU, minV, Math.max(maxU, minU), Math.max(maxV, minV));
                BakedQuad.MaterialInfo info = baker.interner().materialInfo(BakedQuad.MaterialInfo.of(material, transparency, -1, null, 0));
                Vector3f normal = new Vector3f(positions[1]).sub(positions[0]).cross(new Vector3f(positions[2]).sub(positions[0]));
                Direction facing = Direction.getApproximateNearest(normal.x(), normal.y(), normal.z());
                builder.addUnculledFace(new BakedQuad(positions[0], positions[1], positions[2], positions[3],
                        uvs[0], uvs[1], uvs[2], uvs[3], facing, info));
            }
            return builder.build();
        }
    }
}
