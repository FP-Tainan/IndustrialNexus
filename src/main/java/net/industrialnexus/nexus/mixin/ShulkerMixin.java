package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code Shulker.teleportSomewhere} ({@code EntityTeleportEvent.EnderEntity} no IE): atordoado pela bobina de Tesla, ou perto de uma luz que barra
 * monstros, não se teleporta ({@code SpawnInterdictionHandler.onEnderTeleport}).
 */
@Mixin(Shulker.class)
public abstract class ShulkerMixin {
    @Inject(method = "teleportSomewhere", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$interdiction(CallbackInfoReturnable<Boolean> cir) {
        if (SpawnInterdiction.teleportBlocked((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }
}
