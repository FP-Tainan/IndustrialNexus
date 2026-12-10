package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Function;

/**
 * Formas do tanque de chapa e do silo ({@code SiloTankShapes} do IE): as pernas são postes finos (no silo, encostados
 * no canto de fora); a borda de cima é meia laje com uma coluna do lado de dentro; o resto é bloco cheio.
 *
 * @param height     a camada de cima
 * @param offsetLegs pernas no canto (silo) em vez de no meio da casa (tanque)
 */
public record SiloTankShapes(int height, boolean offsetLegs) implements Function<BlockPos, VoxelShape> {
    public static final SiloTankShapes TANK = new SiloTankShapes(4, false);
    public static final SiloTankShapes SILO = new SiloTankShapes(6, true);

    @Override
    public VoxelShape apply(BlockPos local) {
        boolean center = local.getX() == 1 && local.getZ() == 1;
        if (!center && local.getY() == 0) {
            double xMin = 0.375, xMax = 0.625, zMin = 0.375, zMax = 0.625;
            if (this.offsetLegs) {
                xMin = local.getX() == 2 ? 0.75 : 0.0;
                xMax = local.getX() == 0 ? 0.25 : 1.0;
                zMin = local.getZ() == 2 ? 0.75 : 0.0;
                zMax = local.getZ() == 0 ? 0.25 : 1.0;
            }
            return Shapes.box(xMin, 0.0, zMin, xMax, 1.0, zMax);
        }
        if (!center && local.getY() == this.height) {
            double xMin = local.getX() == 0 ? 0.5 : 0.0;
            double xMax = local.getX() == 2 ? 0.5 : 1.0;
            double zMin = local.getZ() == 0 ? 0.5 : 0.0;
            double zMax = local.getZ() == 2 ? 0.5 : 1.0;
            return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(xMin, 0.0, zMin, xMax, 1.0, zMax));
        }
        return Shapes.block();
    }
}
