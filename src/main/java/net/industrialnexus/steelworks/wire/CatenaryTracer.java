package net.industrialnexus.steelworks.wire;

import it.unimi.dsi.fastutil.doubles.DoubleAVLTreeSet;
import it.unimi.dsi.fastutil.doubles.DoubleIterator;
import it.unimi.dsi.fastutil.doubles.DoubleSortedSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Os blocos por onde a curva de um fio passa ({@code CatenaryTracer} e {@code WireUtils.findObstructingBlocks} do
 * IE): a curva é cortada onde cruza um inteiro em x, y ou z, e cada pedaço é testado contra a colisão dos blocos em
 * que está. Os que passam só perto (a menos de 0,3) não barram.
 */
public final class CatenaryTracer {
    private final Connection.CatenaryData catenary;
    private final BlockPos offset;
    private final DoubleSortedSet intersections = new DoubleAVLTreeSet();

    private CatenaryTracer(Connection.CatenaryData catenary, BlockPos offset) {
        this.catenary = catenary;
        this.offset = offset;
        calculateIntegerIntersections();
    }

    /** Os blocos que barram o fio, menos os de {@code ignore} (as pontas). */
    public static Set<BlockPos> obstructions(Level level, Connection connection, Set<BlockPos> ignore) {
        Set<BlockPos> found = new HashSet<>();
        new CatenaryTracer(connection.catenary(), connection.endA().pos()).forEachSegment(1.0E-5, (block, from, to) -> {
            if (ignore.contains(block)) return;
            if (prevents(level, block, level.getBlockState(block), from, to)) found.add(block);
        });
        return found;
    }

    /**
     * Cada pedaço da curva com a casa (do mundo) em que está e as pontas relativas ao canto dela ({@code
     * raytraceAlongCatenary}): {@code eps} 1e-5 dá os de dentro do bloco, 0,3 também os de perto.
     */
    public static void segments(Connection connection, double eps, SegmentConsumer out) {
        new CatenaryTracer(connection.catenary(), connection.endA().pos()).forEachSegment(eps, out);
    }

    /** {@code preventsConnection}: a colisão do bloco (cortada na casa) toca o pedaço do fio. */
    public static boolean prevents(Level level, BlockPos pos, BlockState state, Vec3 a, Vec3 b) {
        VoxelShape shape = Shapes.joinUnoptimized(state.getCollisionShape(level, pos), Shapes.block(), BooleanOp.AND);
        for (AABB box : shape.toAabbs()) {
            box = box.inflate(1.0E-5);
            if (box.contains(a) || box.contains(b) || box.clip(a, b).isPresent()) return true;
        }
        return false;
    }

    private static double dim(Vec3 vec, int dim) {
        return dim == 0 ? vec.x : dim == 1 ? vec.y : vec.z;
    }

    private static double acosh(double arg, boolean negative) {
        return Math.log(arg + (negative ? -1.0 : 1.0) * Math.sqrt(arg * arg - 1.0));
    }

    private boolean branchExists(boolean negative) {
        return negative ? this.catenary.offsetX() >= 0.0 : this.catenary.offsetX() <= this.catenary.horLength();
    }

    private void calculateIntegerIntersections() {
        Vec3 start = this.catenary.vecA();
        Vec3 end = start.add(this.catenary.delta());
        Vec3 across = new Vec3(this.catenary.delta().x, 0.0, this.catenary.delta().z);
        double lengthHor = across.length();
        this.intersections.add(0.0);
        this.intersections.add(1.0);
        for (int dim = 0; dim <= 2; dim += 2) {
            // fio parado nesse eixo não cruza inteiro nenhum nele (no IE a conta daria infinito)
            if (dim(across, dim) == 0.0) continue;
            int from = (int) Math.ceil(Math.min(dim(start, dim), dim(end, dim)));
            int to = (int) Math.floor(Math.max(dim(start, dim), dim(end, dim)));
            for (int i = from; i <= to; i++) this.intersections.add((i - dim(start, dim)) / dim(across, dim));
        }
        if (this.catenary.vertical()) {
            double min = Math.min(start.y, end.y);
            double max = Math.max(start.y, end.y);
            for (int y = (int) Math.ceil(min); y <= Math.floor(max); y++) this.intersections.add((y - min) / (max - min));
        } else {
            double min = branchExists(false) && branchExists(true)
                    ? this.catenary.scale() + this.catenary.offsetY() + start.y
                    : Math.min(start.y, end.y);
            for (boolean negative : new boolean[]{false, true}) {
                if (!branchExists(negative)) continue;
                double max = negative ? start.y : end.y;
                for (int y = Mth.ceil(min); y <= Mth.floor(max); y++) {
                    double yReal = y - start.y;
                    double posRel = (acosh((yReal - this.catenary.offsetY()) / this.catenary.scale(), negative)
                            * this.catenary.scale() + this.catenary.offsetX()) / lengthHor;
                    if (posRel >= 0.0 && posRel <= 1.0) this.intersections.add(posRel);
                }
            }
        }
        double last = 0.0;
        DoubleIterator it = this.intersections.iterator();
        while (it.hasNext()) {
            double current = it.nextDouble();
            if (current > 0.0 && current - last < 1.0E-5) it.remove();
            else last = current;
        }
    }

    public interface SegmentConsumer {
        void accept(BlockPos block, Vec3 from, Vec3 to);
    }

    private void forEachSegment(double eps, SegmentConsumer out) {
        DoubleIterator it = this.intersections.iterator();
        Vec3 last = this.catenary.point(it.nextDouble());
        while (it.hasNext()) {
            Vec3 next = this.catenary.point(it.nextDouble());
            Set<BlockPos> in = new HashSet<>();
            for (Vec3 pos : new Vec3[]{last, next}) closeCoordinates(pos, eps, in::add);
            for (BlockPos p : in) {
                Vec3 corner = Vec3.atLowerCornerOf(p);
                out.accept(p.offset(this.offset), last.subtract(corner), next.subtract(corner));
            }
            last = next;
        }
    }

    private static void closeCoordinates(Vec3 coord, double eps, Consumer<BlockPos> out) {
        for (int x = Mth.floor(coord.x - eps); x < Mth.ceil(coord.x + eps); x++) {
            for (int y = Mth.floor(coord.y - eps); y < Mth.ceil(coord.y + eps); y++) {
                for (int z = Mth.floor(coord.z - eps); z < Mth.ceil(coord.z + eps); z++) out.accept(new BlockPos(x, y, z));
            }
        }
    }
}
