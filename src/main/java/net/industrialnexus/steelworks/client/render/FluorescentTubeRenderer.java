package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.FluorescentTubeItem;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.Map;
import java.util.function.Consumer;

/**
 * A lâmpada fluorescente ({@code fluorescent_tube.obj.ie} com {@code FluorescentTubeCallbacks}): o tubo na cor dela,
 * escurecido a 30% apagado; aceso, clareia com a força do choque, treme um pouco e brilha no escuro. As pontas são
 * quase pretas. O IE pede a textura {@code white16}, que não vem no jar dele; aqui vai a branca.
 */
public final class FluorescentTubeRenderer implements SpecialModelRenderer<FluorescentTubeRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/fluorescent_tube.obj");
    private static final Identifier TEXTURE = Steelworks.id("textures/item/steelworks/white.png");
    /** As pontas ({@code Color4(0.067, 0.067, 0.067, 1)}). */
    private static final int ENDS = 0xFF111111;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final RandomSource RANDOM = RandomSource.create();

    private @Nullable Map<String, ObjMesh> groups;

    /** {@code FluorescentTubeCallbacks.Key}: a cor do tubo já com o brilho, e se está aceso (brilha no escuro). */
    public record Key(int tube, boolean lit) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    /** {@code extractKey}: 30% apagada; acesa, mais 68% da força e um tremor de até 10%. */
    public static Key key(FluorescentTubeItem.Colour colour, @Nullable FluorescentTubeItem.LitState lit) {
        float min = 0.3F + (lit != null ? lit.strength() * 0.68F : 0.0F);
        float mult = min + (lit != null ? RANDOM.nextFloat() * Math.clamp(1.0F - min, 0.0F, 0.1F) : 0.0F);
        return new Key(0xFF000000 | colour.rgb(mult), lit != null);
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        return key(FluorescentTubeItem.colour(stack), stack.get(SWComponents.TUBE_LIT.get()));
    }

    @Override
    public void submit(@Nullable Key key, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (key == null) return;
        for (Map.Entry<String, ObjMesh> entry : groups().entrySet()) {
            ObjMesh mesh = entry.getValue();
            boolean tube = "tube".equals(entry.getKey());
            int colour = tube ? key.tube() : ENDS;
            int partLight = tube && key.lit() ? FULL_BRIGHT : light;
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, partLight, colour));
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0.4375F, 0.0F, 0.4375F));
        output.accept(new Vector3f(0.5625F, 1.0F, 0.5625F));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Key> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<Key> bake(BakingContext context) {
            return new FluorescentTubeRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Key>> type() {
            return CODEC;
        }
    }
}
