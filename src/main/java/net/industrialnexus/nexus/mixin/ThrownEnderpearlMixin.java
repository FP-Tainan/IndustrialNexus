package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@code EntityTeleportEvent.EnderPearl} no IE ({@code SpawnInterdictionHandler.onEnderpearlTeleport}): a pérola que cai do
 * outro lado de concreto com chumbo, visto dos olhos de quem a jogou, não leva ninguém; some sem endermite e sem dano,
 * como o evento cancelado. Responder "não aceita mensagens" é o mesmo caminho do vanilla para o jogador que saiu.
 */
@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlMixin {
    @WrapOperation(method = "onHit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;isAcceptingMessages()Z"))
    private boolean industrialnexus$leaded(ServerGamePacketListenerImpl connection, Operation<Boolean> original) {
        if (!original.call(connection)) return false;
        ServerPlayer player = connection.player;
        ThrownEnderpearl pearl = (ThrownEnderpearl) (Object) this;
        return !SpawnInterdiction.leadedBetween(player, pearl.position());
    }
}
