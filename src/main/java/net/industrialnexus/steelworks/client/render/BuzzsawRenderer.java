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
import net.industrialnexus.steelworks.item.BuzzsawItem;
import net.industrialnexus.steelworks.item.SawbladeItem;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A serra circular na mão ({@code buzzsaw_diesel.obj} com {@code BuzzsawCallbacks} do IE). O corpo e o cabo vêm sempre;
 * a lâmina, com a textura dela, só com lâmina; o lubrificador com a melhoria; a aljava com as reservas que houver. Na
 * mão, com a serra em condições, a lâmina gira (uma volta a cada dez tiques).
 */
public final class BuzzsawRenderer implements SpecialModelRenderer<BuzzsawRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/buzzsaw.obj");
    private static final Identifier BODY = Steelworks.id("textures/item/steelworks/buzzsaw_diesel.png");
    /** {@code MAT_FIXED}: a lâmina vai para a ponta do braço da serra. */
    private static final float BLADE_OFFSET = 0.60945F;

    /** O giro calculado pelo modelo do item logo antes de ler a pilha; {@code NaN} quando não gira. */
    private static float spin = Float.NaN;

    private @Nullable Map<String, ObjMesh> groups;

    /** {@code BuzzsawCallbacks.Key}: a textura da lâmina e das duas reservas (ou nada), a aljava, a lubrificação e o giro. */
    public record Key(@Nullable Identifier blade, @Nullable Identifier spare1, @Nullable Identifier spare2, boolean quiver, boolean oiled,
                      float angle) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    private static @Nullable Identifier texture(ItemStack stack, int spare) {
        return BuzzsawItem.sawblade(stack, spare).getItem() instanceof SawbladeItem blade ? blade.texture() : null;
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        boolean quiver = upgrades.has(ToolUpgrades.SPAREBLADES);
        return new Key(texture(stack, 0), quiver ? texture(stack, 1) : null, quiver ? texture(stack, 2) : null, quiver,
                upgrades.has(ToolUpgrades.OILED), spin);
    }

    /** {@code shouldRenderGroup}: o lançador e o tanque de ar da malha não são usados. */
    private static boolean shows(Key key, String group) {
        return switch (group) {
            case "blade" -> key.blade() != null;
            case "upgrade_lube" -> key.oiled();
            case "upgrade_launcher", "upgrade_waterproof" -> false;
            case "upgrade_blades0" -> key.quiver();
            case "upgrade_blades1" -> key.quiver() && key.spare1() != null;
            case "upgrade_blades2" -> key.quiver() && key.spare2() != null;
            default -> true;
        };
    }

    /** {@code getTextureReplacement}: as peças de material {@code blade} levam a textura da lâmina delas. */
    private static @Nullable Identifier textureOf(Key key, String group) {
        return switch (group) {
            case "blade" -> key.blade();
            case "upgrade_blades1" -> key.spare1();
            case "upgrade_blades2" -> key.spare2();
            default -> BODY;
        };
    }

    @Override
    public void submit(@Nullable Key key, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (key == null) return;
        for (Map.Entry<String, ObjMesh> entry : groups().entrySet()) {
            String group = entry.getKey();
            if (!shows(key, group)) continue;
            Identifier texture = textureOf(key, group);
            if (texture == null) continue;
            ObjMesh mesh = entry.getValue();
            pose.pushPose();
            if (group.equals("blade")) {
                pose.translate(BLADE_OFFSET, 0.0F, 0.0F);
                if (!Float.isNaN(key.angle())) pose.rotate(new Quaternionf().rotateY(key.angle()));
            }
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            pose.popPose();
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(-1.02F, -0.31F, -0.67F));
        output.accept(new Vector3f(0.99F, 0.57F, 0.42F));
    }

    /** {@code shouldRotate}: na mão, em primeira ou terceira pessoa, com a serra em condições. */
    private static float angle(@Nullable LivingEntity entity, ItemStack stack, ItemDisplayContext context) {
        if (entity == null || !BuzzsawItem.canToolBeUsed(stack)) return Float.NaN;
        if (entity.getItemInHand(InteractionHand.MAIN_HAND) != stack && entity.getItemInHand(InteractionHand.OFF_HAND) != stack) return Float.NaN;
        if (context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            return Float.NaN;
        }
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return (entity.tickCount % 10 + partial) / 10.0F * (float) (Math.PI * 2);
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Key> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<Key> bake(BakingContext context) {
            return new BuzzsawRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Key>> type() {
            return CODEC;
        }
    }

    /** O modelo do item: como o da furadeira, sabe quem segura para girar a lâmina. */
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
                spin = angle(owner == null ? null : owner.asLivingEntity(), stack, display);
                try {
                    inner.update(state, stack, resolver, display, level, owner, seed);
                } finally {
                    spin = Float.NaN;
                }
            };
        }

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
