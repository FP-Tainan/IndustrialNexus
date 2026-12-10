package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.WatermillBlockEntity;
import net.industrialnexus.steelworks.block.entity.WindmillBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Rangido da roda d'água e do moinho ({@code handleTileSound} com {@code mill_creaking}): um som em laço por roda, a
 * meio volume, que começa com o jogador a até 16 blocos e para quando ela para ou ele sai.
 */
public final class MillSound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("mill_creaking"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, MillSound> PLAYING = new HashMap<>();
    private final BlockEntity mill;
    private final Predicate<BlockEntity> turning;

    private MillSound(BlockEntity mill, Predicate<BlockEntity> turning) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.mill = mill;
        this.turning = turning;
        Vec3 center = Vec3.atCenterOf(mill.getBlockPos());
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.5F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        Predicate<BlockEntity> water = be -> Math.abs(((WatermillBlockEntity) be).speed()) > 0.0;
        Predicate<BlockEntity> wind = be -> ((WindmillBlockEntity) be).turnSpeed() > 0.0F;
        WatermillBlockEntity.clientSound = wheel -> update(wheel, water);
        WindmillBlockEntity.clientSound = windmill -> update(windmill, wind);
    }

    private static void update(BlockEntity mill, Predicate<BlockEntity> turning) {
        BlockPos pos = mill.getBlockPos();
        MillSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        MillSound sound = new MillSound(mill, turning);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        Player player = Minecraft.getInstance().player;
        if (this.mill.isRemoved() || !this.turning.test(this.mill)
                || player == null || player.distanceToSqr(Vec3.atCenterOf(this.mill.getBlockPos())) > RADIUS_SQ) {
            stop();
            PLAYING.remove(this.mill.getBlockPos(), this);
        }
    }
}
