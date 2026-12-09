package net.industrialnexus.machines.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.conveyor.ConveyorBlockEntity;
import net.industrialnexus.machines.conveyor.ConveyorUpgrade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Mostra o que está instalado e correndo na esteira: os upgrades do centro deitados no meio da faixa, os de lado em pé
 * na borda, e o fluido do tanque como uma lâmina fina em cima da esteira.
 */
public class ConveyorRenderer implements BlockEntityRenderer<ConveyorBlockEntity, ConveyorRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final List<ItemStackRenderState> items = new ArrayList<>();
        final List<Direction> sides = new ArrayList<>();
        FluidVariant fluid = FluidVariant.blank();
        float fluidLevel;
    }

    private final ItemModelResolver itemModels;

    public ConveyorRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ConveyorBlockEntity conveyor, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(conveyor, state, crumbling);
        state.items.clear();
        state.sides.clear();
        int seed = (int) conveyor.getBlockPos().asLong();
        for (ConveyorUpgrade upgrade : conveyor.upgrades()) {
            ItemStackRenderState item = new ItemStackRenderState();
            this.itemModels.updateForTopItem(item, new ItemStack(upgrade.type().item()), ItemDisplayContext.FIXED, conveyor.getLevel(), null, seed++);
            state.items.add(item);
            state.sides.add(upgrade.side());
        }
        state.fluid = conveyor.tank().variant;
        state.fluidLevel = (float) conveyor.tank().amount / ConveyorBlockEntity.TANK_CAPACITY;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.fluid.isBlank() && state.fluidLevel > 0.01F) fluid(state, pose, collector);
        for (int i = 0; i < state.items.size(); i++) {
            ItemStackRenderState item = state.items.get(i);
            if (item.isEmpty()) continue;
            Direction side = state.sides.get(i);
            pose.pushPose();
            if (side == Direction.DOWN) {
                pose.translate(0.5F, 0.08F, 0.5F);
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                pose.scale(0.5F, 0.5F, 0.5F);
            } else {
                pose.translate(0.5F + side.getStepX() * 0.42F, 0.22F, 0.5F + side.getStepZ() * 0.42F);
                pose.mulPose(Axis.YP.rotationDegrees(-side.toYRot()));
                pose.scale(0.4F, 0.4F, 0.4F);
            }
            item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    /** Lâmina de fluido em cima da faixa, entre os trilhos. */
    private static void fluid(State state, PoseStack pose, SubmitNodeCollector collector) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(state.fluid.getFluid().defaultFluidState()).stillMaterial().sprite();
        int color = 0xFF000000 | FluidVariantRendering.getColor(state.fluid);
        float height = 0.0645F + 0.03F * Math.min(1.0F, state.fluidLevel);
        int light = state.lightCoords;
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) -> {
            float u0 = sprite.getU0();
            float u1 = sprite.getU1();
            float v0 = sprite.getV0();
            float v1 = sprite.getV1();
            vertex(matrix, consumer, color, light, 0.0625F, height, 0.0625F, u0, v0);
            vertex(matrix, consumer, color, light, 0.0625F, height, 0.9375F, u0, v1);
            vertex(matrix, consumer, color, light, 0.9375F, height, 0.9375F, u1, v1);
            vertex(matrix, consumer, color, light, 0.9375F, height, 0.0625F, u1, v0);
        });
    }

    private static void vertex(PoseStack.Pose matrix, VertexConsumer consumer, int color, int light, float x, float y, float z, float u, float v) {
        consumer.addVertex(matrix, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(matrix, 0.0F, 1.0F, 0.0F);
    }
}
