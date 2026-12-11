package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formas das casas do observador ressonante ({@code ChunkLoaderShapes} do IE), nas coordenadas do molde: o chão de
 * concreto inteiro; acima, a caixa de dentro recuada meio bloco nas bordas, com os postes dos cantos, as travessas das
 * camadas 2 e 4 e, embaixo, o painel e as tomadas.
 */
public final class ResonanzObserverShapes {
    private ResonanzObserverShapes() {
    }

    public static VoxelShape shape(BlockPos pos) {
        if (pos.getY() == 0) return Shapes.block();
        VoxelShape base = Shapes.box(pos.getX() == 0 ? 0.5 : 0.0, 0.0, pos.getZ() == 0 ? 0.5 : 0.0,
                pos.getX() == 2 ? 0.5 : 1.0, pos.getY() == 4 ? 0.5 : 1.0, pos.getZ() == 2 ? 0.5 : 1.0);
        boolean corner = pos.getX() != 1 && pos.getZ() != 1;
        if (pos.getY() == 1 && !corner) {
            if (pos.getX() == 0 || pos.getZ() == 2) return Shapes.block();
            if (pos.getZ() == 0) return Shapes.or(base, Shapes.box(0.0, 0.6875, 0.25, 1.0, 1.0, 0.5));
            return pos.getX() == 2 ? Shapes.or(base, Shapes.box(0.5, 0.25, 0.25, 1.0, 0.75, 0.75)) : base;
        }
        VoxelShape post = Shapes.empty(), frameX = Shapes.empty(), frameZ = Shapes.empty();
        double width = pos.getY() == 1 ? 0.25 : 0.375;
        if (corner) {
            post = Shapes.box(pos.getX() == 2 ? 1.0 - width : 0.0, 0.0, pos.getZ() == 2 ? 1.0 - width : 0.0,
                    pos.getX() == 0 ? width : 1.0, 1.0, pos.getZ() == 0 ? width : 1.0);
        }
        if ((pos.getY() == 2 || pos.getY() == 4) && pos.getX() != 1) {
            frameX = Shapes.box(pos.getX() == 2 ? 1.0 - width : 0.0, pos.getY() == 4 ? 1.0 - width : 0.0, 0.0,
                    pos.getX() == 0 ? width : 1.0, pos.getY() == 2 ? width : 1.0, 1.0);
        }
        if ((pos.getY() == 2 || pos.getY() == 4) && pos.getZ() != 1) {
            frameZ = Shapes.box(0.0, pos.getY() == 4 ? 1.0 - width : 0.0, pos.getZ() == 2 ? 1.0 - width : 0.0,
                    1.0, pos.getY() == 2 ? width : 1.0, pos.getZ() == 0 ? width : 1.0);
        }
        return Shapes.or(base, post, frameX, frameZ);
    }
}
