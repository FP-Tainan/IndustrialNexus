package net.industrialnexus.steelworks.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formas das casas da torre de rádio ({@code RadioTowerShapes} do IE), nas coordenadas do molde: a base cheia com a
 * caixa da frente rebaixada atrás das tomadas, a coluna afinando 5% por andar nas bordas, a cabine com as lajes
 * inclinadas nas beiradas, e o mastro afinando também.
 */
public final class RadioTowerShapes {
    private RadioTowerShapes() {
    }

    public static VoxelShape shape(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (y < 2) {
            if (z <= 3 || z == 5 || (z == 4 && y == 0)) return Shapes.block();
            if (x == 2) return Shapes.box(0.0, 0.0, 0.0, 1.0, 0.625, 1.0);
            if (x == 1) return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(0.375, 0.5, 0.3125, 1.0, 0.625, 1.0));
            if (x == 3) return Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), Shapes.box(0.0, 0.5, 0.3125, 0.625, 0.625, 1.0));
            return Shapes.empty();
        }
        if (y < 10) {
            double indent = (y - 2) * 0.05;
            return Shapes.box(x == 1 ? indent : 0.0, 0.0, z == 1 ? indent : 0.0, x == 3 ? 1.0 - indent : 1.0, 1.0, z == 3 ? 1.0 - indent : 1.0);
        }
        if (y < 15) {
            Direction side = z == 0 ? Direction.NORTH : z == 4 ? Direction.SOUTH : x == 0 ? Direction.WEST : Direction.EAST;
            if (x >= 1 && x <= 3 && z >= 1 && z <= 3) return Shapes.block();
            if (y == 14) {
                return Shapes.or(Shapes.create(transform(new AABB(0.0, 0.0, 0.0, 1.0, 0.3125, 0.5), side)),
                        Shapes.create(transform(new AABB(0.0, 0.0, 0.5, 1.0, 0.6875, 1.0), side)));
            }
            if (y == 10) {
                return Shapes.or(Shapes.create(transform(new AABB(0.0, 0.6875, 0.0, 1.0, 1.0, 0.5), side)),
                        Shapes.create(transform(new AABB(0.0, 0.3125, 0.5, 1.0, 1.0, 1.0), side)));
            }
            if ((x == 0 || x == 4) && z >= 1 && z <= 3) return Shapes.block();
            if (x < 1 || x > 3 || z != 0 && z != 4) {
                VoxelShape zBox = z == 0 ? Shapes.box(0.0, 0.0, 0.5, 1.0, 1.0, 1.0) : Shapes.box(0.0, 0.0, 0.0, 1.0, 1.0, 0.5);
                VoxelShape xBox = x == 0 ? Shapes.box(0.5, 0.0, 0.0, 1.0, 1.0, 1.0) : Shapes.box(0.0, 0.0, 0.0, 0.5, 1.0, 1.0);
                return Shapes.or(zBox, xBox);
            }
            return Shapes.block();
        }
        if (x == 2 && z == 2) {
            double indent = (y - 15) * 0.05;
            return Shapes.box(indent, 0.0, indent, 1.0 - indent, 1.0, 1.0 - indent);
        }
        return Shapes.empty();
    }

    /** {@code ShapeUtils.transformAABB}: a caixa desenhada para o norte, girada no centro do bloco para {@code facing}. */
    private static AABB transform(AABB box, Direction facing) {
        Vec3 min = rotate(new Vec3(box.minX - 0.5, box.minY - 0.5, box.minZ - 0.5), facing);
        Vec3 max = rotate(new Vec3(box.maxX - 0.5, box.maxY - 0.5, box.maxZ - 0.5), facing);
        return new AABB(min.x + 0.5, min.y + 0.5, min.z + 0.5, max.x + 0.5, max.y + 0.5, max.z + 0.5);
    }

    private static Vec3 rotate(Vec3 in, Direction to) {
        return switch (to) {
            case SOUTH -> new Vec3(-in.x, in.y, -in.z);
            case EAST -> new Vec3(-in.z, in.y, in.x);
            case WEST -> new Vec3(in.z, in.y, -in.x);
            default -> in;
        };
    }
}
