package net.industrialnexus.storage.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.industrialnexus.storage.block.StorageMonitorBlock;
import net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Desenha na frente do Monitor de Armazenamento o item de amostra e, embaixo dele, quanto a rede tem. */
public class StorageMonitorRenderer implements BlockEntityRenderer<StorageMonitorBlockEntity, StorageMonitorRenderer.State> {
    private static final int FULL_BRIGHT = 0xF000F0;

    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Direction facing = Direction.NORTH;
        Component text = Component.empty();
        boolean visible;
    }

    private final ItemModelResolver itemModels;

    public StorageMonitorRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StorageMonitorBlockEntity monitor, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(monitor, state, crumbling);
        ItemStack sample = monitor.sample();
        state.visible = !sample.isEmpty();
        if (!state.visible) return;
        state.facing = monitor.getBlockState().getValue(StorageMonitorBlock.FACING);
        this.itemModels.updateForTopItem(state.item, sample, ItemDisplayContext.FIXED, monitor.getLevel(), null, (int) monitor.getBlockPos().asLong());
        state.text = Component.literal(StorageMonitorBlockEntity.format(monitor.amount()));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.visible) return;
        Direction front = state.facing;
        pose.pushPose();
        // o item deita na frente do bloco, um fio para fora da face
        pose.translate(0.5 + front.getStepX() * 0.51, 0.58, 0.5 + front.getStepZ() * 0.51);
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, -front.toYRot());
        pose.scale(0.45F, 0.45F, 0.02F);
        state.item.submit(pose, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        // a etiqueta sobe meio bloco e cresce para baixo: 30 pontos a deixam na parte de baixo da frente
        collector.submitNameTag(pose, Vec3.ZERO, 30, state.text, false, FULL_BRIGHT, camera);
        pose.popPose();
    }
}
