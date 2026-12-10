package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formas das casas da refinaria ({@code RefineryShapes} do IE): base de meia altura com os pés nos cantos; as duas torres
 * de chapa de ferro são caixas que passam das casas, uma por lado; a engenharia de redstone é metade de trás e a pesada
 * do meio é um pouco mais estreita.
 */
public final class RefineryShapes {
    private RefineryShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (z % 2 == 0 && y == 0 && x % 4 == 0) {
            VoxelShape shape = Shapes.or(flip(0.0, 0.0, 0.0, 1.0, 0.5, 1.0, z == 0, x == 0), flip(0.25, 0.5, 0.0, 0.5, 1.375, 0.25, z == 0, x == 0));
            if (pos.equals(new BlockPos(4, 0, 2))) {
                shape = Shapes.or(shape, Shapes.box(0.125, 0.5, 0.625, 0.25, 1.0, 0.875), Shapes.box(0.75, 0.5, 0.625, 0.875, 1.0, 0.875));
            }
            return shape;
        }
        if (z % 2 == 0 && y == 0 && x % 2 == 1) {
            return Shapes.or(flip(0.0, 0.0, 0.0, 1.0, 0.5, 1.0, z == 0, x == 1), flip(0.0, 0.5, 0.0, 0.25, 1.375, 0.25, z == 0, x == 1));
        }
        if (z < 2 && y > 0 && (x % 4 == 0 || x % 2 == 1)) {
            double minZ = z == 0 ? 0.75 : -0.25, maxZ = z == 0 ? 2.25 : 1.25;
            double minY = y == 1 ? 0.5 : -0.5, maxY = y == 1 ? 2.0 : 1.0;
            return x % 4 == 0 ? flip(0.5, minY, minZ, 2.0, maxY, maxZ, false, x == 4) : flip(-0.5, minY, minZ, 1.0, maxY, maxZ, false, x == 3);
        }
        if (pos.equals(new BlockPos(4, 1, 2))) return Shapes.box(0.0, 0.0, 0.5, 1.0, 1.0, 1.0);
        if (pos.equals(new BlockPos(2, 1, 2))) return Shapes.box(0.0625, 0.0, 0.0625, 0.9375, 1.0, 0.9375);
        return Shapes.block();
    }

    /** {@code Utils.flipBox(flipFront, flipRight, ...)}: espelha em z e em x dentro da casa. */
    private static VoxelShape flip(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, boolean flipZ, boolean flipX) {
        if (flipX) {
            double a = 1 - maxX;
            maxX = 1 - minX;
            minX = a;
        }
        if (flipZ) {
            double a = 1 - maxZ;
            maxZ = 1 - minZ;
            minZ = a;
        }
        return Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
    }
}
