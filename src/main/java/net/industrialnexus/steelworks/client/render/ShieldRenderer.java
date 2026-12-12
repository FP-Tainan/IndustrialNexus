package net.industrialnexus.steelworks.client.render;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * O escudo de placas pesadas ({@code shield.obj.ie} com {@code ShieldCallbacks} do IE), na camada translúcida como o
 * dele: a lâmpada e os emissores aparecem com as melhorias e, aparando, o escudo vem para a frente do corpo
 * ({@code handlePerspective}).
 */
public final class ShieldRenderer implements SpecialModelRenderer<ShieldRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/shield.obj");
    private static final Identifier TEXTURE = Steelworks.id("textures/item/steelworks/shield.png");

    /** Em que mão e de quem, posto pelo modelo do item logo antes de ler a pilha. */
    private static @Nullable ItemDisplayContext context;
    private static @Nullable ItemOwner owner;

    private @Nullable Map<String, ObjMesh> groups;

    /** Como a pose do item muda: na tela, o giro {@code right_rotation} do IE; aparando, a pose de cada mão. */
    public enum Pose { NONE, GUI, FIRST_RIGHT, THIRD_RIGHT, FIRST_LEFT, THIRD_LEFT }

    /** {@code ShieldCallbacks.Key}, mais a pose. */
    public record Key(boolean flash, boolean shock, Pose pose) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        return new Key(upgrades.has(ToolUpgrades.FLASH), upgrades.has(ToolUpgrades.SHOCK), pose(context, owner));
    }

    /** {@code handlePerspective}: só na mão que está aparando com ele. */
    private static Pose pose(@Nullable ItemDisplayContext display, @Nullable ItemOwner itemOwner) {
        if (display == ItemDisplayContext.GUI) return Pose.GUI;
        LivingEntity holder = itemOwner == null ? null : itemOwner.asLivingEntity();
        if (display == null || holder == null || !holder.isUsingItem()) return Pose.NONE;
        boolean leftHand = display == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || display == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        boolean rightHand = display == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || display == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (!leftHand && !rightHand) return Pose.NONE;
        boolean leftIsMain = holder.getMainArm() == HumanoidArm.LEFT;
        InteractionHand inHand = leftIsMain == leftHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (holder.getUsedItemHand() != inHand) return Pose.NONE;
        return switch (display) {
            case FIRST_PERSON_RIGHT_HAND -> Pose.FIRST_RIGHT;
            case THIRD_PERSON_RIGHT_HAND -> Pose.THIRD_RIGHT;
            case FIRST_PERSON_LEFT_HAND -> Pose.FIRST_LEFT;
            default -> Pose.THIRD_LEFT;
        };
    }

    /** {@code shouldRenderGroup}. */
    private static boolean shows(Key key, String group) {
        return switch (group) {
            case "flash" -> key.flash();
            case "shock" -> key.shock();
            default -> true;
        };
    }

    @Override
    public void submit(@Nullable Key key, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (key == null) return;
        pose.pushPose();
        if (key.pose() != Pose.NONE) {
            // no NeoForge a pose da mão vem antes do meio bloco que a 26.4 já pôs no fim da pose do modelo
            pose.translate(0.5F, 0.5F, 0.5F);
            switch (key.pose()) {
                case GUI -> pose.rotate(new Quaternionf().rotationXYZ(0.0F, 0.0F, -7.8401203F * (float) (Math.PI / 180.0)));
                case FIRST_RIGHT -> {
                    pose.rotate(new Quaternionf().rotateXYZ(-0.15F, 0.0F, 0.0F));
                    pose.translate(-0.25F, 0.5F, -0.4375F);
                }
                case THIRD_RIGHT -> {
                    pose.rotate(new Quaternionf().rotateXYZ(0.52359F, 0.0F, 0.0F));
                    pose.rotate(new Quaternionf().rotateXYZ(0.0F, 0.78539F, 0.0F));
                    pose.translate(0.40625F, -0.125F, -0.125F);
                }
                case FIRST_LEFT -> {
                    pose.rotate(new Quaternionf().rotateXYZ(0.15F, 0.0F, 0.0F));
                    pose.translate(-0.25F, 0.375F, 0.4375F);
                }
                case THIRD_LEFT -> {
                    pose.rotate(new Quaternionf().rotateX(-0.52359F).rotateY(-0.78539F));
                    pose.translate(-0.1875F, 0.3125F, 0.4375F);
                }
                default -> {}
            }
            pose.translate(-0.5F, -0.5F, -0.5F);
        }
        for (Map.Entry<String, ObjMesh> entry : groups().entrySet()) {
            if (!shows(key, entry.getKey())) continue;
            ObjMesh mesh = entry.getValue();
            collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        }
        pose.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(-0.29F, -0.82F, -0.5F));
        output.accept(new Vector3f(0.52F, 0.69F, 0.5F));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Key> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<Key> bake(BakingContext context) {
            return new ShieldRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Key>> type() {
            return CODEC;
        }
    }

    /** O modelo do item: sabe em que mão está e quem o segura, para a pose de aparar. */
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
            return (state, stack, resolver, display, level, itemOwner, seed) -> {
                ShieldRenderer.context = display;
                ShieldRenderer.owner = itemOwner;
                try {
                    inner.update(state, stack, resolver, display, level, itemOwner, seed);
                } finally {
                    ShieldRenderer.context = null;
                    ShieldRenderer.owner = null;
                }
            };
        }

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
