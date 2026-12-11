package net.industrialnexus.steelworks.wire;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A rede de redstone dos fios ({@code RedstoneNetworkHandler} do IE). Os pontos ligados por fio de redstone (e por
 * dentro dos blocos, como o disjuntor ligado) formam uma rede de 16 canais; cada canal vale o maior sinal que um
 * conector de entrada manda nele. A rede não guarda nada: cada vez que algo muda, ela é somada de novo e todos os
 * conectores dela são avisados ({@code updateValues}). Os pontos de chunks descarregados ficam de fora.
 */
public final class RedstoneWires {
    public static final int CHANNELS = 16;
    /** As casas cujas redes se refazem na próxima batida ({@code updateNextTick}), por mundo. */
    private static final Map<ServerLevel, Set<BlockPos>> PENDING = new WeakHashMap<>();

    private RedstoneWires() {
    }

    /** {@code IRedstoneConnector}: um bloco que manda sinais à rede e ouve o que ela soma. */
    public interface Connector {
        /** {@code updateInput}: escreve nos canais o que o ponto {@code point} manda à rede. */
        void updateInput(byte[] signals, ConnectionPoint point);

        /** {@code onChange}: a rede foi somada de novo. */
        void onChange(ConnectionPoint point, Values values);
    }

    /** Bloco configurado pela tela da chave de fenda ({@code receiveMessageFromClient}), uma chave por botão. */
    public interface Configurable {
        void configure(String key, int value);
    }

    /** O que a rede somou: o total de cada canal e o que cada ponto mandou ({@code emittedValues}). */
    public record Values(byte[] total, Map<ConnectionPoint, byte[]> emitted) {
        /** {@code getValue}. */
        public int get(int channel) {
            return this.total[channel];
        }

        /** {@code getValuesExcluding}: a soma sem o que {@code excluded} mandou. */
        public byte[] excluding(ConnectionPoint excluded) {
            byte[] out = new byte[CHANNELS];
            for (Map.Entry<ConnectionPoint, byte[]> entry : this.emitted.entrySet()) {
                if (!entry.getKey().equals(excluded)) fillWithMax(entry.getValue(), out, out);
            }
            return out;
        }
    }

    public static void init() {
        ServerTickEvents.END_LEVEL_TICK.register(RedstoneWires::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING.clear());
    }

    /** Os pontos ligados a {@code start} por fio de redstone ou por dentro dos blocos, ele incluso. */
    public static Set<ConnectionPoint> network(ServerLevel level, ConnectionPoint start) {
        WireNetwork wires = WireNetwork.get(level);
        Set<ConnectionPoint> seen = new LinkedHashSet<>();
        ArrayDeque<ConnectionPoint> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            ConnectionPoint point = queue.poll();
            for (Connection connection : wires.at(point)) {
                if (connection.type().category() != WireType.Category.REDSTONE) continue;
                ConnectionPoint other = connection.endA().equals(point) ? connection.endB() : connection.endA();
                if (seen.add(other)) queue.add(other);
            }
            if (level.isLoaded(point.pos())) {
                WireConnectable here = WireConnectable.find(level, point.pos());
                if (here != null) here.internalPoints(point, inner -> {
                    if (seen.add(inner)) queue.add(inner);
                });
            }
        }
        return seen;
    }

    /** {@code updateValues}: soma o que cada conector da rede de {@code start} manda e avisa todos eles. */
    public static void update(ServerLevel level, ConnectionPoint start) {
        update(level, network(level, start));
    }

    private static void update(ServerLevel level, Set<ConnectionPoint> points) {
        byte[] total = new byte[CHANNELS];
        Map<ConnectionPoint, byte[]> emitted = new LinkedHashMap<>();
        List<ConnectionPoint> order = new ArrayList<>();
        List<Connector> connectors = new ArrayList<>();
        for (ConnectionPoint point : points) {
            Connector connector = connector(level, point);
            if (connector == null) continue;
            byte[] signals = new byte[CHANNELS];
            connector.updateInput(signals, point);
            emitted.put(point, signals);
            fillWithMax(signals, total, total);
            order.add(point);
            connectors.add(connector);
        }
        Values values = new Values(total, emitted);
        for (int i = 0; i < order.size(); i++) connectors.get(i).onChange(order.get(i), values);
    }

    /**
     * Refaz na próxima batida as redes dos fios presos em {@code pos} ({@code onConnectorUnloaded} e
     * {@code onConnectorRemoved}). Serve também quando o bloco já não está lá: os fios continuam na rede de fios.
     */
    public static void updateLater(ServerLevel level, BlockPos pos) {
        PENDING.computeIfAbsent(level, key -> new LinkedHashSet<>()).add(pos.immutable());
    }

    private static void tick(ServerLevel level) {
        Set<BlockPos> pending = PENDING.remove(level);
        if (pending == null) return;
        WireNetwork wires = WireNetwork.get(level);
        Set<ConnectionPoint> done = new HashSet<>();
        for (BlockPos pos : pending) {
            Set<ConnectionPoint> starts = new LinkedHashSet<>();
            for (Connection connection : wires.at(pos)) {
                if (connection.type().category() != WireType.Category.REDSTONE) continue;
                if (connection.endA().pos().equals(pos)) starts.add(connection.endA());
                if (connection.endB().pos().equals(pos)) starts.add(connection.endB());
            }
            for (ConnectionPoint start : starts) {
                if (done.contains(start)) continue;
                Set<ConnectionPoint> points = network(level, start);
                done.addAll(points);
                update(level, points);
            }
        }
    }

    private static @Nullable Connector connector(ServerLevel level, ConnectionPoint point) {
        if (!level.isLoaded(point.pos())) return null;
        BlockEntity entity = level.getBlockEntity(point.pos());
        return entity instanceof Connector connector && !entity.isRemoved() ? connector : null;
    }

    /** {@code fillWithMax}. */
    public static void fillWithMax(byte[] a, byte[] b, byte[] out) {
        for (int i = 0; i < CHANNELS; i++) out[i] = (byte) Math.max(a[i], b[i]);
    }
}
