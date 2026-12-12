package net.industrialnexus.steelworks.entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireCollisions;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.world.Raytracer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Cursor3D;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** O gancho pegando o fio ({@code SkylineHelper} do IE) e o fio que os olhos atravessam ({@code WireUtils}). */
public final class SkylineHelper {
    private static final double LN_0_98 = Math.log(0.98);

    private SkylineHelper() {}

    /**
     * Pendura {@code player} no fio, no ponto mais perto dos olhos, com a velocidade que ele trazia ao longo do fio. A
     * diferença entre a queda e a velocidade vertical do fio dói como queda, a 40%.
     */
    public static void spawnHook(LivingEntity player, Connection connection, InteractionHand hand, boolean limitSpeed, float slopeModifier) {
        if (player.level().isClientSide()) return;
        ConnectionPoint pointA = connection.endA();
        ConnectionPoint pointB = connection.endB();
        // mantido do IE: o deslocamento de cada ponta vai somado à outra (só pesa no ponto em que se pega o fio)
        Vec3 vStart = Vec3.atLowerCornerOf(pointA.pos()).add(connection.offsetB());
        Vec3 vEnd = Vec3.atLowerCornerOf(pointB.pos()).add(connection.offsetA());
        Vec3 pos = player.getEyePosition(0.0F);
        Vec3 across = vEnd.subtract(vStart);
        double linePos = coeffForMinDistance(pos, vStart, across);
        Connection.CatenaryData catenary = connection.catenary();
        Vec3 playerMovement = player.getDeltaMovement();
        double slopeAtPos = connection.slope(linePos, pointA);
        Vec3 extendedWire = catenary.vertical() ? new Vec3(0.0, catenary.horLength(), 0.0)
                : new Vec3(catenary.delta().x, slopeAtPos * catenary.horLength(), catenary.delta().z);
        extendedWire = extendedWire.normalize();
        double totalSpeed = playerMovement.dot(extendedWire);
        double horSpeed = totalSpeed / (Math.sqrt(1.0 + slopeAtPos * slopeAtPos) * slopeModifier);
        SkylineHook hook = new SkylineHook(player.level(), connection, pointA, linePos, hand, horSpeed, limitSpeed, slopeModifier);
        if (!hook.isValidPosition(hook.getX(), hook.getY(), hook.getZ(), player)) return;
        double vertSpeed = Math.sqrt(totalSpeed * totalSpeed - horSpeed * horSpeed);
        double speedDiff = player.getDeltaMovement().y - vertSpeed;
        if (speedDiff < 0.0) {
            player.causeFallDamage(fallDistanceFromSpeed(speedDiff), 0.4F, player.damageSources().fall());
            player.fallDistance = 0.0;
        }
        player.level().addFreshEntity(hook);
        SkyhookUserData data = SkyhookUserData.of(player);
        data.startRiding();
        data.hook = hook;
        player.startRiding(hook);
    }

    /** A altura de queda que dá esta velocidade vertical (negativa), pela queda do vanilla (0,08 e 0,98 por tique). */
    public static float fallDistanceFromSpeed(double v) {
        double fallTime = Math.log(v / 3.92 + 1.0) / LN_0_98;
        return -((float) (196.0 - 3.92 * fallTime - 194.04 * Math.pow(0.98, fallTime - 0.5)));
    }

    /** {@code getCoeffForMinDistance}: o parâmetro do ponto da reta mais perto de {@code point}. */
    public static double coeffForMinDistance(Vec3 point, Vec3 line, Vec3 across) {
        if (across.x == 0.0 && across.z == 0.0) return (point.y - line.y) / across.y;
        return point.subtract(line).dot(across) / across.lengthSqr();
    }

    /** {@code getConnectionMovedThrough}: o fio que os olhos cruzaram desde o tique passado (ou em que estão). */
    public static @Nullable Connection connectionMovedThrough(ServerLevel level, LivingEntity entity) {
        return raytraceWires(level, entity.getEyePosition(0.0F), entity.getEyePosition(1.0F), null);
    }

