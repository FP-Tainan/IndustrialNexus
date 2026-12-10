package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.SawmillBlockEntity;
import net.industrialnexus.steelworks.block.entity.SawmillBlockEntity.Activity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Sons da serraria ({@code SawmillLogic.tickClient} com {@code MultiblockSound}): serrando, o guincho em laço; sem
 * madeira depois de serrar, o zunido em laço; ao desligar, a lâmina desacelerando uma vez. Cada som dura enquanto a
 * serraria fica no estado que o começou; parada com lâmina e sem ter serrado, fica calada.
 */
public final class SawmillSound extends AbstractTickableSoundInstance {
    private static final SoundEvent FULL = SoundEvent.createVariableRangeEvent(Steelworks.id("saw_full"));
    private static final SoundEvent EMPTY = SoundEvent.createVariableRangeEvent(Steelworks.id("saw_empty"));
    private static final SoundEvent SHUTDOWN = SoundEvent.createVariableRangeEvent(Steelworks.id("saw_shutdown"));
    private static final double RADIUS_SQ = 256.0;
    private static final Map<BlockPos, Map<Activity, SawmillSound>> PLAYING = new HashMap<>();
    private final SawmillBlockEntity saw;
    private final Activity state;

    private SawmillSound(SawmillBlockEntity saw, Activity state, SoundEvent sound, Vec3 at) {
        super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.saw = saw;
        this.state = state;
        this.x = at.x;
        this.y = at.y;
        this.z = at.z;
        this.volume = 0.4F;
        this.pitch = 1.0F;
        this.looping = state != Activity.NOT_RUNNING;
        this.delay = 0;
    }

    static void install() {
        SawmillBlockEntity.clientSound = SawmillSound::update;
    }

    private static void update(SawmillBlockEntity saw) {
        Activity active = saw.activity();
        if (!active.hasSound() && !saw.lastSound.hasSound()) return;
        BlockPos pos = saw.getBlockPos();
        Map<Activity, SawmillSound> sounds = PLAYING.computeIfAbsent(pos.immutable(), p -> new HashMap<>());
        // os de passagem (desligar, zunir depois de serrar) só chegam aqui no tick da troca: começam sempre de novo
        SawmillSound playing = sounds.get(active);
        if (playing != null && !playing.isStopped()) {
            if (active.hasSound()) return;
            playing.stop();
        }
        SoundEvent event = switch (active) {
            case NOT_RUNNING -> SHUTDOWN;
            case RUNNING_NO_BLADE -> null;
            case IDLE_WITH_BLADE -> EMPTY;
            case SAWING -> FULL;
        };
        if (event == null) return;
        Vec3 at = saw.worldBox(new AABB(2.5, 1.0, 1.5, 2.5, 1.0, 1.5)).getCenter();
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(at) > RADIUS_SQ) return;
        SawmillSound sound = new SawmillSound(saw, active, event, at);
        sounds.put(active, sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @Override
    public void tick() {
        if (this.saw.isRemoved() || this.saw.activity() != this.state) {
            stop();
            Map<Activity, SawmillSound> sounds = PLAYING.get(this.saw.getBlockPos());
            if (sounds != null) sounds.remove(this.state, this);
        }
    }
}
