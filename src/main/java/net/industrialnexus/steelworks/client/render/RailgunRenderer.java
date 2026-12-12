package net.industrialnexus.steelworks.client.render;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.client.ZoomClient;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * O canhão elétrico ({@code railgun.obj.ie} com {@code RailgunCallbacks} do IE), na camada translúcida como o dele. A
 * luneta aparece com a melhoria; os dissipadores trocam a parte de cima do cano. Pela luneta, na primeira pessoa, ele
 * some da vista.
 */
public final class RailgunRenderer implements SpecialModelRenderer<RailgunRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/railgun.obj");
    private static final Identifier TEXTURE = Steelworks.id("textures/item/steelworks/railgun.png");

    /** Em que mão e de que jeito, posto pelo modelo do item logo antes de ler a pilha. */
    private static @Nullable ItemDisplayContext context;

    private @Nullable Map<String, ObjMesh> groups;

    /** {@code RailgunCallbacks.Key}, mais o sumiço pela luneta ({@code handlePerspective}). */
    public record Key(boolean scope, boolean speed, boolean hidden) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        boolean hidden = ZoomClient.zooming()
                && (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
        return new Key(upgrades.has(ToolUpgrades.SCOPE), upgrades.getFloat(ToolUpgrades.SPEED) > 0.0F, hidden);
    }

    /** {@code shouldRenderGroup}. */
    private static boolean shows(Key key, String group) {
        return switch (group) {
            case "upgrade_scope" -> key.scope();
            case "upgrade_speed" -> key.speed();
            case "barrel_top" -> !key.speed();
            default -> true;
        };
    }

    @Override
    public void submit(@Nullable Key key, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (key == null || key.hidden()) return;
        for (Map.Entry<String, ObjMesh> entry : groups().entrySet()) {
            if (!shows(key, entry.getKey())) continue;
            ObjMesh mesh = entry.getValue();
            collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(-5.44F, -1.06F, -0.94F));
        output.accept(new Vector3f(4.08F, 1.69F, 0.75F));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Key> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<Key> bake(BakingContext context) {
            return new RailgunRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Key>> type() {
            return CODEC;
        }
    }

    /** O modelo do item: sabe em que mão está, para sumir pela luneta. */
    public record ItemModelUnbaked(Identifier base) implements ItemModel.Unbaked {
        public static final MapCodec<ItemModelUnbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("base").forGetter(ItemModelUnbaked::base)
        ).apply(instance, ItemModelUnbaked::new));

        private SpecialModelWrapper.Unbaked special() {
            return new SpecialModelWrapper.Unbaked(this.base, Optional.empty(), new Unbaked());
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            special().resolveDependencies(resolver);
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            ItemModel inner = special().bake(context, transformation);
            return (state, stack, resolver, display, level, owner, seed) -> {
                RailgunRenderer.context = display;
                try {
                    inner.update(state, stack, resolver, display, level, owner, seed);
                } finally {
                    RailgunRenderer.context = null;
                }
            };
        }

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
