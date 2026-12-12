package net.industrialnexus.nexus.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.client.CrateDisguiseClient;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Com o disfarce completo, no lugar do jogador só o caixote, com o canto na casa do chão onde ele está e os pés no
 * chão ({@code onRenderLivingPre} do IE, que cancela o resto do desenho, nome incluído).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /** O protetor de ouvido e o planador entram no estado de desenho de qualquer bicho (fatia 8m). */
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void industrialnexus$wornGear(net.minecraft.world.entity.LivingEntity entity, LivingEntityRenderState state, float partialTicks,
            CallbackInfo info) {
        net.industrialnexus.steelworks.client.render.WornGearLayer.extract(entity, state);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void industrialnexus$incognito(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera,
            CallbackInfo info) {
        CrateDisguiseClient.Worn worn = CrateDisguiseClient.worn(state);
        if (worn == null || !worn.incognito) return;
        info.cancel();
        if (worn.block.isEmpty()) return;
        @SuppressWarnings("unchecked")
        Vec3 offset = ((LivingEntityRenderer<?, LivingEntityRenderState, ?>) (Object) this).getRenderOffset(state);
        pose.pushPose();
        pose.translate(Math.floor(state.x) - state.x, -offset.y, Math.floor(state.z) - state.z);
        worn.block.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
