package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.industrialnexus.steelworks.client.EarmuffsClient;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * O protetor de ouvido abafa o som ao começar e quando o volume da categoria é refeito ({@code SoundEngineMixin} do IE).
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    @ModifyExpressionValue(method = "play", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float industrialnexus$earmuffsAtStart(float original, SoundInstance sound) {
        return original * EarmuffsClient.multiplier(sound);
    }

    @ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("TAIL"))
    private float industrialnexus$earmuffs(float original, SoundInstance sound) {
        return original * EarmuffsClient.multiplier(sound);
    }
}
