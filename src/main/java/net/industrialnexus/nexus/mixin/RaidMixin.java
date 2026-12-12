package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.industrialnexus.steelworks.entity.illager.RaidUpgrades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Os ataques dos engenheiros ({@code EntityJoinLevelEvent} cancelado no IE): o invasor recém-sorteado passa por
 * {@link RaidUpgrades} antes de entrar no mundo, e pode dar lugar a um illager do IE. O cavaleiro do devastador trocado
 * fica a pé (no IE ele montaria um devastador que nunca entrou no mundo, e ficaria parado).
 */
@Mixin(Raid.class)
public abstract class RaidMixin {
    @WrapOperation(method = "joinRaid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void industrialnexus$engineerRaid(ServerLevel level, Entity entity, Operation<Void> original) {
        if (!(entity instanceof Raider raider) || !RaidUpgrades.upgrade((Raid) (Object) this, level, raider)) original.call(level, entity);
    }

    @WrapOperation(method = "spawnGroup", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/raid/Raider;startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z"))
    private boolean industrialnexus$noGhostRavager(Raider rider, Entity vehicle, boolean force, boolean sendEventAndTriggers, Operation<Boolean> original) {
        if (vehicle.isRemoved()) return false;
        return original.call(rider, vehicle, force, sendEventAndTriggers);
    }
}
