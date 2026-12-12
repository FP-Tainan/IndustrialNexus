package net.industrialnexus.steelworks.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Os blocos sólidos que uma reta atravessa ({@code Raytracer} do IE) e o primeiro deles ({@code Utils.rayTraceForFirst}),
 * do jeito do IE: anda casa a casa em cada eixo e testa a forma de colisão de cada bloco.
 */
public final class Raytracer {
    private Raytracer() {}

    public static Set<BlockPos> rayTrace(Vec3 start, Vec3 end, Level level) {
        return rayTrace(start, end, level, pos -> {});
    }

    /** Também entrega a {@code out} cada casa que a reta atravessa, sólida ou não (o fio do gancho mora no ar). */
    public static Set<BlockPos> rayTrace(Vec3 start, Vec3 end, Level level, Consumer<BlockPos> out) {
        Set<BlockPos> hits = new HashSet<>();
        Set<BlockPos> checked = new HashSet<>();
        for (Direction.Axis axis : Direction.Axis.values()) {
            // como no IE, a troca vale para os eixos seguintes também
            if (start.get(axis) > end.get(axis)) {
                Vec3 swap = start;
                start = end;
                end = swap;
            }
            double min = start.get(axis);
            double dif = end.get(axis) - min;
            double lengthAdd = Math.ceil(min) - start.get(axis);
            Vec3 mov = start.subtract(end);
            if (mov.get(axis) != 0.0) {
                mov = mov.scale(1.0 / mov.get(axis));
                ray(dif, mov, start, lengthAdd, hits, level, checked, out);
            }
        }
        if (checked.isEmpty()) {
            BlockPos pos = BlockPos.containing(start);
            if (hit(level, pos, start, end)) hits.add(pos);
            out.accept(pos);
        }
        return hits;
    }

    private static void ray(double dif, Vec3 mov, Vec3 start, double lengthAdd, Set<BlockPos> hits, Level level, Set<BlockPos> checked,
            Consumer<BlockPos> out) {
        for (int i = 0; i < dif; i++) {
            Vec3 pos = start.add(mov.scale(i + lengthAdd + 0.0625));
            Vec3 posNext = start.add(mov.scale(i + 1 + lengthAdd + 0.0625));
            Vec3 posPrev = start.add(mov.scale(i + lengthAdd - 0.0625));
            Vec3 posVeryPrev = start.add(mov.scale(i - 1 + lengthAdd - 0.0625));
            BlockPos blockPos = BlockPos.containing(pos);
            if (!checked.contains(blockPos) && i + lengthAdd + 0.0625 < dif) {
                if (hit(level, blockPos, pos, posNext)) hits.add(blockPos);
                checked.add(blockPos);
                out.accept(blockPos);
            }
            blockPos = BlockPos.containing(posPrev);
            if (!checked.contains(blockPos) && i + lengthAdd - 0.0625 < dif) {
                if (hit(level, blockPos, posVeryPrev, posPrev)) hits.add(blockPos);
                checked.add(blockPos);
                out.accept(blockPos);
            }
        }
    }

    private static boolean hit(Level level, BlockPos pos, Vec3 from, Vec3 to) {
        BlockState state = level.getBlockState(pos);
        HitResult result = state.getCollisionShape(level, pos).clip(from, to, pos);
        return result != null && result.getType() != HitResult.Type.MISS;
    }

    /**
     * {@code rayTraceForFirst}: o bloco atingido mais perto do começo. Como no IE, as três filtragens olham a coordenada
     * x ({@code findMinOrMax(..., 0)}), mesmo quando a reta anda em y ou z.
     */
    public static @Nullable BlockPos first(Vec3 start, Vec3 end, Level level, Set<BlockPos> ignore) {
        Set<BlockPos> trace = rayTrace(start, end, level);
        trace.removeAll(ignore);
        if (start.x != end.x) trace = minOrMax(trace, start.x > end.x);
        if (start.y != end.y) trace = minOrMax(trace, start.y > end.y);
        if (start.z != end.z) trace = minOrMax(trace, start.z > end.z);
        return trace.isEmpty() ? null : trace.iterator().next();
    }

    private static Set<BlockPos> minOrMax(Set<BlockPos> in, boolean max) {
        int best = max ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (BlockPos pos : in) {
            if (max ^ pos.getX() < best) best = pos.getX();
        }
        Set<BlockPos> out = new HashSet<>();
        for (BlockPos pos : in) {
            if (pos.getX() == best) out.add(pos);
        }
        return out;
    }
}
