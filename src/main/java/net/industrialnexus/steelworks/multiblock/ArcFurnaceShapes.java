package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/**
 * Formas das casas do forno a arco ({@code ArcFurnaceShapes} do IE), nas coordenadas do molde: o painel de redstone com
 * as alças, as entradas de energia de trás com o cano saindo, as pernas dos lados com as barras que as ligam, as lajes
 * do chão, a borda da cuba por cima do vão e a torre dos eletrodos.
 */
public final class ArcFurnaceShapes {
    private static final Set<BlockPos> HALF_FRONT = Set.of(new BlockPos(3, 0, 4), new BlockPos(1, 0, 4));
    private static final Set<BlockPos> SIDE_PIPES = Set.of(new BlockPos(4, 1, 1), new BlockPos(0, 1, 1));
    private static final Set<BlockPos> LEG_MIDDLE = Set.of(new BlockPos(4, 2, 2), new BlockPos(0, 2, 2));
    private static final Set<BlockPos> HALF_SIDE = Set.of(new BlockPos(3, 2, 4), new BlockPos(1, 2, 4), new BlockPos(3, 3, 0),
            new BlockPos(1, 3, 0), new BlockPos(3, 4, 0), new BlockPos(1, 4, 0));

    private ArcFurnaceShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (pos.equals(new BlockPos(0, 0, 4))) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(0.125, 0.5, 0.625, 0.25, 1.0, 0.875),
                    Shapes.box(0.75, 0.5, 0.625, 0.875, 1.0, 0.875));
        }
        if (z == 0 && y == 1 && x >= 1 && x <= 3) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.25, 1.0, 1.0, 1.0), Shapes.box(0.25, 0.25, 0.0, 0.75, 0.75, 0.25));
        }
        if (x % 4 == 0 && z <= 2) return leg(pos);
        if (HALF_FRONT.contains(pos)) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 0.5625);
        if (y == 0 && z > 0 && !pos.equals(new BlockPos(2, 0, 4))) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        if (pos.equals(new BlockPos(0, 1, 4))) return Shapes.box(0.0, 0.0, 0.5, 1.0, 1.0, 1.0);
        if (x >= 1 && x <= 3 && y == 1 && z >= 1 && z <= 2) {
            // a borda da cuba por cima do vão: o meio inteiro, os lados recuados (o da direita espelhado)
            double minX = 0.0, minZ = 0.0, maxX = 1.0, maxZ = 1.0;
            if (x != 2) {
                minX = 0.125;
                minZ = 0.125;
                maxZ = 0.875;
                if (x == 3) {
                    maxX = 1.0 - minX;
                    minX = 0.0;
                }
            }
            double shift = z == 2 ? 0.875 : 0.0;
            return Shapes.box(minX, 0.5, minZ + shift, maxX, 1.0, maxZ + shift);
        }
        if (SIDE_PIPES.contains(pos)) return flip(0.125, 0.125, 0.0, 0.375, 0.375, 1.0, x == 4);
        if (pos.equals(new BlockPos(2, 3, 0))) return Shapes.box(0.0, 0.0, 0.375, 1.0, 1.0, 0.625);
        if (pos.equals(new BlockPos(2, 4, 0))) return Shapes.box(0.0, 0.0, 0.3125, 1.0, 0.9375, 1.0);
        if (pos.equals(new BlockPos(2, 4, 1))) return Shapes.box(0.0, 0.625, 0.0, 1.0, 0.9375, 1.0);
        if (pos.equals(new BlockPos(2, 4, 2))) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.9375, 0.875);
        if (HALF_SIDE.contains(pos)) return flip(0.5, 0.0, 0.0, 1.0, 1.0, 1.0, x == 3);
        return Shapes.block();
    }

    /** As pernas dos lados (x 0 e 4, z até 2): meia casa de pé e as barras que correm para a frente. */
    private static VoxelShape leg(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        VoxelShape result = y == 0 ? Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0) : Shapes.empty();
        boolean flip = x == 4;
        double minX = !flip ? 0.5 : 0.0, maxX = flip ? 0.5 : 1.0;
        result = Shapes.or(result, Shapes.box(minX, y == 0 ? 0.5 : 0.0, 0.0, maxX, 1.0, 1.0));
        int move = 2 - z;
        if (y == 0) {
            minX = !flip ? 0.125 : 0.625;
            maxX = !flip ? 0.375 : 0.875;
            result = Shapes.or(result, Shapes.box(minX, 0.6875, -1.625 + move, maxX, 0.9375, 0.625 + move));
            minX = !flip ? 0.375 : 0.5;
            maxX = !flip ? 0.5 : 0.625;
            result = Shapes.or(result, Shapes.box(minX, 0.6875, 0.375 + move, maxX, 0.9375, 0.625 + move),
                    Shapes.box(minX, 0.6875, -1.625 + move, maxX, 0.9375, -1.375 + move));
        } else if (y == 1) {
            minX = !flip ? 0.125 : 0.625;
            maxX = !flip ? 0.375 : 0.875;
            result = Shapes.or(result, Shapes.box(minX, 0.125, -1.625 + move, maxX, 0.375, 0.625 + move));
            minX = !flip ? 0.375 : 0.5;
            maxX = !flip ? 0.5 : 0.625;
            double offsetY = x == 0 ? 0.6875 : 0.0;
            result = Shapes.or(result, Shapes.box(minX, 0.125 + offsetY, 0.375 + move, maxX, 0.375 + offsetY, 0.625 + move));
            if (x == 0) {
                result = Shapes.or(result, Shapes.box(!flip ? 0.125 : 0.625, 0.375, 0.375 + move, !flip ? 0.375 : 0.875, 1.0625, 0.625 + move));
            }
            result = Shapes.or(result, Shapes.box(minX, 0.125, -1.625 + move, maxX, 0.375, -1.375 + move));
        } else if (LEG_MIDDLE.contains(pos)) {
            minX = !flip ? 0.375 : 0.5;
            maxX = !flip ? 0.5 : 0.625;
            result = Shapes.or(result, Shapes.box(minX, 0.25, 0.25, maxX, 0.75, 0.75));
        }
        return result;
    }

    /** {@code Utils.flipBoxes(false, flipRight, ...)}: espelha em x dentro da casa. */
    private static VoxelShape flip(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, boolean flipX) {
        if (flipX) {
            double a = 1 - maxX;
            maxX = 1 - minX;
            minX = a;
        }
        return Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
    }
}
