package net.industrialnexus.steelworks.client.render;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.menu.RevolverMenu;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * O revólver ({@code revolver.obj.ie} com {@code RevolverCallbacks} do IE). Armação, tambor, cano e compensador sempre;
 * o carregador, a baioneta, os tubos elétricos e a mira com as melhorias. Na mão de um jogador, a armação abre durante a
 * recarga (e o tambor gira no fim dela) e fica aberta, inclinada para cima, enquanto a tela do tambor está aberta.
 */
public final class RevolverRenderer implements SpecialModelRenderer<RevolverRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/revolver.obj");
    private static final Identifier TEXTURE = Steelworks.id("textures/item/steelworks/revolvers/revolver.png");
    private static final float OPEN_ANGLE = 0.87266F;
    /** {@code MAT_CLOSE}, {@code MAT_OPEN} e {@code MAT_CYLINDER}. */
    private static final Matrix4fc MAT_CLOSE = new Matrix4f().translation(-0.625F, 0.25F, 0.0F);
    private static final Matrix4fc MAT_OPEN = new Matrix4f().translation(-0.625F, 0.25F, 0.0F).rotateZ(-OPEN_ANGLE);
    private static final Matrix4fc MAT_CYLINDER = new Matrix4f().translation(0.0F, 0.6875F, 0.0F);

    /** Quem segura e como, postos pelo modelo do item logo antes de ler a pilha. */
    private static @Nullable LivingEntity holder;
    private static @Nullable ItemDisplayContext context;

    private @Nullable Map<String, ObjMesh> groups;

    /**
     * {@code RevolverCallbacks.Key}, já com as contas feitas: as melhorias que aparecem, o giro de todo o revólver
     * ({@code handlePerspective}) e os da armação e do tambor ({@code getTransformForGroups}).
     */
    public record Key(boolean extraBullets, boolean melee, boolean electro, boolean scope, Matrix4fc whole, Matrix4fc frame, Matrix4fc cylinder) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        Matrix4f whole = new Matrix4f();
        Matrix4fc frame = MAT_CLOSE;
        Matrix4fc cylinder = MAT_CYLINDER;
        if (net.industrialnexus.steelworks.client.ZoomClient.zooming()
                && (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND)) {
            // pela luneta o revólver some da vista ({@code handlePerspective})
            whole.scale(0.0F);
        } else if (holder instanceof Player player && context != null && inHand(context)) {
            boolean left = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            int reload = RevolverItem.cooldowns(stack).reload();
            if (reload > 0) {
                float f = 3.0F - reload / 20.0F;
                reloadWhole(whole, f);
                if (f >= 0.35F && f <= 1.95F) {
                    if (f < 0.5F) frame = new Matrix4f().translation(-0.625F, 0.25F, 0.0F).rotateZ(-2.64F * (f - 0.35F));
                    else if (f < 1.8F) frame = MAT_OPEN;
                    else frame = new Matrix4f().translation(-0.625F, 0.25F, 0.0F).rotateZ(-2.64F * (1.95F - f));
                }
                if (f > 2.5F && f < 2.9F) {
                    float angle = (left ? -1 : 1) * -15.70795F * (f - 2.5F);
                    cylinder = new Matrix4f().translation(0.0F, 0.6875F, 0.0F).rotateX(angle);
                }
            } else if (player.containerMenu instanceof RevolverMenu) {
                whole.translate(left ? 0.4F : -0.4F, 0.4F, 0.0F).rotateZ(OPEN_ANGLE);
                frame = MAT_OPEN;
            }
        }
        return new Key(upgrades.getInt(ToolUpgrades.BULLETS) > 0, upgrades.getFloat(ToolUpgrades.MELEE) > 0.0F,
                upgrades.has(ToolUpgrades.ELECTRO), upgrades.has(ToolUpgrades.SCOPE), whole, frame, cylinder);
    }

    /** {@code handlePerspective} durante a recarga: o revólver desce, gira e volta. */
    private static void reloadWhole(Matrix4f whole, float f) {
        if (f <= 0.35F || f >= 1.95F) return;
        if (f < 0.5F) whole.translate((0.35F - f) * 2.0F, 0.0F, 0.0F).rotateZ(2.64F * (f - 0.35F));
        else if (f < 0.6F) whole.translate((f - 0.5F) * 6.0F, (0.5F - f), 0.0F).rotateZ(OPEN_ANGLE);
        else if (f < 1.7F) whole.translate(0.0F, -0.6F, 0.0F).rotateZ(OPEN_ANGLE);
        else if (f < 1.8F) whole.translate((1.8F - f) * 6.0F, (f - 1.8F), 0.0F).rotateZ(OPEN_ANGLE);
        else whole.translate((f - 1.95F) * 2.0F, 0.0F, 0.0F).rotateZ(2.64F * (1.95F - f));
    }

    private static boolean inHand(ItemDisplayContext context) {
        return context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
    }

    /** {@code shouldRenderGroup}: o que só os revólveres especiais do IE mostram ({@code dev_*}, cano curto) fica de fora. */
    private static boolean shows(Key key, String group) {
        return switch (group) {
            case "frame", "cylinder", "barrel", "cosmetic_compensator" -> true;
            case "player_mag" -> key.extraBullets();
            case "bayonet_attachment", "player_bayonet" -> key.melee();
            case "player_electro_0", "player_electro_1" -> key.electro();
            case "dev_scope" -> key.scope();
            default -> false;
        };
    }

    @Override
    public void submit(@Nullable Key key, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (key == null) return;
        pose.pushPose();
        pose.mulPose(key.whole());
        for (Map.Entry<String, ObjMesh> entry : groups().entrySet()) {
            String group = entry.getKey();
            if (!shows(key, group)) continue;
            ObjMesh mesh = entry.getValue();
            pose.pushPose();
            if (group.equals("frame")) pose.mulPose(key.frame());
            else if (group.equals("cylinder")) pose.mulPose(key.cylinder());
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(-5.1F, -1.1F, -1.5F));
        output.accept(new Vector3f(2.7F, 2.2F, 1.0F));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Key> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<Key> bake(BakingContext context) {
            return new RevolverRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Key>> type() {
            return CODEC;
        }
    }

    /** O modelo do item: como o da serra, sabe quem segura e em que mão. */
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
                holder = owner == null ? null : owner.asLivingEntity();
                RevolverRenderer.context = display;
                try {
                    inner.update(state, stack, resolver, display, level, owner, seed);
                } finally {
                    holder = null;
                    RevolverRenderer.context = null;
                }
            };
        }

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return MAP_CODEC;
        }
    }

}
