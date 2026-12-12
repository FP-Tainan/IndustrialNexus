package net.industrialnexus.steelworks.client.render;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.world.entity.monster.illager.AbstractIllager.IllagerArmPose;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.Steelworks;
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
 * O lança-químicos na mão ({@code chemthrower.obj.ie} com {@code ChemthrowerCallbacks} do IE): o corpo, o cabo, a
 * gaiola e os tanques sempre; o tanque grande com a melhoria de capacidade; os tanques extras com o multitanque.
 */
public final class ChemthrowerRenderer implements SpecialModelRenderer<ChemthrowerRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/chemthrower.obj");
    private static final Identifier TEXTURE = Steelworks.id("textures/item/steelworks/chemthrower.png");

    /** Em que mão e de que jeito, e a pose do Baluarte que o segura (fatia 8t), postos pelo modelo do item antes de ler a pilha. */
    private static @Nullable ItemDisplayContext context;
    private static @Nullable IllagerArmPose bulwark;

    private @Nullable Map<String, ObjMesh> groups;

    /** {@code ChemthrowerCallbacks.Key}, mais a pose do Baluarte que o segura ({@code handlePerspective}). */
    public record Key(boolean upgradedCapacity, boolean multitank, @Nullable IllagerArmPose bulwark) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        boolean thirdPerson = context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        return new Key(upgrades.getInt(ToolUpgrades.CAPACITY) > 0, upgrades.has(ToolUpgrades.MULTITANK), thirdPerson ? bulwark : null);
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
        if (key == null) key = new Key(false, false, null);
        if (key.bulwark() != null) {
            // no IE isto vem logo depois da pose do item e antes do meio bloco do desenho de item, que aqui já foi aplicado
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            bulwarkHold(key.bulwark(), pose);
            pose.translate(-0.5F, -0.5F, -0.5F);
            submitGroups(key, pose, collector, light);
            pose.popPose();
        } else submitGroups(key, pose, collector, light);
    }

    /** {@code ChemthrowerCallbacks.handlePerspective} na mão do Baluarte: comemorando ou não. */
    private static void bulwarkHold(IllagerArmPose armPose, PoseStack pose) {
        if (armPose == IllagerArmPose.CELEBRATING) {
            pose.translate(-2.0, -1.25, 0.0);
            pose.rotate(new Quaternionf().rotateY(-1.65806F));
            pose.rotate(new Quaternionf().rotateZ(-0.523599F));
            pose.rotate(new Quaternionf().rotateX(0.349066F));
        } else {
            pose.rotate(new Quaternionf().rotateXYZ(0.0349066F, -0.174533F, -0.174533F));
            pose.translate(-0.875, -0.75, 0.3);
        }
    }

    private void submitGroups(Key key, PoseStack pose, SubmitNodeCollector collector, int light) {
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

    /** O modelo do item: sabe em que mão está e quem o segura, para os ajustes na mão do Baluarte. */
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
                ChemthrowerRenderer.context = display;
                ChemthrowerRenderer.bulwark = owner != null && owner.asLivingEntity() instanceof net.industrialnexus.steelworks.entity.illager.Bulwark holder
                        ? holder.getArmPose() : null;
                try {
                    inner.update(state, stack, resolver, display, level, owner, seed);
                } finally {
                    ChemthrowerRenderer.context = null;
                    ChemthrowerRenderer.bulwark = null;
                }
            };
        }

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
