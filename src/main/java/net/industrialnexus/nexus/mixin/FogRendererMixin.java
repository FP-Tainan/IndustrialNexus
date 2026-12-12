package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.effect.SWEffects;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O clarão do escudo de placas ({@code onFogUpdate} e {@code onFogColourUpdate} do IE): ofuscado, a vista fica branca e
 * curta, e volta a abrir no último segundo do efeito.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void industrialnexus$flashed(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker, float darkenWorldAmount,
            ClientLevel level, boolean shouldCreateBossFog, CallbackInfoReturnable<FogData> info) {
        if (!(camera.entity() instanceof LivingEntity living)) return;
        MobEffectInstance effect = living.getEffect(SWEffects.flashed());
        if (effect == null) return;
        FogData fog = info.getReturnValue();
        int timeLeft = effect.getDuration();
        float saturation = Math.max(0.25F, 1.0F - (float) timeLeft / (float) (80 + 40 * effect.getAmplifier()));
        float end = -2.5F + 15.0F * saturation;
        if (timeLeft < 20) {
            // o {@code getFarPlaneDistance} da 1.21.1: a distância de visão, nunca menos de 32 blocos
            float farPlane = Math.max(renderDistanceInChunks * 16.0F, 32.0F);
            end += farPlane / 4.0F * (1.0F - (float) timeLeft / 20.0F);
        }
        fog.environmentalStart = 0.25F * end;
        fog.environmentalEnd = end;
        fog.skyEnd = end;
        fog.cloudEnd = end;
        fog.color.set(1.0F, 1.0F, 1.0F, fog.color.w());
    }
}
