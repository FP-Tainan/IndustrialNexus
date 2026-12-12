package net.industrialnexus.steelworks.client.render;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * A mochila acumuladora ({@code powerpack.obj} com {@code PowerpackCallbacks} do IE), na camada translúcida como a dele:
 * a antena, o carregador por indução e a bobina aparecem com as melhorias. O mastro do estandarte só aparece nas costas,
 * com um estandarte posto, e o pano é desenhado à parte, camada por camada ({@link #submitBanner}).
 */
public final class PowerpackRenderer implements SpecialModelRenderer<PowerpackRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/powerpack.obj");
    private static final Identifier TEXTURE = Steelworks.id("textures/item/steelworks/powerpack.png");
    private static @Nullable Map<String, ObjMesh> groups;

    /** {@code THIRD_PERSON_PASS}: 0 o item, 1 nas costas com estandarte (mostra o mastro), 2 o pano do estandarte. */
    public static final int ITEM = 0, WORN_WITH_BANNER = 1, BANNER = 2;

    /** {@code PowerpackCallbacks.Key}, sem a passada. */
    public record Key(boolean antenna, boolean induction, boolean tesla) {
        public static Key of(ItemStack pack) {
            ToolUpgrades upgrades = UpgradeableTool.upgrades(pack);
            return new Key(upgrades.has(ToolUpgrades.ANTENNA), upgrades.has(ToolUpgrades.INDUCTION), upgrades.has(ToolUpgrades.TESLA));
        }
    }

    /** Uma camada do pano: a textura do padrão no escudo e a cor do corante. */
    public record BannerLayer(Identifier texture, int color) {}

    private static Map<String, ObjMesh> groups() {
        if (groups == null) groups = ObjMesh.loadGroups(MESH);
        return groups;
    }

    /** Esquece a malha, para recarregar com os recursos. */
    public static void clear() {
        groups = null;
    }

    /** {@code shouldRenderGroup}; o pano grande é o dos shaders, que o porte ainda não tem. */
    private static boolean shows(Key key, int pass, String group) {
        if (pass == BANNER || "banner".equals(group)) return pass == BANNER && "banner".equals(group);
        if ("big_banner".equals(group)) return false;
        return switch (group) {
            case "banner_post" -> pass == WORN_WITH_BANNER;
            case "antenna" -> key.antenna();
            case "induction", "induction_tubes" -> key.induction();
            case "tesla_coil" -> key.tesla();
            default -> true;
        };
    }

    /** A mochila na passada dada (item ou costas), com a malha em coordenadas de bloco já posta. */
    public static void submitPack(Key key, int pass, PoseStack pose, SubmitNodeCollector collector, int light) {
        for (Map.Entry<String, ObjMesh> entry : groups().entrySet()) {
            if (!shows(key, pass, entry.getKey())) continue;
            ObjMesh mesh = entry.getValue();
            collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
    }

    /**
     * O pano do estandarte ({@code getBannerLayers}): só os padrões, cada um com a textura dele no escudo e a cor do
     * corante. Como no IE da 1.21, a cor de fundo do estandarte fica de fora (a lista de padrões não a traz mais). O
     * material do pano usa UV absoluto no IE: a coordenada da malha cai no rosto do escudo, sem a virada do V.
     */
    public static void submitBanner(List<BannerLayer> layers, PoseStack pose, SubmitNodeCollector collector, int light) {
        ObjMesh mesh = groups().get("banner");
        if (mesh == null) return;
        for (BannerLayer layer : layers) {
            int color = 0xFF000000 | layer.color();
            collector.submitCustomGeometry(pose, RenderTypes.entityCutoutZOffset(layer.texture()),
                    (matrix, consumer) -> mesh.drawAbsoluteUv(matrix, consumer, light, color));
        }
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        return Key.of(stack);
    }

    @Override
    public void submit(@Nullable Key key, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (key != null) submitPack(key, ITEM, pose, collector, light);
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(-0.5F, -0.875F, -1.0625F));
        output.accept(new Vector3f(0.5F, 1.1875F, 0.125F));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Key> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<Key> bake(BakingContext context) {
            clear();
            return new PowerpackRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Key>> type() {
            return CODEC;
        }
    }
}
