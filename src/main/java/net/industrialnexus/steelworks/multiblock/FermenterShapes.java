package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formas das casas do fermentador de etanol ({@code FermenterShapes} do IE): a base é meia altura com os pés das cubas;
 * as cubas são caixas altas que ocupam as duas camadas de cima; a engenharia de redstone é metade de trás.
 */
public final class FermenterShapes {
    private FermenterShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (pos.equals(new BlockPos(2, 0, 2))) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(0.125, 0.5, 0.625, 0.25, 1.0, 0.875),
                    Shapes.box(0.75, 0.5, 0.625, 0.875, 1.0, 0.875));
        }
        boolean flipZ = z == 0, flipX = x == 1;
        if (y == 0 && x <= 1 && z <= 1) {
            VoxelShape shape = Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), flip(0.0625, 0.5, 0.6875, 0.3125, 1.1875, 0.9375, flipZ, flipX));
            if (pos.equals(new BlockPos(1, 0, 1))) {
                shape = Shapes.or(shape, Shapes.box(0.0, 0.5, 0.375, 1.125, 0.75, 0.625), Shapes.box(0.875, 0.5, -0.125, 1.125, 0.75, 0.375),
                        Shapes.box(0.875, 0.75, -0.125, 1.125, 1.0, 0.125));
            }
            return shape;
        }
        if (y >= 1 && x <= 1 && z <= 1) {
            double minY = y < 2 ? 0.1875 : -0.8125, maxY = y < 2 ? 2.0 : 1.0;
            return flip(0.0625, minY, 0.0, 1.0, maxY, 0.9375, flipZ, flipX);
        }
        if (y == 0 && !pos.equals(new BlockPos(2, 0, 1)) && !pos.equals(new BlockPos(0, 0, 2))) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        if (pos.equals(new BlockPos(2, 1, 2))) return Shapes.box(0.0, 0.0, 0.5, 1.0, 1.0, 1.0);
        return Shapes.block();
    }

    /** {@code Utils.flipBoxes(flipFront, flipRight, ...)}: espelha em z e em x dentro da casa. */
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
