package net.industrialnexus.steelworks.logic;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * As torres de rádio de uma dimensão ({@code WirelessRedstoneHandler} do IE): cada uma se anota pelo ponto de onde
 * transmite. Duas se ouvem quando estão na mesma frequência, ligadas, e cada uma está dentro do alcance da outra (contado
 * em chunks: distância² / 256 menor que o alcance²). O que se ouve é o maior sinal de cada cor entre as que se ouvem.
 */
public final class RadioNetwork {
    /** {@code IWirelessRedstoneComponent}. */
    public interface Station {
        boolean isActive();

        /** O alcance em chunks, ao quadrado. */
        int chunkRangeSq();

        int frequency();

        byte[] broadcastSignal();

        /** Outra torre que se ouve com esta mudou o que manda. */
        void notifyOfUpdate();
    }

    private static final Map<ServerLevel, RadioNetwork> LEVELS = new WeakHashMap<>();

    private final ServerLevel level;
    private final Map<BlockPos, Station> stations = new HashMap<>();

    private RadioNetwork(ServerLevel level) {
        this.level = level;
    }

    public static RadioNetwork get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, RadioNetwork::new);
    }

    public void register(BlockPos pos, Station station) {
        this.stations.put(pos.immutable(), station);
    }

    /** No IE a torre nunca saía da lista; aqui sai quando é desmontada ou o chunk descarrega. */
    public void unregister(BlockPos pos, Station station) {
        this.stations.remove(pos, station);
    }

    public boolean isRegistered(BlockPos pos, Station station) {
        return this.stations.get(pos) == station;
    }

    private boolean hears(BlockPos from, Station station, BlockPos targetPos, Station target) {
        if (target.frequency() != station.frequency() || !target.isActive() || from.equals(targetPos)) return false;
        double chunkDist = from.distSqr(targetPos) / 256.0;
        return chunkDist < target.chunkRangeSq() && chunkDist < station.chunkRangeSq();
    }

    /** {@code fetchSignals}: o maior de cada cor entre as torres que esta ouve (só as de chunk carregado). */
    public byte[] fetchSignals(BlockPos from, Station station) {
        byte[] out = new byte[16];
        this.stations.forEach((pos, target) -> {
            if (!this.level.isLoaded(pos) || !hears(from, station, pos, target)) return;
            byte[] signal = target.broadcastSignal();
            for (int i = 0; i < out.length && i < signal.length; i++) out[i] = (byte) Math.max(out[i], signal[i]);
        });
        return out;
    }

    /** {@code notifyComponents}: avisa as torres que esta alcança que o sinal dela mudou. */
    public void notifyStations(BlockPos from, Station station) {
        List<Station> heard = this.stations.entrySet().stream()
                .filter(entry -> this.level.isLoaded(entry.getKey()) && hears(from, station, entry.getKey(), entry.getValue()))
                .map(Map.Entry::getValue).toList();
        heard.forEach(Station::notifyOfUpdate);
    }

    /** {@code getRelativeComponentsInRange}: onde estão as torres que esta ouve, a partir do centro do ponto dela. */
    public List<Vec3> relativeStationsInRange(BlockPos from, Station station) {
        Vec3 center = Vec3.atCenterOf(from);
        return this.stations.entrySet().stream()
                .filter(entry -> hears(from, station, entry.getKey(), entry.getValue()))
                .map(entry -> Vec3.atCenterOf(entry.getKey()).subtract(center))
                .toList();
    }
}
