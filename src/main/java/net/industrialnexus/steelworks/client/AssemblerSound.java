package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Som da montadora trabalhando ({@code MultiblockSound} do IE): um som em laço por montadora, a 0,625, que só começa com
 * o jogador a até 16 blocos e para quando ela para ou o jogador sai. Sai do meio da estrutura.
 */
public final class AssemblerSound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("assembler"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, AssemblerSound> PLAYING = new HashMap<>();
    private final AssemblerBlockEntity assembler;

    private AssemblerSound(AssemblerBlockEntity assembler) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.assembler = assembler;
        Vec3 center = assembler.soundPosition();
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.625F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        AssemblerBlockEntity.clientSound = AssemblerSound::update;
    }

    private static void update(AssemblerBlockEntity assembler) {
        if (!assembler.working()) return;
        BlockPos pos = assembler.getBlockPos();
        AssemblerSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        AssemblerSound sound = new AssemblerSound(assembler);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.assembler.isRemoved() || !this.assembler.working()) {
            stop();
            PLAYING.remove(this.assembler.getBlockPos(), this);
        }
    }
}
