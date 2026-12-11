package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Monstro não nasce perto da lanterna elétrica acesa ({@code SpawnInterdictionHandler.onEntitySpawnCheck} do IE). */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @Inject(method = "isValidPositionForMob", at = @At("HEAD"), cancellable = true)
    private static void industrialnexus$interdiction(ServerLevel level, Mob mob, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (SpawnInterdiction.blocked(level, mob)) cir.setReturnValue(false);
    }
}
