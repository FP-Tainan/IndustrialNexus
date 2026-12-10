package net.industrialnexus.steelworks.wire;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * As contas de giro do disjuntor ({@code Matrix4(facing)} e o giro de {@code rotation} quartos de volta em z do IE).
 * As coordenadas de partida são as do IE: a parede onde o disjuntor prende fica em z = 0 (frente ao norte). O giro em
 * z é em volta do centro da face, e a direção leva o norte para o lado do apoio.
 */
public final class BreakerGeometry {
    private BreakerGeometry() {}

    /** {@code new Matrix4(facing).translate(.5, .5, 0).rotate(π/2 · rotation, z).translate(-.5, -.5, 0)} aplicada em {@code p}. */
    public static Vec3 toWorld(Direction facing, int rotation, Vec3 p) {
        return facing(facing, rotateZ(p, Math.PI / 2.0 * rotation), 1.0);
    }

    /** A volta ({@code getTargetedPoint}): tira a direção e depois o giro. */
    public static Vec3 toLocal(Direction facing, int rotation, Vec3 p) {
        return rotateZ(facing(facing, p, -1.0), -Math.PI / 2.0 * rotation);
    }

    /** A caixa {@code from}–{@code to} girada como o disjuntor ({@code CachedVoxelShapes} do IE). */
    public static AABB box(Direction facing, int rotation, Vec3 from, Vec3 to) {
        return new AABB(toWorld(facing, rotation, from), toWorld(facing, rotation, to));
    }

    private static Vec3 rotateZ(Vec3 p, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        double x = p.x - 0.5, y = p.y - 0.5;
        return new Vec3(round(x * c - y * s + 0.5), round(x * s + y * c + 0.5), p.z);
    }

    /** {@code setFacingMat}: gira em volta do centro do bloco; {@code factor} −1 dá a inversa. */
    private static Vec3 facing(Direction facing, Vec3 p, double factor) {
        double x = p.x - 0.5, y = p.y - 0.5, z = p.z - 0.5;
        double angle;
        switch (facing) {
            case UP, DOWN -> {
                angle = (facing == Direction.UP ? 1.0 : -1.0) * factor * Math.PI / 2.0;
                double c = Math.cos(angle), s = Math.sin(angle);
                double ny = y * c - z * s, nz = y * s + z * c;
                y = ny;
                z = nz;
            }
            case SOUTH, EAST, WEST -> {
                angle = factor * switch (facing) {
                    case SOUTH -> Math.PI;
                    case EAST -> -Math.PI / 2.0;
                    default -> Math.PI / 2.0;
                };
                double c = Math.cos(angle), s = Math.sin(angle);
                double nx = x * c + z * s, nz = -x * s + z * c;
                x = nx;
                z = nz;
            }
            default -> {
            }
        }
        return new Vec3(round(x + 0.5), round(y + 0.5), round(z + 0.5));
    }

    /** Tira o resto de ponto flutuante dos senos e cossenos de ângulos retos. */
    private static double round(double value) {
        return Math.round(value * 1.0E9) / 1.0E9;
    }
}
