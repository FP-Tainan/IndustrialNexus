package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formas das casas da escavadeira ({@code ExcavatorShapes} do IE), nas coordenadas do molde: as três tomadas do lado
 * com o pino para fora, os andaimes de baixo recuados até o meio, os braços de cima que seguram a roda e as chapas
 * finas do topo. O IE repete umas condições depois de já tê-las atendido; só as que chegam a valer ficam aqui.
 */
public final class ExcavatorShapes {
    private ExcavatorShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (x == 2 && z == 4) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 0.5, 1.0, 1.0), Shapes.box(0.5, 0.25, 0.25, 1.0, 0.75, 0.75));
        }
        if (z < 3 && y == 0 && x == 0) {
            VoxelShape shape = Shapes.box(0.5, 0.0, 0.0, 1.0, 1.0, 1.0);
            if (z == 2) return Shapes.or(shape, Shapes.box(0.0, 0.5, 0.0, 0.5, 1.0, 0.5));
            return z == 1 ? Shapes.or(shape, Shapes.box(0.0, 0.5, 0.0, 0.5, 1.0, 1.0))
                    : Shapes.or(shape, Shapes.box(0.0, 0.5, 0.5, 0.5, 1.0, 1.0));
        }
        if (x == 2 && y == 2 && z == 2) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.375, 1.0, 1.0, 0.5), Shapes.box(0.875, 0.0, 0.0, 1.0, 1.0, 0.375));
        }
        if (x == 2 && y == 2 && z == 0) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.5, 1.0, 1.0, 0.625), Shapes.box(0.875, 0.0, 0.625, 1.0, 1.0, 1.0));
        }
        if (x == 0 && y == 2 && z == 2) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 0.5);
        if (x == 0 && y == 2 && z == 1) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        if (x == 0 && y == 2 && z == 0) return Shapes.box(0.0, 0.0, 0.5, 1.0, 0.5, 1.0);
        if (x == 2 && y == 2 && z == 1) return Shapes.box(0.875, 0.0, 0.0, 1.0, 1.0, 1.0);
        return z < 3 && y == 0 && x == 2 ? Shapes.box(0.0, 0.0, 0.0, 0.5, 1.0, 1.0) : Shapes.block();
    }
}
