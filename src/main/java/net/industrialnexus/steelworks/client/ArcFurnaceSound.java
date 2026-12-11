package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity;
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
 * Zumbido do forno a arco trabalhando ({@code MultiblockSound} do IE): um som em laço por forno, a 0,375, que só começa
 * com o jogador a até 16 blocos e para quando o forno para ou o jogador sai. Sai do alto da cuba, entre os eletrodos.
 */
public final class ArcFurnaceSound extends AbstractTickableSoundInstance {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("arc_furnace"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, ArcFurnaceSound> PLAYING = new HashMap<>();
    private final ArcFurnaceBlockEntity furnace;

    private ArcFurnaceSound(ArcFurnaceBlockEntity furnace) {
        super(SOUND, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.furnace = furnace;
        Vec3 center = furnace.soundPosition();
        this.x = center.x;
        this.y = center.y;
        this.z = center.z;
        this.volume = 0.375F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
    }

    static void install() {
        ArcFurnaceBlockEntity.clientSound = ArcFurnaceSound::update;
        ArcFurnaceBlockEntity.sparks = ArcSparkParticle::spawn;
    }

    private static void update(ArcFurnaceBlockEntity furnace) {
        if (!furnace.working()) return;
        BlockPos pos = furnace.getBlockPos();
        ArcFurnaceSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped()) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > RADIUS_SQ) return;
        ArcFurnaceSound sound = new ArcFurnaceSound(furnace);
        PLAYING.put(pos.immutable(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.furnace.isRemoved() || !this.furnace.working()) {
            stop();
            PLAYING.remove(this.furnace.getBlockPos(), this);
        }
    }
}
