package net.industrialnexus.steelworks.client.render;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.world.entity.monster.illager.AbstractIllager.IllagerArmPose;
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
    /** A pose do Fuzileiro que o segura (fatia 8s), posta junto. */
    private static @Nullable IllagerArmPose fusilier;

    private @Nullable Map<String, ObjMesh> groups;

    /** {@code RailgunCallbacks.Key}, mais o sumiço pela luneta e a pose do Fuzileiro que o segura ({@code handlePerspective}). */
    public record Key(boolean scope, boolean speed, boolean hidden,
            @Nullable IllagerArmPose fusilier) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        boolean hidden = ZoomClient.zooming()
                && (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
        boolean thirdPerson = context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        return new Key(upgrades.has(ToolUpgrades.SCOPE), upgrades.getFloat(ToolUpgrades.SPEED) > 0.0F, hidden, thirdPerson ? fusilier : null);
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
        if (key.fusilier() != null) {
            // no IE isto vem logo depois da pose do item e antes do meio bloco do desenho de item, que aqui já foi aplicado
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            fusilierHold(key.fusilier(), pose);
            pose.translate(-0.5F, -0.5F, -0.5F);
            submitGroups(key, pose, collector, light);
            pose.popPose();
        } else submitGroups(key, pose, collector, light);
    }

    /** {@code RailgunCallbacks.handlePerspective} na mão do Fuzileiro: mirando, comemorando ou à toa. */
    private static void fusilierHold(IllagerArmPose armPose, PoseStack pose) {
        switch (armPose) {
            case CROSSBOW_HOLD -> {
                pose.rotate(new org.joml.Quaternionf().rotateXYZ(-0.174533F, -0.261799F, -0.698132F));
                pose.translate(0.5, -2.5, 0.75);
            }
            case CELEBRATING -> {
                pose.translate(-4.5, -4.0, 2.0);
                pose.rotate(new org.joml.Quaternionf().rotateY(-1.65806F));
                pose.rotate(new org.joml.Quaternionf().rotateZ(-0.872665F));
                pose.rotate(new org.joml.Quaternionf().rotateX(0.349066F));
            }
            default -> {
                pose.rotate(new org.joml.Quaternionf().rotateXYZ(-0.139626F, 0.0F, 1.91986F));
                pose.translate(4.75, 4.0, 0.0);
            }
        }
    }

    private void submitGroups(Key key, PoseStack pose, SubmitNodeCollector collector, int light) {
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
                RailgunRenderer.fusilier = owner != null && owner.asLivingEntity() instanceof net.industrialnexus.steelworks.entity.illager.Fusilier holder
                        ? holder.getArmPose() : null;
                try {
                    inner.update(state, stack, resolver, display, level, owner, seed);
                } finally {
                    RailgunRenderer.context = null;
                    RailgunRenderer.fusilier = null;
                }
            };
        }

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
