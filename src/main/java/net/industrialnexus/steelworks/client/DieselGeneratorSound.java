package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity;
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
 * Ronco do gerador a diesel trabalhando ({@code MultiblockSound} do IE): um som em laço por aparelho, a meio
 * volume, que só começa com o jogador a até 16 blocos e para quando ele para ou o jogador sai.
 */
public final class DieselGeneratorSound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("diesel_generator"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, DieselGeneratorSound> PLAYING = new HashMap<>();
    private final DieselGeneratorBlockEntity generator;

    private DieselGeneratorSound(DieselGeneratorBlockEntity generator) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.generator = generator;
        Vec3 center = Vec3.atCenterOf(generator.getBlockPos());
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.5F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        DieselGeneratorBlockEntity.clientSound = DieselGeneratorSound::update;
    }

    private static void update(DieselGeneratorBlockEntity generator) {
        if (!generator.working()) return;
        BlockPos pos = generator.getBlockPos();
        DieselGeneratorSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        DieselGeneratorSound sound = new DieselGeneratorSound(generator);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.generator.isRemoved() || !this.generator.working()) {
            stop();
            PLAYING.remove(this.generator.getBlockPos(), this);
        }
    }
}
