package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code EntityTeleportEvent.ChorusFruit} no IE ({@code SpawnInterdictionHandler.onChorusTeleport}): se o destino sorteado da
 * fruta do coro fica do outro lado de concreto com chumbo, a fruta não teleporta mais (o evento cancelado encerra as
 * tentativas, não sorteia outro destino).
 */
@Mixin(TeleportRandomlyConsumeEffect.class)
public abstract class TeleportRandomlyConsumeEffectMixin {
    @Inject(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;randomTeleport(DDDZLnet/minecraft/tags/TagKey;)Z"), cancellable = true)
    private void industrialnexus$leaded(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) LivingEntity entity,
            @Local(ordinal = 0) double x, @Local(ordinal = 1) double y, @Local(ordinal = 2) double z) {
        if (SpawnInterdiction.leadedBetween(entity, new Vec3(x, y, z))) cir.setReturnValue(false);
    }
}
