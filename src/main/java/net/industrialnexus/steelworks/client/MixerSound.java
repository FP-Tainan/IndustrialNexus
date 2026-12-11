package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.MixerBlockEntity;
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
 * Barulho do misturador trabalhando ({@code MultiblockSound} do IE): um som em laço por aparelho, baixinho (0,075),
 * que só começa com o jogador a até 16 blocos e para quando ele para ou o jogador sai. Sai do mestre, no meio da cuba.
 */
public final class MixerSound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("mixer"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, MixerSound> PLAYING = new HashMap<>();
    private final MixerBlockEntity mixer;

    private MixerSound(MixerBlockEntity mixer) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.mixer = mixer;
        Vec3 center = Vec3.atCenterOf(mixer.getBlockPos());
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.075F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        MixerBlockEntity.clientSound = MixerSound::update;
    }

    private static void update(MixerBlockEntity mixer) {
        if (!mixer.working()) return;
        BlockPos pos = mixer.getBlockPos();
        MixerSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        MixerSound sound = new MixerSound(mixer);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.mixer.isRemoved() || !this.mixer.working()) {
            stop();
            PLAYING.remove(this.mixer.getBlockPos(), this);
        }
    }
}
