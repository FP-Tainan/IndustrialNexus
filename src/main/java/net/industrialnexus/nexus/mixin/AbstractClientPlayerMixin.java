package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.client.ZoomClient;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O gancho do IE ({@code ClientEventHandler.onFOVUpdate}): com os pés no concreto a velocidade cai a zero, e o campo
 * de visão, que acompanha a velocidade, fecharia como numa lentidão forte; o IE o deixa como está. E a luneta: com o
 * zoom ligado, o campo de visão é o degrau escolhido.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$concreteFeet(boolean firstPerson, float fovEffectScale, CallbackInfoReturnable<Float> info) {
        if (SWEffects.concreteFeet() != null && ((AbstractClientPlayer) (Object) this).hasEffect(SWEffects.concreteFeet())) {
            info.setReturnValue(1.0F);
        }
    }

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void industrialnexus$zoom(boolean firstPerson, float fovEffectScale, CallbackInfoReturnable<Float> info) {
        if (ZoomClient.zooming()) info.setReturnValue(ZoomClient.fovModifier((AbstractClientPlayer) (Object) this, info.getReturnValue()));
    }
}
