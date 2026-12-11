package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/**
 * Formas das casas do misturador ({@code MixerShapes} do IE), nas coordenadas do molde: as quatro casas da cuba com as
 * paredes de chapa, os canos embaixo com os pés, a caixa do motor em cima e o painel de redstone pela metade.
 */
public final class MixerShapes {
    private static final Set<BlockPos> FULL_BOTTOM = Set.of(new BlockPos(0, 0, 2), new BlockPos(0, 0, 1), new BlockPos(1, 0, 2));

    private MixerShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (pos.equals(new BlockPos(2, 0, 2))) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(0.125, 0.5, 0.625, 0.25, 1.0, 0.875),
                    Shapes.box(0.75, 0.5, 0.625, 0.875, 1.0, 0.875));
        }
        boolean flipZ = z == 0, flipX = x == 2;
        if (x > 0 && y == 0 && z < 2) {
            VoxelShape shape = Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), flip(0.0625, 0.5, 0.6875, 0.3125, 1.0, 0.9375, flipZ, flipX));
            if (pos.equals(new BlockPos(1, 0, 1))) {
                // o cano do meio: o IE põe estas caixas sem espelhar
                shape = Shapes.or(shape, Shapes.box(0.0, 0.5, 0.375, 1.125, 0.75, 0.625), Shapes.box(0.875, 0.5, -0.125, 1.125, 0.75, 0.375),
                        Shapes.box(0.875, 0.75, -0.125, 1.125, 1.0, 0.125));
            }
            return shape;
        }
        if (x > 0 && y == 1 && z < 2) {
            return Shapes.or(flip(0.1875, -0.25, 0.0, 1.0, 0.0, 0.8125, flipZ, flipX), flip(0.0625, 0.0, 0.0, 0.1875, 1.0, 0.9375, flipZ, flipX),
                    flip(0.1875, 0.0, 0.8125, 1.0, 1.0, 0.9375, flipZ, flipX));
        }
        if (pos.equals(new BlockPos(0, 2, 1))) return Shapes.box(0.1875, 0.0, 0.1875, 1.0, 0.625, 0.6875);
        if (pos.equals(new BlockPos(1, 2, 1))) {
            return Shapes.or(Shapes.box(0.5625, 0.1875, -0.4375, 1.4375, 1.0, 0.4375), Shapes.box(0.0, 0.0, 0.0, 0.5625, 0.875, 0.5));
        }
        if (y == 0 && !FULL_BOTTOM.contains(pos)) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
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
