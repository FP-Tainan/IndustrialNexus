package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/**
 * Formas das casas do alto-forno aprimorado ({@code AdvBlastFurnaceShapes}): a coluna do meio, a saída de trás e o
 * funil são cubos; o anel de fora recua conforme a malha afina para cima, e a calha da frente é uma caixa estreita.
 */
public final class ImprovedBlastFurnaceShapes {
    private static final Set<BlockPos> FULL = Set.of(new BlockPos(1, 0, 0), new BlockPos(1, 1, 0), new BlockPos(1, 3, 1));

    private ImprovedBlastFurnaceShapes() {}

    public static VoxelShape shape(BlockPos local) {
        if (local.getX() == 1 && local.getZ() == 1 || FULL.contains(local)) return Shapes.block();
        if (local.equals(new BlockPos(1, 0, 2))) return Shapes.box(0.1875, 0.0, 0.0, 0.8125, 0.8125, 1.0);
        double indent = switch (local.getY()) {
            case 0 -> local.getZ() == 1 ? 0.5 : 0.6875;
            case 1 -> 0.5;
            case 2 -> 0.625;
            default -> 1.0;
        };
        double xMin = local.getX() == 0 ? indent : 0.0;
        double xMax = local.getX() == 2 ? 1.0 - indent : 1.0;
        double zMin = local.getZ() == 0 ? indent : 0.0;
        double zMax = local.getZ() == 2 ? 1.0 - indent : 1.0;
        return Shapes.box(xMin, 0.0, zMin, xMax, 1.0, zMax);
    }
}
