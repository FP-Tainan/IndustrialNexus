package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity;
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
 * Som da esteira de minério da escavadeira ({@code MultiblockSound} do IE com {@code oreConveyor}): um som em laço por
 * escavadeira, a 0,125, que só começa com o jogador a até 16 blocos e para quando ela para ou o jogador sai. Sai de
 * perto do eixo da roda.
 */
public final class ExcavatorSound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("ore_conveyor"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, ExcavatorSound> PLAYING = new HashMap<>();
    private final ExcavatorBlockEntity excavator;

    private ExcavatorSound(ExcavatorBlockEntity excavator) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.excavator = excavator;
        Vec3 center = excavator.soundPosition();
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.125F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        ExcavatorBlockEntity.clientSound = ExcavatorSound::update;
    }

    private static void update(ExcavatorBlockEntity excavator) {
        if (!excavator.working()) return;
        BlockPos pos = excavator.getBlockPos();
        ExcavatorSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        ExcavatorSound sound = new ExcavatorSound(excavator);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.excavator.isRemoved() || !this.excavator.working()) {
            stop();
            PLAYING.remove(this.excavator.getBlockPos(), this);
        }
    }
}
