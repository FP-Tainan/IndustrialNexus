package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code Enderman.teleport} ({@code EntityTeleportEvent.EnderEntity} no IE): atordoado pela bobina de Tesla, ou perto de uma luz que barra
 * monstros, não se teleporta ({@code SpawnInterdictionHandler.onEnderTeleport}); nem para o outro lado de concreto com chumbo.
 */
@Mixin(Enderman.class)
public abstract class EndermanMixin {
    @Inject(method = "teleport(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$interdiction(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (SpawnInterdiction.teleportBlocked((LivingEntity) (Object) this, new Vec3(x, y, z))) cir.setReturnValue(false);
    }
}
