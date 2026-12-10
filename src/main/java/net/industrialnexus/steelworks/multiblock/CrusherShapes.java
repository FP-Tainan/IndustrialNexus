package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/**
 * Formas das casas do britador ({@code CrusherShapes} do IE), nas coordenadas do molde: lajes no chão, a calha do meio
 * aberta em cima para os itens caírem nos tambores, as paredes finas do funil e a caixa de redstone de meia casa.
 */
public final class CrusherShapes {
    private static final Set<BlockPos> SLABS = Set.of(new BlockPos(3, 0, 2), new BlockPos(1, 0, 2), new BlockPos(0, 0, 2),
            new BlockPos(3, 0, 1), new BlockPos(1, 0, 1), new BlockPos(3, 0, 0), new BlockPos(2, 0, 0), new BlockPos(1, 0, 0),
            new BlockPos(0, 0, 0), new BlockPos(0, 1, 1));
    private static final Set<BlockPos> NO_CROSS_WALL = Set.of(new BlockPos(2, 1, 2), new BlockPos(2, 2, 2), new BlockPos(2, 1, 0),
            new BlockPos(2, 2, 0));
    private static final Set<BlockPos> FEET = Set.of(new BlockPos(3, 1, 2), new BlockPos(2, 1, 2), new BlockPos(1, 1, 2),
            new BlockPos(3, 1, 0), new BlockPos(2, 1, 0), new BlockPos(1, 1, 0));
    private static final Set<BlockPos> CORNER_SLABS = Set.of(new BlockPos(3, 0, 2), new BlockPos(1, 0, 2), new BlockPos(3, 0, 0),
            new BlockPos(1, 0, 0));

    private CrusherShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (z == 1 && x == 2) return basic(pos);
        if (pos.equals(new BlockPos(0, 0, 2))) {
            return Shapes.or(Shapes.box(0.125, 0.5, 0.625, 0.25, 1.0, 0.875), Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0),
                    Shapes.box(0.75, 0.5, 0.625, 0.875, 1.0, 0.875));
        }
        if (z == 1 && x >= 1 && x <= 3 && y >= 1 && y <= 2) {
            VoxelShape result = Shapes.empty();
            double minY = 0.5;
            double minX = x == 1 ? 0.4375 : 0.0;
            double maxX = x == 3 ? 0.5625 : 1.0;
            if (y == 1) result = Shapes.box(minX, 0.5, 0.0, maxX, 0.75, 1.0);
            else minY = 0.0;
            minX = x == 1 ? 0.1875 : x == 3 ? 0.5625 : 0.0;
            maxX = x == 3 ? 0.8125 : x == 1 ? 0.4375 : 1.0;
            return Shapes.or(result, Shapes.box(minX, minY, 0.0, maxX, 1.0, 1.0));
        }
        if ((z == 0 || z == 2) && y > 0 && x > 0 && x < 4) {
            boolean back = z == 0;
            boolean right = x == 1;
            boolean left = x == 3;
            VoxelShape result = Shapes.empty();
            double minY = 0.5;
            double minX = right ? 0.4375 : 0.0;
            double maxX = left ? 0.5625 : 1.0;
            double minZ = back ? 0.4375 : 0.0;
            double maxZ = !back ? 0.5625 : 1.0;
            if (y == 1) result = Shapes.box(minX, 0.5, minZ, maxX, 0.75, maxZ);
            else minY = 0.0;
            minX = right ? 0.1875 : 0.0;
            maxX = left ? 0.8125 : 1.0;
            minZ = back ? 0.1875 : 0.5625;
            maxZ = !back ? 0.8125 : 0.4375;
            result = Shapes.or(result, Shapes.box(minX, minY, minZ, maxX, 1.0, maxZ));
            if (!NO_CROSS_WALL.contains(pos)) {
                minX = right ? 0.1875 : 0.5625;
                maxX = left ? 0.8125 : 0.4375;
                minZ = back ? 0.4375 : 0.0;
                maxZ = !back ? 0.5625 : 1.0;
                result = Shapes.or(result, Shapes.box(minX, minY, minZ, maxX, 1.0, maxZ));
                if (FEET.contains(pos)) {
                    minZ = back ? 0.25 : 0.5;
                    maxZ = back ? 0.5 : 0.75;
                    result = Shapes.or(result, Shapes.box(0.25, 0.0, minZ, 0.75, 0.5, maxZ));
                }
            }
            return result;
        }
        if (CORNER_SLABS.contains(pos)) {
            // Utils.flipBoxes(z == 0, x == 3, ...): espelha em z na fileira de trás e em x na coluna da esquerda
            return Shapes.or(flip(0.25, 0.5, 0.5, 0.5, 1.0, 0.75, z == 0, x == 3), Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0));
        }
        return basic(pos);
    }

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

    private static VoxelShape basic(BlockPos pos) {
        if (SLABS.contains(pos)) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        if (pos.equals(new BlockPos(2, 1, 1))) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.75, 1.0);
        if (pos.equals(new BlockPos(2, 2, 1))) return Shapes.empty();
        if (pos.getY() > 0 && pos.getX() > 0 && pos.getX() < 4) {
            double minX = pos.getX() == 3 ? 0.1875 : 0.0;
            double maxX = pos.getX() == 1 ? 0.8125 : 1.0;
            double maxZ = pos.getZ() == 2 ? 0.8125 : 1.0;
            return Shapes.box(minX, 0.0, 0.0, maxX, 1.0, maxZ);
        }
        return pos.equals(new BlockPos(0, 1, 2)) ? Shapes.box(0.0, 0.0, 0.5, 1.0, 1.0, 1.0) : Shapes.block();
    }
}
