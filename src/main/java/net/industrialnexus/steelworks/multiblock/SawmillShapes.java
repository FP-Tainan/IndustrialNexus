package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/**
 * Formas das casas da serraria ({@code SawmillShapes} do IE), nas coordenadas do molde: lajes nos cantos, a caixa de
 * redstone de meia casa, o descascador estreito, o motor da frente e a fila de esteiras do meio de cima, rasa para as
 * toras andarem.
 */
public final class SawmillShapes {
    private static final Set<BlockPos> SLABS = Set.of(new BlockPos(0, 0, 0), new BlockPos(4, 0, 0), new BlockPos(4, 0, 2));

    private SawmillShapes() {}

    public static VoxelShape shape(BlockPos pos) {
        if (SLABS.contains(pos)) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        if (pos.equals(new BlockPos(0, 0, 2))) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(0.125, 0.5, 0.625, 0.25, 1.0, 0.875),
                    Shapes.box(0.75, 0.5, 0.625, 0.875, 1.0, 0.875));
        }
        if (pos.equals(new BlockPos(0, 1, 2))) return Shapes.box(0.0, 0.0, 0.5, 1.0, 1.0, 1.0);
        if (pos.equals(new BlockPos(1, 1, 1))) return Shapes.box(0.25, 0.0, 0.0, 0.875, 1.0, 1.0);
        if (pos.equals(new BlockPos(1, 1, 2))) {
            return Shapes.or(Shapes.box(0.25, 0.0, 0.0, 0.875, 1.0, 0.125), Shapes.box(0.25, 0.0, 0.125, 0.875, 0.875, 0.75),
                    Shapes.box(0.1875, 0.0, 0.0, 0.9375, 0.125, 0.8125));
        }
        if (pos.equals(new BlockPos(1, 0, 2))) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(0.1875, 0.5, 0.0, 0.9375, 1.0, 0.8125),
                    Shapes.box(0.9375, 0.5, 0.25, 1.0, 0.875, 0.625));
        }
        if (pos.equals(new BlockPos(2, 0, 2))) {
            return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(0.0, 0.5, 0.25, 1.0, 0.875, 0.625));
        }
        return pos.getY() == 1 && pos.getZ() == 1 ? Shapes.box(0.0, 0.0, 0.0, 1.0, 0.125, 1.0) : Shapes.block();
    }
}
