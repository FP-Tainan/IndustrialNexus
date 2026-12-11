package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Formas da estante de caixotes ({@code ShelfShapes} do IE): o piso de cada andar, as pernas e o caixote da casa. */
public final class ShelfShapes {
    private static final double[] CRATE_X = {0.3125, 0.1875, 0.0625, -0.0625};

    private ShelfShapes() {
    }

    public static VoxelShape shape(BlockPos local) {
        int x = local.getX(), y = local.getY(), z = local.getZ();
        VoxelShape floor = y == 0 ? Shapes.empty()
                : Shapes.box(x == 0 ? 0.0625 : 0.0, -0.1875, z == 0 ? 0.0625 : 0.0, x == 3 ? 0.9375 : 1.0, -0.0625, z == 1 ? 0.9375 : 1.0);
        double legY = y == 0 ? 0.0 : -0.0625;
        VoxelShape leg = y == 3 ? Shapes.empty()
                : x == 0 ? Shapes.box(0.0, legY, z == 0 ? 0.0 : 0.75, 0.25, legY + 1.0, z == 0 ? 0.25 : 1.0)
                : x == 3 ? Shapes.box(0.75, legY, z == 0 ? 0.0 : 0.75, 1.0, legY + 1.0, z == 0 ? 0.25 : 1.0)
                : Shapes.empty();
        VoxelShape crate = y == 0 ? Shapes.empty()
                : Shapes.box(CRATE_X[x], -0.0625, z == 0 ? 0.25 : 0.0, CRATE_X[x] + 0.75, 0.6875, z == 0 ? 1.0 : 0.75);
        return Shapes.or(floor, leg, crate);
    }
}
