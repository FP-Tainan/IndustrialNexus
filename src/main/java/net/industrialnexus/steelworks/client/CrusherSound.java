package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.CrusherBlockEntity;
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
 * Ronco do britador trabalhando ({@code MultiblockSound} do IE): um som em laço por aparelho, a meio volume, que só começa
 * com o jogador a até 16 blocos e para quando ele para ou o jogador sai.
 */
public final class CrusherSound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("crusher"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, CrusherSound> PLAYING = new HashMap<>();
    private final CrusherBlockEntity crusher;

    private CrusherSound(CrusherBlockEntity crusher) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.crusher = crusher;
        Vec3 center = Vec3.atCenterOf(crusher.getBlockPos());
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.5F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        CrusherBlockEntity.clientSound = CrusherSound::update;
    }

    private static void update(CrusherBlockEntity crusher) {
        if (!crusher.working()) return;
        BlockPos pos = crusher.getBlockPos();
        CrusherSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        CrusherSound sound = new CrusherSound(crusher);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.crusher.isRemoved() || !this.crusher.working()) {
            stop();
            PLAYING.remove(this.crusher.getBlockPos(), this);
        }
    }
}
