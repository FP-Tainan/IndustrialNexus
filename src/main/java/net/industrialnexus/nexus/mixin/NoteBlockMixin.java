package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.block.ResonanzNote;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O gancho do IE ({@code onNoteBlockPlay}): o bloco musical em cima da engenharia ressonante toca o som dela, e o
 * evento do bloco não segue para os jogadores.
 */
@Mixin(NoteBlock.class)
public abstract class NoteBlockMixin {
    @Inject(method = "triggerEvent", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$resonanz(BlockState state, Level level, BlockPos pos, int b0, int b1, CallbackInfoReturnable<Boolean> info) {
        if (level instanceof ServerLevel server && ResonanzNote.replaces(server, pos, state)) {
            ResonanzNote.play(server, pos, state);
            info.setReturnValue(false);
        }
    }
}
