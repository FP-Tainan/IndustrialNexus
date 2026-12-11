package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * As faces de uma malha do IE que o modelo de bloco da 26.4 não desenha ({@link ObjMesh#sloped()}), no item: vai junto
 * do modelo de bloco num {@code minecraft:composite}, com a mesma pose. Cada parte é {@code objeto/material} da malha
 * (ou {@code *}, a malha inteira) com a sua textura. Com {@code all}, desenha a parte inteira (o holofote, que não tem
 * modelo de bloco); as partes em {@code translucent} vão translúcidas (o vidro).
 */
public final class ObjSlopedItemRenderer implements SpecialModelRenderer<Void> {
    private final Identifier mesh;
    private final Map<String, Identifier> parts;
    private final boolean all;
    private final List<String> translucent;
    private List<Part> loaded;

    private record Part(ObjMesh mesh, Identifier texture, boolean translucent) {}

    private ObjSlopedItemRenderer(Identifier mesh, Map<String, Identifier> parts, boolean all, List<String> translucent) {
        this.mesh = mesh;
        this.parts = parts;
        this.all = all;
        this.translucent = translucent;
    }

    /** Lida no primeiro desenho, com os recursos já carregados. */
    private List<Part> loaded() {
        if (this.loaded == null) {
            List<Part> out = new ArrayList<>();
            Map<String, ObjMesh> groups = this.parts.containsKey("*") ? Map.of("*", ObjMesh.load(this.mesh)) : ObjMesh.loadObjectMaterials(this.mesh);
            this.parts.forEach((key, texture) -> {
                ObjMesh part = groups.get(key);
                if (part != null) out.add(new Part(this.all ? part : part.sloped(), texture, this.translucent.contains(key)));
            });
            this.loaded = out;
        }
        return this.loaded;
    }

    @Override
    public void submit(Void argument, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        for (Part part : loaded()) {
            if (part.mesh().isEmpty()) continue;
            collector.submitCustomGeometry(pose, part.translucent() ? RenderTypes.entityTranslucent(part.texture()) : RenderTypes.entityCutout(part.texture()),
                    (matrix, consumer) -> part.mesh().draw(matrix, consumer, light));
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0, 0, 0));
        output.accept(new Vector3f(1, 1, 1));
    }

    @Override
    public Void extractArgument(ItemStack stack) {
        return null;
    }

    public record Unbaked(Identifier mesh, Map<String, Identifier> parts, boolean all, List<String> translucent) implements SpecialModelRenderer.Unbaked<Void> {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("mesh").forGetter(Unbaked::mesh),
                Codec.unboundedMap(Codec.STRING, Identifier.CODEC).fieldOf("parts").forGetter(Unbaked::parts),
                Codec.BOOL.optionalFieldOf("all", false).forGetter(Unbaked::all),
                Codec.STRING.listOf().optionalFieldOf("translucent", List.of()).forGetter(Unbaked::translucent)
        ).apply(instance, Unbaked::new));

        @Override
        public SpecialModelRenderer<Void> bake(BakingContext context) {
            return new ObjSlopedItemRenderer(this.mesh, this.parts, this.all, this.translucent);
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Void>> type() {
            return CODEC;
        }
    }
}
