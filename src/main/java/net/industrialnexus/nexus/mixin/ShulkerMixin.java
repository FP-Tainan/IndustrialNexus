package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code Shulker.teleportSomewhere} ({@code EntityTeleportEvent.EnderEntity} no IE): atordoado pela bobina de Tesla, ou perto de uma luz que barra
 * monstros, não se teleporta ({@code SpawnInterdictionHandler.onEnderTeleport}). O destino do outro lado de concreto com chumbo
 * é recusado e ele tenta o próximo, como o evento cancelado no meio do laço.
 */
@Mixin(Shulker.class)
public abstract class ShulkerMixin {
    @Inject(method = "teleportSomewhere", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$interdiction(CallbackInfoReturnable<Boolean> cir) {
        if (SpawnInterdiction.teleportBlocked((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }

    @WrapOperation(method = "teleportSomewhere", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/Shulker;findAttachableSurface(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Direction;"))
    private Direction industrialnexus$leaded(Shulker shulker, BlockPos target, Operation<Direction> original) {
        Direction surface = original.call(shulker, target);
        if (surface != null && SpawnInterdiction.leadedBetween(shulker, new Vec3(target.getX(), target.getY(), target.getZ()))) return null;
        return surface;
    }
}