    /** {@code raytraceWires}: de todos os fios nas casas que a reta atravessa, o que passa mais perto do começo dela. */
    public static @Nullable Connection raytraceWires(ServerLevel level, Vec3 start, Vec3 end, @Nullable Connection ignored) {
        WireCollisions collisions = WireNetwork.get(level).collisions();
        Connection[] found = {null};
        double[] minDistSq = {Double.POSITIVE_INFINITY};
        Raytracer.rayTrace(start, end, level, pos -> {
            for (WireCollisions.Segment segment : collisions.at(pos)) {
                Connection connection = segment.connection();
                if (connection.equals(ignored)) continue;
                Vec3 startRelative = start.subtract(pos.getX(), pos.getY(), pos.getZ());
                Vec3 across = segment.to().subtract(segment.from());
                double t = Math.clamp(coeffForMinDistance(startRelative, segment.from(), across), 0.0, 1.0);
                Vec3 closest = segment.from().add(across.scale(t));
                double distSq = closest.distanceToSqr(startRelative);
                if (distSq < minDistSq[0]) {
                    found[0] = connection;
                    minDistSq[0] = distSq;
                }
            }
        });
        return found[0];
    }

    /**
     * As formas de bloco dentro da caixa ({@code getCollisionBoxes}): as do IE, que pulam as casas ignoradas, e, mantido
     * do IE, também as do vanilla, que não pulam nada.
     */
    public static List<VoxelShape> collisionBoxes(@Nullable Entity entity, AABB box, Level level, Collection<BlockPos> ignored) {
        List<VoxelShape> list = new ArrayList<>();
        blockCollisionBoxes(entity, box, list, level, ignored);
        level.getBlockCollisions(entity, box).forEach(list::add);
        return list;
    }

    private static void blockCollisionBoxes(@Nullable Entity entity, AABB box, List<VoxelShape> out, Level level, Collection<BlockPos> ignored) {
        int minX = Mth.floor(box.minX - 1.0E-7) - 1;
        int maxX = Mth.floor(box.maxX + 1.0E-7) + 1;
        int minY = Mth.floor(box.minY - 1.0E-7) - 1;
        int maxY = Mth.floor(box.maxY + 1.0E-7) + 1;
        int minZ = Mth.floor(box.minZ - 1.0E-7) - 1;
        int maxZ = Mth.floor(box.maxZ + 1.0E-7) + 1;
        CollisionContext context = entity == null ? CollisionContext.empty() : CollisionContext.of(entity);
        if (entity != null) {
            // a borda do mundo, se a criatura está bem rente a ela
            VoxelShape border = level.getWorldBorder().getCollisionShape();
            boolean veryOutside = Shapes.joinIsNotEmpty(border, Shapes.create(entity.getBoundingBox().deflate(1.0E-7)), BooleanOp.AND);
            boolean nearlyOutside = Shapes.joinIsNotEmpty(border, Shapes.create(entity.getBoundingBox().inflate(1.0E-7)), BooleanOp.AND);
            if (!veryOutside && nearlyOutside) out.add(border);
        }
        Cursor3D cursor = new Cursor3D(minX, minY, minZ, maxX, maxY, maxZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        VoxelShape search = Shapes.create(box);
        while (cursor.advance()) {
            int x = cursor.nextX();
            int y = cursor.nextY();
            int z = cursor.nextZ();
            int boundaries = cursor.getNextType();
            if (boundaries == 3) continue;
            BlockGetter chunk = level.getChunkForCollisions(x >> 4, z >> 4);
            if (chunk == null) continue;
            pos.set(x, y, z);
            BlockState state = chunk.getBlockState(pos);
            if ((boundaries != 1 || state.hasLargeCollisionShape()) && (boundaries != 2 || state.is(Blocks.MOVING_PISTON))
                    && !ignored.contains(pos)) {
                VoxelShape shape = state.getCollisionShape(level, pos, context).move(x, y, z);
                if (Shapes.joinIsNotEmpty(search, shape, BooleanOp.AND)) out.add(shape);
            }
        }
    }
}
