package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;
import java.util.function.Consumer;

/** O testemunho na mão, no chão e na moldura: a coluna de {@link CoresampleDrawing}, sem transformação nenhuma (como no IE). */
public final class CoresampleItemRenderer implements SpecialModelRenderer<List<Identifier>> {
    @Override
    public void submit(List<Identifier> minerals, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS),
                (matrix, consumer) -> CoresampleDrawing.draw(minerals, matrix, consumer, light, overlay));
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0.375F, 0, 0.375F));
        output.accept(new Vector3f(0.625F, 1, 0.625F));
    }

    @Override
    public List<Identifier> extractArgument(ItemStack stack) {
        return CoresampleDrawing.minerals(stack);
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<List<Identifier>> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<List<Identifier>> bake(BakingContext context) {
            return new CoresampleItemRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<List<Identifier>>> type() {
            return CODEC;
        }
    }
}
