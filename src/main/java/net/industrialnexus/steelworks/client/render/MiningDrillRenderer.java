package net.industrialnexus.steelworks.client.render;

import java.util.List;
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
import net.industrialnexus.steelworks.item.DrillheadItem;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A furadeira na mão ({@code drill_diesel.obj} com {@code DrillCallbacks} do IE). O corpo vem sempre; a ponta, com a
 * textura dela, só com ponta; as brocas extras uma a uma com as melhorias de dano; o tanque de ar, o lubrificador e o
 * tanque de ácido quando postos. Na mão, com a furadeira em condições, a ponta e as brocas giram.
 */
public final class MiningDrillRenderer implements SpecialModelRenderer<MiningDrillRenderer.Key> {
    private static final Identifier MESH = Steelworks.id("models/steelworks/mining_drill.obj");
    private static final Identifier BODY = Steelworks.id("textures/item/steelworks/drill_diesel.png");
    private static final List<String> HEAD_GROUPS = List.of("drill_head", "upgrade_damage0", "upgrade_damage1", "upgrade_damage2",
            "upgrade_damage3", "upgrade_damage4");
    /** {@code MAT_AUGERS}: as brocas paradas vão um pouco para a frente. */
    private static final float AUGERS_FIXED = 0.441F;
    private static final float AUGERS_SPINNING = 0.46875F;

    /** O giro calculado pelo modelo do item logo antes de ler a pilha; {@code NaN} quando não gira. */
    private static float spin = Float.NaN;

    private @Nullable Map<String, ObjMesh> groups;

    /** {@code DrillCallbacks.Key}, com o ângulo do giro (ou {@code NaN}). */
    public record Key(@Nullable Identifier headTexture, int damage, boolean waterproof, boolean oiled, boolean fortune, float angle) {}

    private Map<String, ObjMesh> groups() {
        if (this.groups == null) this.groups = ObjMesh.loadGroups(MESH);
        return this.groups;
    }

    @Override
    public Key extractArgument(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        ItemStack head = MiningDrillItem.head(stack);
        Identifier texture = head.getItem() instanceof DrillheadItem item ? item.perms().texture() : null;
        return new Key(texture, upgrades.getInt(ToolUpgrades.DAMAGE), upgrades.has(ToolUpgrades.WATERPROOF), upgrades.has(ToolUpgrades.OILED),
                upgrades.has(ToolUpgrades.FORTUNE), spin);
    }

    /** {@code shouldRenderGroup}. */
    private static boolean shows(Key key, String group) {
        return switch (group) {
            case "drill_frame", "drill_grip" -> true;
            case "upgrade_waterproof" -> key.waterproof();
            case "upgrade_speed" -> key.oiled();
            case "upgrade_fortune" -> key.fortune();
            default -> key.headTexture() != null && switch (group) {
                case "drill_head" -> true;
                case "upgrade_damage0" -> key.damage() > 0;
                case "upgrade_damage1", "upgrade_damage2" -> key.damage() > 1;
                case "upgrade_damage3", "upgrade_damage4" -> key.damage() > 2;
                default -> false;
            };
        };
    }

    @Override
    public void submit(@Nullable Key key, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (key == null) return;
        boolean spinning = !Float.isNaN(key.angle());
        for (Map.Entry<String, ObjMesh> entry : groups().entrySet()) {
            String group = entry.getKey();
            if (!shows(key, group)) continue;
            Identifier texture = HEAD_GROUPS.contains(group) ? key.headTexture() : BODY;
            if (texture == null) continue;
            ObjMesh mesh = entry.getValue();
            pose.pushPose();
            switch (group) {
                case "drill_head", "upgrade_damage0" -> {
                    if (spinning) pose.rotate(new Quaternionf().rotateX(key.angle()));
                }
                case "upgrade_damage1", "upgrade_damage2" -> {
                    pose.translate(spinning ? AUGERS_SPINNING : AUGERS_FIXED, 0.0F, 0.0F);
                    if (spinning) pose.rotate(new Quaternionf().rotateY(key.angle()));
                }
                case "upgrade_damage3", "upgrade_damage4" -> {
                    pose.translate(spinning ? AUGERS_SPINNING : AUGERS_FIXED, 0.0F, 0.0F);
                    if (spinning) pose.rotate(new Quaternionf().rotateZ(key.angle()));
                }
                default -> {}
            }
            // {@code applyTransformations}: sem as brocas extras a ponta fica mais para trás
            if (group.equals("drill_head") && key.damage() <= 0) pose.translate(-0.25F, 0.0F, 0.0F);
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            pose.popPose();
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(-0.75F, -0.32F, -0.5F));
        output.accept(new Vector3f(1.5F, 0.46F, 0.43F));
    }

    /** {@code shouldRotate}: na mão, em primeira ou terceira pessoa, com a furadeira em condições. */
    private static float angle(@Nullable LivingEntity entity, ItemStack stack, ItemDisplayContext context) {
        if (entity == null || !MiningDrillItem.canToolBeUsed(stack)) return Float.NaN;
        if (entity.getItemInHand(InteractionHand.MAIN_HAND) != stack && entity.getItemInHand(InteractionHand.OFF_HAND) != stack) return Float.NaN;
        if (context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            return Float.NaN;
        }
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return (entity.tickCount % 60 + partial) / 60.0F * (float) (Math.PI * 2);
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Key> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<Key> bake(BakingContext context) {
            return new MiningDrillRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Key>> type() {
            return CODEC;
        }
    }

    /**
     * O modelo do item: o desenho especial de sempre, mas sabendo quem segura e como (o desenho especial da 26.4 só vê
     * a pilha). O giro vai para o desenho logo antes de ele ler a pilha.
     */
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
