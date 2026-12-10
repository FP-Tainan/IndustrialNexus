package net.industrialnexus.steelworks.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Por onde os fios passam ({@code WireCollisionData} do IE, lado do servidor): os pedaços de cada fio dentro de cada
 * casa, para o bloco posto no caminho cortar o fio, e o caminho de cada fio no mundo, para o choque.
 */
public final class WireCollisions {
    /** Um pedaço de fio dentro de uma casa, com as pontas relativas ao canto dela. */
    public record Segment(Connection connection, Vec3 from, Vec3 to) {}

    /** O fio no mundo: os pedaços com as pontas em coordenadas do mundo, as casas que ele cruza e a caixa que o contém. */
    public record Path(List<Vec3[]> segments, Set<BlockPos> blocks, AABB bounds) {
        /** A caixa toca o fio: contém uma ponta de pedaço ou é cortada por ele. */
        public boolean touches(AABB box) {
            if (!box.intersects(this.bounds)) return false;
            for (Vec3[] segment : this.segments) {
                if (box.contains(segment[0]) || box.contains(segment[1]) || box.clip(segment[0], segment[1]).isPresent()) return true;
            }
            return false;
        }
    }

    private final Map<BlockPos, List<Segment>> byBlock = new HashMap<>();
    private final Map<Connection, Path> paths = new HashMap<>();

    void add(Connection connection) {
        List<Vec3[]> segments = new ArrayList<>();
        Set<BlockPos> blocks = new LinkedHashSet<>();
        CatenaryTracer.segments(connection, 1.0E-5, (block, from, to) -> {
            this.byBlock.computeIfAbsent(block, key -> new ArrayList<>(2)).add(new Segment(connection, from, to));
            blocks.add(block);
            Vec3 corner = Vec3.atLowerCornerOf(block);
            segments.add(new Vec3[]{corner.add(from), corner.add(to)});
        });
        AABB bounds = null;
        for (Vec3[] segment : segments) {
            AABB box = new AABB(segment[0], segment[1]);
            bounds = bounds == null ? box : bounds.minmax(box);
        }
        if (bounds == null) bounds = new AABB(connection.worldStart(), connection.worldStart());
        this.paths.put(connection, new Path(segments, blocks, bounds));
    }

    void remove(Connection connection) {
        Path path = this.paths.remove(connection);
        if (path == null) return;
        for (BlockPos block : path.blocks()) {
            List<Segment> list = this.byBlock.get(block);
            if (list == null) continue;
            list.removeIf(segment -> segment.connection().equals(connection));
            if (list.isEmpty()) this.byBlock.remove(block);
        }
    }

    /** Os pedaços de fio dentro da casa {@code pos}. */
    public List<Segment> at(BlockPos pos) {
        List<Segment> found = this.byBlock.get(pos);
        return found == null ? List.of() : List.copyOf(found);
    }

    public @Nullable Path path(Connection connection) {
        return this.paths.get(connection);
    }
}
