package net.industrialnexus.nexus.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.industrialnexus.steelworks.item.tool.NoisyToolNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;

/** Onde o NeoForge solta o {@code LeftClickBlock} do servidor: o barulho da furadeira de quem cava, para os outros. */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"))
    private void industrialnexus$noisyTool(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction direction, int maxBuildHeight,
                                           int sequence, CallbackInfo info) {
        NoisyToolNetwork.harvest(this.player, action, pos);
    }
}
