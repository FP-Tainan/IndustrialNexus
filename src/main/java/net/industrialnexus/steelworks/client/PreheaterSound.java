package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.PreheaterBlockEntity;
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
 * Zumbido do pré-aquecedor aceso ({@code handleTileSound}): um som em laço por aparelho, a meio volume, que só começa
 * com o jogador a até 16 blocos e para quando ele apaga ou sai.
 */
public final class PreheaterSound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("preheater"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, PreheaterSound> PLAYING = new HashMap<>();
    private final PreheaterBlockEntity heater;

    private PreheaterSound(PreheaterBlockEntity heater) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.heater = heater;
        Vec3 center = Vec3.atCenterOf(heater.getBlockPos());
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.5F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        PreheaterBlockEntity.clientSound = PreheaterSound::update;
    }

    private static void update(PreheaterBlockEntity heater) {
        if (!heater.isActive()) return;
        BlockPos pos = heater.getBlockPos();
        PreheaterSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        PreheaterSound sound = new PreheaterSound(heater);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.heater.isRemoved() || !this.heater.isActive()) {
            stop();
            PLAYING.remove(this.heater.getBlockPos(), this);
        }
    }
}
