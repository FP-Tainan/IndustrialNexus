package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.wire.WireHazards;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O gancho do IE ({@code ServerWorldMixin}): bloco posto num caminho de fio pode cortar o fio. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void industrialnexus$wiresInTheWay(BlockPos pos, BlockState oldState, BlockState newState, int flags, CallbackInfo ci) {
        WireHazards.blockUpdated((ServerLevel) (Object) this, pos, newState, flags);
    }
}
