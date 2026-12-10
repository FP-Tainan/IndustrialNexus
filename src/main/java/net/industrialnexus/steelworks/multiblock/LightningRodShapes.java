package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formas das casas do para-raios ({@code LightningRodShapes} do IE), nas coordenadas do molde: a bobina de cima um
 * pouco mais larga que a casa, lajes nos cantos de baixo, os postes dos cantos do meio (que descem meia casa e sobem um
 * quarto) e as barras finas que ligam as bobinas de cobre em cima. A coluna do meio e os lados de baixo são cheios.
 */
public final class LightningRodShapes {
    private LightningRodShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (x == 1 && y == 2 && z == 1) return Shapes.box(-0.125, 0.0, -0.125, 1.125, 1.0, 1.125);
        if ((x == 1 && z == 1) || (y < 2 && (x + z) % 2 == 1)) return Shapes.block();
        if (y == 0) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        double xMin = 0.0, xMax = 1.0, yMin = 0.0, yMax = 1.0, zMin = 0.0, zMax = 1.0;
        if (x % 2 == 0 && z % 2 == 0) {
            if (y < 2) {
                yMin = -0.5;
                yMax = 1.25;
                xMin = x != 0 ? 0.1875 : 0.5625;
                xMax = x != 2 ? 0.8125 : 0.4375;
                zMin = z >= 2 ? 0.1875 : 0.5625;
                zMax = z != 2 ? 0.8125 : 0.4375;
            } else {
                yMin = 0.25;
                yMax = 0.75;
                xMin = x != 0 ? 0.0 : 0.375;
                xMax = x != 2 ? 1.0 : 0.625;
                zMin = z >= 2 ? 0.0 : 0.375;
                zMax = z != 2 ? 1.0 : 0.625;
            }
        } else if (y >= 2) {
            yMin = 0.25;
            yMax = 0.75;
            xMin = x == 0 ? 0.375 : 0.0;
            xMax = x == 2 ? 0.625 : 1.0;
            zMin = z == 0 ? 0.375 : 0.0;
            zMax = z == 2 ? 0.625 : 1.0;
        }
        return Shapes.box(xMin, yMin, zMin, xMax, yMax, zMax);
    }
}
