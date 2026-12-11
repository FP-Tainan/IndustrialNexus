package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/**
 * Formas das casas da montadora ({@code AssemblerShapes} do IE), nas coordenadas do molde: a camada de baixo, as duas
 * esteiras, o miolo e a chapa do meio do teto são casas inteiras; o resto do corpo recua das beiradas de fora.
 */
public final class AssemblerShapes {
    private static final Set<BlockPos> FULL_BLOCKS = Set.of(new BlockPos(1, 1, 2), new BlockPos(1, 1, 1), new BlockPos(1, 1, 0),
            new BlockPos(1, 2, 1));

    private AssemblerShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        if (pos.getY() == 0 || FULL_BLOCKS.contains(pos)) return Shapes.block();
        double minX = 0.0, minZ = 0.0, maxX = 1.0, maxZ = 1.0;
        if (pos.getZ() == 0) minZ = 0.25;
        else if (pos.getZ() == 2) maxZ = 0.75;
        if (pos.getX() == 0) minX = 0.1875;
        else if (pos.getX() == 2) maxX = 0.8125;
        return Shapes.box(minX, 0.0, minZ, maxX, 1.0, maxZ);
    }
}
