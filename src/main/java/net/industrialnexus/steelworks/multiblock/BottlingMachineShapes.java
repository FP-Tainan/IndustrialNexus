package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formas das casas da envasadora ({@code BottlingMachineShapes} do IE), nas coordenadas do molde: a laje do andaime de
 * trás no meio, a fila de esteiras rasa na frente, o corpo da bomba um pouco mais estreito e a placa do elevador em cima
 * dele, que desce até a esteira.
 */
public final class BottlingMachineShapes {
    private BottlingMachineShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        if (pos.equals(new BlockPos(1, 0, 0))) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        if (pos.getY() == 0 || pos.equals(new BlockPos(2, 1, 0))) return Shapes.block();
        if (pos.getZ() == 1 && pos.getY() == 1) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.125, 1.0);
        if (pos.equals(new BlockPos(1, 1, 0))) return Shapes.box(0.0625, 0.0, 0.0625, 0.9375, 1.0, 0.9375);
        if (pos.equals(new BlockPos(1, 2, 0))) return Shapes.box(0.125, -1.0, 0.8125, 0.875, 0.25, 1.0);
        return Shapes.block();
    }
}
