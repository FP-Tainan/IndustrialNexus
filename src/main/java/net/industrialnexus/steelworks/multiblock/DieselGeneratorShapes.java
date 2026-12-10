package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formas das casas do gerador a diesel ({@code DieselGeneratorShapes} do IE): o radiador da frente com as bordas
 * recortadas, os canos de combustível de baixo, o tanque estreito de cima, os geradores de trás em meia altura com pés.
 */
public final class DieselGeneratorShapes {
    private DieselGeneratorShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (pos.equals(new BlockPos(1, 1, 4))) {
            return Shapes.or(Shapes.box(0.0, 0.5, 0.0, 1.0, 1.0, 1.0), Shapes.box(0.0, -0.5, -0.625, 1.0, 0.5, 1.0));
        }
        if (y == 1 && z == 4) {
            boolean flip = x == 2;
            return Shapes.or(flip(0.0, 0.5, 0.0, 1.0, 1.0, 1.0, flip), flip(0.125, 0.0, 0.125, 0.375, 0.5, 0.375, flip),
                    flip(0.125, 0.0, 0.625, 0.375, 0.5, 0.875, flip));
        }
        if (pos.equals(new BlockPos(2, 1, 2))) {
            return Shapes.or(blockBounds(pos), Shapes.box(0.5, 0.25, 0.3125, 1.0, 0.75, 0.6875), Shapes.box(0.6875, -0.5, 0.4375, 0.8125, 0.25, 0.5625));
        }
        if (x % 2 == 0 && y == 0 && z < 4) {
            boolean flip = x == 2;
            VoxelShape shape = blockBounds(pos);
            if (z > 2) {
                shape = Shapes.or(shape, flip(0.125, 0.5625, 0.25, 1.0, 0.8125, 0.5, flip), flip(0.125, 0.5625, 0.5, 0.375, 0.8125, 1.0, flip));
            } else if (z > 0) {
                double offset = z > 1 ? 0.0 : 1.0;
                shape = Shapes.or(shape, flip(0.4375, 0.5, -0.5625 + offset, 1.0, 1.0, 0.75 + offset, flip));
            }
            if (z < 2) {
                double offset = z == 1 ? 0.0 : 1.0;
                shape = Shapes.or(shape, flip(0.375, 0.5625, 0.5625 + offset, 0.4375, 0.8125, 0.8125 + offset, flip),
                        flip(0.375, 0.5625, -0.875 + offset, 0.5, 0.8125, -0.625 + offset, flip),
                        flip(0.125, 0.5625, -0.875 + offset, 0.375, 0.8125, 0.8125 + offset, flip));
            }
            // o IE espelha também a caixa da casa, mas aqui ela é a meia altura cheia, que não muda
            return shape;
        }
        return blockBounds(pos);
    }

    /** {@code getBlockBounds}. */
    private static VoxelShape blockBounds(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (pos.equals(new BlockPos(1, 0, 4))) return Shapes.box(0.0, 0.5, -0.625, 1.0, 1.5, 1.0);
        if (pos.equals(new BlockPos(0, 0, 4)) || pos.equals(new BlockPos(2, 1, 0)) || pos.equals(new BlockPos(2, 2, 0))) {
            return Shapes.box(0.0, 0.0, 0.0, 0.5, y == 2 ? 0.8125 : 1.0, z == 0 ? 1.125 : 1.0);
        }
        if (pos.equals(new BlockPos(2, 0, 4)) || pos.equals(new BlockPos(0, 1, 0)) || pos.equals(new BlockPos(0, 2, 0))) {
            return Shapes.box(0.5, 0.0, 0.0, 1.0, y == 2 ? 0.8125 : 1.0, z == 0 ? 1.125 : 1.0);
        }
        if (pos.equals(new BlockPos(1, 2, 0))) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.8125, 0.625);
        if (y == 1 && z == 4) return Shapes.box(0.0, 0.5, 0.0, 1.0, 1.0, 1.0);
        if (x == 1 && y > 0 && z == 3) return Shapes.box(0.0625, 0.0, 0.0, 0.9375, y == 2 ? 0.3125 : 1.0, 0.625);
        if (x == 1 && y == 2 && z >= 1 && z <= 2) return Shapes.box(0.0625, 0.0, 0.0, 0.9375, 0.3125, 1.0);
        if (x % 2 == 0 && y == 0) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        boolean lessThan21 = y == 0 || y == 1 && z > 2;
        if (x == 0 && y < 2) return Shapes.box(0.9375, -0.5, 0.0, 1.0, 0.625, lessThan21 ? 0.625 : 1.0);
        if (x == 2 && y < 2) return Shapes.box(0.0, -0.5, 0.0, 0.0625, 0.625, lessThan21 ? 0.625 : 1.0);
        if (x % 2 == 0 && y == 2 && z == 2) return flip(0.5625, 0.0, -0.0625, 1.0625, x == 2 ? 1.125 : 0.75, 0.4375, x == 2);
        return Shapes.block();
    }

    /** {@code Utils.flipBox(false, flipRight, ...)}: espelha em x dentro da casa. */
    private static VoxelShape flip(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, boolean flipX) {
        if (flipX) {
            double a = 1 - maxX;
            maxX = 1 - minX;
            minX = a;
        }
        return Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
    }
}
