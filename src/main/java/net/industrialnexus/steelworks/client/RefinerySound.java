package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.RefineryBlockEntity;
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
 * Ronco da refinaria trabalhando ({@code MultiblockSound} do IE): um som em laço por aparelho, a um
 * quarto do volume, que só começa
 * com o jogador a até 16 blocos e para quando ele para ou o jogador sai.
 */
public final class RefinerySound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("refinery"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, RefinerySound> PLAYING = new HashMap<>();
    private final RefineryBlockEntity refinery;

    private RefinerySound(RefineryBlockEntity refinery) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.refinery = refinery;
        Vec3 center = Vec3.atCenterOf(refinery.getBlockPos());
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.25F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        RefineryBlockEntity.clientSound = RefinerySound::update;
    }

    private static void update(RefineryBlockEntity refinery) {
        if (!refinery.working()) return;
        BlockPos pos = refinery.getBlockPos();
        RefinerySound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        RefinerySound sound = new RefinerySound(refinery);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.refinery.isRemoved() || !this.refinery.working()) {
            stop();
            PLAYING.remove(this.refinery.getBlockPos(), this);
        }
    }
}
