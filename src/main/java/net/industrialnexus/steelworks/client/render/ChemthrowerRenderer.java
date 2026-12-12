package net.industrialnexus.steelworks.client.render;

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
 * O lança-químicos na mão ({@code chemthrower.obj.ie} com {@code ChemthrowerCallbacks} do IE): o corpo, o cabo, a
 * gaiola e os tanques sempre; o tanque grande com a melhoria de capacidade; os tanques extras com o multitanque.
 */
public final class ChemthrowerRenderer implements SpecialModelRenderer<ChemthrowerRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/chemthrower.obj");
    private static final Identifier TEXTURE = Steelworks.id("textures/item/steelworks/chemthrower.png");

    private @Nullable Map<String, ObjMesh> groups;

    /** {@code ChemthrowerCallbacks.Key}. */
    public record Key(boolean upgradedCapacity, boolean multitank) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        return new Key(upgrades.getInt(ToolUpgrades.CAPACITY) > 0, upgrades.has(ToolUpgrades.MULTITANK));
    }

    /** {@code shouldRenderGroup}. */
    private static boolean shows(Key key, String group) {
        return switch (group) {
            case "large_tank" -> key.upgradedCapacity();
            case "multi_tank" -> key.multitank();
            default -> true;
        };
    }

    @Override
    public void submit(@Nullable Key key, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (key == null) key = new Key(false, false);
        for (Map.Entry<String, ObjMesh> entry : groups().entrySet()) {
            if (!shows(key, entry.getKey())) continue;
            ObjMesh mesh = entry.getValue();
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(-1.25F, -1.27F, -0.88F));
        output.accept(new Vector3f(2.89F, 0.79F, 0.72F));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Key> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<Key> bake(BakingContext context) {
            return new ChemthrowerRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Key>> type() {
            return CODEC;
        }
    }
}
