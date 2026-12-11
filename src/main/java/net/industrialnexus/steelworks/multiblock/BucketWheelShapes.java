package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/**
 * Formas das casas da roda de caçambas ({@code BucketWheelShapes} do IE): as pontas de cima e de baixo e as dos lados
 * recuam um quarto, para a roda parecer redonda; o resto é casa inteira.
 */
public final class BucketWheelShapes {
    private static final Set<BlockPos> BOTTOM = Set.of(new BlockPos(3, 0, 0), new BlockPos(2, 1, 0), new BlockPos(4, 1, 0));
    private static final Set<BlockPos> TOP = Set.of(new BlockPos(3, 6, 0), new BlockPos(2, 5, 0), new BlockPos(4, 5, 0));
    private static final Set<BlockPos> LEFT = Set.of(new BlockPos(0, 3, 0), new BlockPos(1, 2, 0), new BlockPos(1, 4, 0));
    private static final Set<BlockPos> RIGHT = Set.of(new BlockPos(6, 3, 0), new BlockPos(5, 2, 0), new BlockPos(5, 4, 0));

    private BucketWheelShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        if (BOTTOM.contains(pos)) return Shapes.box(0.0, 0.25, 0.0, 1.0, 1.0, 1.0);
        if (TOP.contains(pos)) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.75, 1.0);
        if (LEFT.contains(pos)) return Shapes.box(0.25, 0.0, 0.0, 1.0, 1.0, 1.0);
        if (RIGHT.contains(pos)) return Shapes.box(0.0, 0.0, 0.0, 0.75, 1.0, 1.0);
        return Shapes.block();
    }
}
