package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.effect.SWEffects;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O gancho do IE ({@code ClientEventHandler.onFOVUpdate}): com os pés no concreto a velocidade cai a zero, e o campo
 * de visão, que acompanha a velocidade, fecharia como numa lentidão forte; o IE o deixa como está.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$concreteFeet(boolean firstPerson, float fovEffectScale, CallbackInfoReturnable<Float> info) {
        if (SWEffects.concreteFeet() != null && ((AbstractClientPlayer) (Object) this).hasEffect(SWEffects.concreteFeet())) {
            info.setReturnValue(1.0F);
        }
    }
}
