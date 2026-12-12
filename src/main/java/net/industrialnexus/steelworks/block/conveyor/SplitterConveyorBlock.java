package net.industrialnexus.steelworks.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Esteira divisora ({@code SplitConveyor} do IE): o que chega por trás bate na cunha e sai por um lado, alternando
 * esquerda e direita a cada um. Se do outro lado há uma esteira entrando na divisora, não alterna: tudo vai para o lado
 * livre. Não tem paredes nem rampa, e o martelo não a muda.
 *
 * <p>O lado escolhido para cada um fica guardado com ele até chegar perto da saída (no IE, nos dados do bicho, com a
 * posição da esteira no nome da chave); aqui fica num mapa fraco, que não sobrevive a recarregar o mundo.
 */
public class SplitterConveyorBlock extends ConveyorBlock implements EntityBlock {
    private static final Map<Entity, Map<BlockPos, Direction>> REDIRECT = Collections.synchronizedMap(new WeakHashMap<>());

    public SplitterConveyorBlock(Properties properties) {
        super(Kind.SPLITTER, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SplitterConveyorBlockEntity(pos, state);
    }

    private static @Nullable Direction redirect(Entity entity, BlockPos pos) {
        Map<BlockPos, Direction> byPos = REDIRECT.get(entity);
        return byPos == null ? null : byPos.get(pos);
    }

    private static void forget(Entity entity, BlockPos pos) {
        Map<BlockPos, Direction> byPos = REDIRECT.get(entity);
        if (byPos != null) byPos.remove(pos);
    }

    /** {@code getOutputFace}: esquerda é o anti-horário da frente. */
    private static Direction outputFace(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        boolean left = !(level.getBlockEntity(pos) instanceof SplitterConveyorBlockEntity splitter) || splitter.nextOutputLeft();
        return left ? facing.getCounterClockWise() : facing.getClockWise();
    }

    /** O lado de quem chega é escolhido na primeira batida; perto da saída, esquecido. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        coverDelay(state, entity);
        Direction redirect = null;
        if (entity.isAlive()) {
            redirect = redirect(entity, pos);
            if (redirect == null) {
                redirect = outputFace(level, pos, state);
                REDIRECT.computeIfAbsent(entity, e -> new HashMap<>()).put(pos.immutable(), redirect);
                BlockPos other = pos.relative(redirect.getOpposite());
                if (level.isLoaded(other)) {
                    BlockState there = level.getBlockState(other);
                    boolean feedsIn = there.getBlock() instanceof ConveyorBlock && there.getValue(FACING) == redirect;
                    if (!feedsIn && level.getBlockEntity(pos) instanceof SplitterConveyorBlockEntity splitter) splitter.toggle();
                }
            }
        }
        if (entity.isAlive() && !(entity instanceof Player player && (player.isShiftKeyDown() || player.getAbilities().flying))) {
            flatCollision(state, level, pos, entity);
        }
        if (redirect != null) {
            BlockPos next = pos.relative(redirect);
            double distNext = Math.abs(redirect.getAxis() == Direction.Axis.Z ? next.getZ() + 0.5 - entity.getZ() : next.getX() + 0.5 - entity.getX());
            if (distNext < 0.4) forget(entity, pos);
        }
    }

    /** {@code SplitConveyor.getDirection}: perto da cunha, o empurrão vira para o lado escolhido. */
    @Override
    protected Vec3 direction(BlockState state, BlockPos pos, Entity entity, boolean outputBlocked) {
        Vec3 vec = super.direction(state, pos, entity, outputBlocked);
        Direction redirect = redirect(entity, pos);
        if (redirect == null) return vec;
        Direction facing = state.getValue(FACING);
        BlockPos wall = pos.relative(facing);
        double distNext = Math.abs(facing.getAxis() == Direction.Axis.Z ? wall.getZ() + 0.5 - entity.getZ() : wall.getX() + 0.5 - entity.getX());
        if (distNext < 1.33) {
            double sideMove = Math.pow(1.0 + distNext, 0.1) * 0.2;
            if (distNext < 0.8) {
                vec = new Vec3(facing.getAxis() == Direction.Axis.X ? 0.0 : vec.x, vec.y, facing.getAxis() == Direction.Axis.Z ? 0.0 : vec.z);
            }
            vec = vec.add(redirect.getStepX() * sideMove, 0.0, redirect.getStepZ() * sideMove);
        }
        return vec;
    }

    /** {@code SplitConveyor.isOutputBlocked}: entupida se a esteira de qualquer um dos lados estiver. */
    @Override
    protected boolean isOutputBlocked(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        for (Direction side : new Direction[]{facing.getCounterClockWise(), facing.getClockWise()}) {
            BlockPos at = pos.relative(side);
            if (level.isLoaded(at) && level.getBlockState(at).getBlock() instanceof ConveyorBlock && isBlocked(level, at)) return true;
        }
        return false;
    }

    /** {@code SplitConveyor.handleInsertion}: põe no inventário do lado escolhido, se ali não houver esteira. */
    @Override
    protected void handleInsertion(BlockState state, Level level, BlockPos pos, ItemEntity item, double distX, double distZ) {
        Direction redirect = redirect(item, pos);
        if (redirect == null) return;
        BlockPos next = pos.relative(redirect);
        double distNext = Math.abs(redirect.getAxis() == Direction.Axis.Z ? next.getZ() + 0.5 - item.getZ() : next.getX() + 0.5 - item.getX());
        if (distNext < 0.7 && level.getBlockEntity(next) != null && !(level.getBlockState(next).getBlock() instanceof ConveyorBlock)) {
            insertEntity(level, next, redirect.getOpposite(), item);
        }
    }
}
