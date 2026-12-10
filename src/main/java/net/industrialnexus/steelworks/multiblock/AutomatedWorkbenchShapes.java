package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/**
 * Formas das casas da prancheta automática ({@code AutoWorkbenchShapes} do IE), nas coordenadas do molde: a camada de
 * baixo e as duas engenharias leves de cima são cheias; as esteiras, chapas de dois pixels; a mesa da planta na frente
 * fica abaixo do topo e recuada; a engenharia pesada de cima é só a base baixa da prensa.
 */
public final class AutomatedWorkbenchShapes {
    private static final Set<BlockPos> HIGH_FULL = Set.of(new BlockPos(0, 1, 2), new BlockPos(0, 1, 1));
    private static final Set<BlockPos> CONVEYORS = Set.of(new BlockPos(1, 1, 1), new BlockPos(2, 1, 1), new BlockPos(0, 1, 0), new BlockPos(1, 1, 0));

    private AutomatedWorkbenchShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        if (pos.getY() == 0 || HIGH_FULL.contains(pos)) return Shapes.block();
        if (CONVEYORS.contains(pos)) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.125, 1.0);
        double xMax = 1.0, yMax = 1.0, zMin = 0.0;
        if (pos.getY() == 1 && pos.getZ() == 2 && (pos.getX() == 1 || pos.getX() == 2)) {
            yMax = 0.8125;
            zMin = 0.1875;
            if (pos.getX() == 2) xMax = 0.875;
        }
        if (pos.equals(new BlockPos(2, 1, 0))) {
            yMax = 0.3125;
            zMin = 0.25;
            xMax = 0.875;
        }
        return Shapes.box(0.0, 0.0, zMin, xMax, yMax, 1.0);
    }
}
