package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A nota do bloco ressonante ({@code onNoteBlockPlay} do IE): um bloco musical de instrumento comum (não o de cabeça)
 * em cima da engenharia ressonante toca, no lugar da nota, o som {@code note_block_resonanz} na altura dela, alto (3),
 * como disco, com a notinha da cor da nota.
 */
public final class ResonanzNote {
    public static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("note_block_resonanz"));

    private ResonanzNote() {
    }

    public static boolean replaces(Level level, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof NoteBlock && !state.getValue(NoteBlock.INSTRUMENT).worksAboveNoteBlock()
                && level.getBlockState(pos.below()).is(SWBlocks.RESONANZ_ENGINEERING.get());
    }

    public static void play(ServerLevel level, BlockPos pos, BlockState state) {
        int note = state.getValue(NoteBlock.NOTE);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 0, note / 24.0, 0.0, 0.0, 1.0);
        level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SOUND, SoundSource.RECORDS, 3.0F,
                NoteBlock.getPitchFromNote(note));
    }
}
