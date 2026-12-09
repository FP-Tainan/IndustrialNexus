package net.industrialnexus.machines.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.industrialnexus.machines.machine.storage.BlackHoleLabelBlock;
import net.industrialnexus.machines.machine.storage.BlackHoleLabelBlockEntity;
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

import java.util.Locale;

/** Desenha na etiqueta o item guardado e quanto tem, do jeito escolhido (pilhas ou abreviado). */
public class BlackHoleLabelRenderer implements BlockEntityRenderer<BlackHoleLabelBlockEntity, BlackHoleLabelRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Direction facing = Direction.NORTH;
        Component text = Component.empty();
        boolean visible;
    }

    private final ItemModelResolver itemModels;

    public BlackHoleLabelRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlackHoleLabelBlockEntity label, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(label, state, crumbling);
        ItemStack display = label.displayItem();
        state.visible = !display.isEmpty();
        if (!state.visible) return;
        state.facing = label.getBlockState().getValue(BlackHoleLabelBlock.FACING);
        this.itemModels.updateForTopItem(state.item, display, ItemDisplayContext.FIXED, label.getLevel(), null,
                (int) label.getBlockPos().asLong());
        state.text = Component.literal(BlackHoleLabelBlockEntity.format(label.amount(), label.format(), label.fluid()));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.visible) return;
        Direction front = state.facing.getOpposite();
        pose.pushPose();
        // a placa fica na face oposta à que ela olha; o item deita nela
        pose.translate(0.5 + front.getStepX() * 0.44, 0.55, 0.5 + front.getStepZ() * 0.44);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-front.toYRot()));
        pose.scale(0.5F, 0.5F, 0.5F);
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        collector.submitNameTag(pose, Vec3.ZERO, -14, state.text, false, IMBeam.FULL_BRIGHT, camera);
        pose.popPose();
    }
}
