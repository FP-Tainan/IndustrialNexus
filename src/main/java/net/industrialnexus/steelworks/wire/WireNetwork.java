package net.industrialnexus.steelworks.wire;

import com.mojang.serialization.Codec;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Os fios de um mundo ({@code GlobalWireNetwork} do IE), salvos com ele. Cada mudança avisa o Craft Energy nas duas
 * pontas (a rede elétrica se refaz) e os jogadores do mundo (o desenho).
 */
public final class WireNetwork extends SavedData {
    public static final Codec<WireNetwork> CODEC = Connection.CODEC.listOf().fieldOf("connections").codec()
            .xmap(WireNetwork::new, network -> List.copyOf(network.connections));
    /** O tipo de correção não importa: os dados são do mesmo jogo; o 26.4 só não aceita nulo. */
    public static final SavedDataType<WireNetwork> TYPE = new SavedDataType<>(Steelworks.id("steelworks_wires"),
            WireNetwork::new, CODEC, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);

    private final Set<Connection> connections = new LinkedHashSet<>();
    private final Map<BlockPos, List<Connection>> byPos = new HashMap<>();
    private final Map<Connection, WireConductor> conductors = new HashMap<>();
    private final WireCollisions collisions = new WireCollisions();
    private @Nullable ServerLevel level;

    public WireNetwork() {
    }

    private WireNetwork(List<Connection> loaded) {
        loaded.forEach(this::index);
    }

    public static WireNetwork get(ServerLevel level) {
        WireNetwork network = level.getDataStorage().computeIfAbsent(TYPE);
        network.level = level;
        return network;
    }

    public Collection<Connection> all() {
        return Collections.unmodifiableSet(this.connections);
    }

    public List<Connection> at(BlockPos pos) {
        List<Connection> found = this.byPos.get(pos);
        return found == null ? List.of() : List.copyOf(found);
    }

    public List<Connection> at(ConnectionPoint point) {
        List<Connection> found = new ArrayList<>();
        for (Connection connection : at(point.pos())) if (connection.isEnd(point)) found.add(connection);
        return found;
    }

    public boolean contains(Connection connection) {
        return this.connections.contains(connection);
    }

    /** Por onde os fios passam: os pedaços em cada casa e o caminho de cada fio. */
    public WireCollisions collisions() {
        return this.collisions;
    }

    /** Se já há um fio, de qualquer tipo, entre os dois pontos. */
    public boolean connected(ConnectionPoint a, ConnectionPoint b) {
        for (Connection connection : at(a)) if (connection.other(a).equals(b)) return true;
        return false;
    }

    /** O condutor do Craft Energy deste fio (um por ligação, para a rede achar o mesmo vértice dos dois lados). */
    public WireConductor conductor(Connection connection) {
        return this.conductors.computeIfAbsent(connection, key -> new WireConductor(this, key));
    }

    public boolean add(Connection connection) {
        if (!index(connection)) return false;
        changed(connection, true);
        return true;
    }

    public boolean remove(Connection connection) {
        if (!this.connections.remove(connection)) return false;
        for (ConnectionPoint end : new ConnectionPoint[]{connection.endA(), connection.endB()}) {
            List<Connection> list = this.byPos.get(end.pos());
            if (list != null) {
                list.remove(connection);
                if (list.isEmpty()) this.byPos.remove(end.pos());
            }
        }
        this.conductors.remove(connection);
        this.collisions.remove(connection);
        changed(connection, false);
        return true;
    }

    /**
     * O bloco em {@code pos} mudou onde os fios prendem ({@code updateCatenaryData}, depois do martelo no disjuntor):
     * cada fio dele é trocado por um com os deslocamentos de agora nas duas pontas.
     */
    public void reattach(BlockPos pos) {
        if (this.level == null) return;
        for (Connection old : at(pos)) {
            WireConnectable a = WireConnectable.find(this.level, old.endA().pos());
            WireConnectable b = WireConnectable.find(this.level, old.endB().pos());
            if (a == null || b == null) continue;
            Connection fresh = new Connection(old.type(), old.endA(), old.endB(),
                    a.connectionOffset(old.endA(), old.endB(), old.type()), b.connectionOffset(old.endB(), old.endA(), old.type()));
            remove(old);
            add(fresh);
        }
    }

    /** Tira todos os fios que prendem em {@code pos} e os devolve. */
    public List<Connection> removeAll(BlockPos pos) {
        List<Connection> removed = at(pos);
        removed.forEach(this::remove);
        return removed;
    }

    /** O fio queimou por sobrecarga ({@code IEnergyWire.burn}): some sem devolver o rolo, com chamas ao longo dele. */
    void burn(Connection connection) {
        if (!remove(connection) || this.level == null) return;
        Vec3 start = Vec3.atLowerCornerOf(connection.endA().pos());
        for (int i = 1; i < 16; i++) {
            Vec3 point = start.add(connection.catenary().renderPoint(i));
            this.level.sendParticles(ParticleTypes.FLAME, point.x, point.y, point.z, 0, 0.0, 0.0, 0.0, 1.0);
        }
    }

    private boolean index(Connection connection) {
        if (!this.connections.add(connection)) return false;
        this.collisions.add(connection);
        this.byPos.computeIfAbsent(connection.endA().pos(), pos -> new ArrayList<>()).add(connection);
        if (!connection.endB().pos().equals(connection.endA().pos())) {
            this.byPos.computeIfAbsent(connection.endB().pos(), pos -> new ArrayList<>()).add(connection);
        }
        return true;
    }

    private void changed(Connection connection, boolean added) {
        setDirty();
        if (this.level == null) return;
        CraftEnergyApi.markChanged(this.level, connection.endA().pos());
        CraftEnergyApi.markChanged(this.level, connection.endB().pos());
        WireSync.changed(this.level, connection, added);
        for (ConnectionPoint end : new ConnectionPoint[]{connection.endA(), connection.endB()}) {
            if (this.level.isLoaded(end.pos()) && this.level.getBlockEntity(end.pos()) instanceof WireConnectable connectable) {
                connectable.wiresChanged();
            }
        }
    }
}
