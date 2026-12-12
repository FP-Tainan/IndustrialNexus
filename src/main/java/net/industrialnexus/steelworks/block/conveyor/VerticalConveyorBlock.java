package net.industrialnexus.steelworks.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Esteira vertical ({@code VerticalConveyor} do IE): a correia fica de pé na face da frente e sobe o que encosta nela;
 * em cima, põe os itens no inventário de cima ou os passa para a esteira adiante. Quando outra esteira entra por um
 * lado que não a frente, aparece embaixo um pedaço de esteira deitada (com as paredes de sempre) que leva até a
 * correia. Longe da correia, empurra como a esteira deitada.
 */
public class VerticalConveyorBlock extends ConveyorBlock {
    /** {@code renderBottomBelt}: o pedaço de esteira deitada embaixo. */
    public static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");
    /** {@code SHAPES}: a correia de pé, 2 pixels de espessura, na face da frente. */
    private static final Map<Direction, VoxelShape> WALL = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(0, 0, 0, 16, 16, 2),
            Direction.SOUTH, Block.box(0, 0, 14, 16, 16, 16),
            Direction.WEST, Block.box(0, 0, 0, 2, 16, 16),
            Direction.EAST, Block.box(14, 0, 0, 16, 16, 16)));

    public VerticalConveyorBlock(Properties properties) {
        super(Kind.VERTICAL, properties);
        registerDefaultState(defaultBlockState().setValue(BOTTOM, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BOTTOM);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        return coverFromItem(refresh(state, context.getLevel(), context.getClickedPos()), context);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return refresh(state, level, pos);
    }

    /** Posta por estrutura ou comando, sem passar pela colocação: o pedaço de baixo se acerta na hora. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide()) return;
        BlockState refreshed = refresh(state, level, pos);
        if (refreshed != state) level.setBlock(pos, refreshed, Block.UPDATE_CLIENTS);
    }

    /** O pedaço de baixo e as paredes dele, lidos dos vizinhos (no IE, a cada desenho). */
    @Override
    public BlockState refresh(BlockState state, LevelReader level, BlockPos pos) {
        return withWalls(state.setValue(BOTTOM, renderBottomBelt(level, pos, state.getValue(FACING))), level, pos);
    }

    /**
     * Uma esteira mudou: as verticais um acima dela, nos quatro lados, podem ganhar ou perder o pedaço de baixo (a rampa
     * que sobe para dentro delas conta).
     */
    static void refreshAbove(Level level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos at = pos.above().relative(side);
            BlockState there = level.getBlockState(at);
            if (there.getBlock() instanceof VerticalConveyorBlock vertical) {
                BlockState refreshed = vertical.refresh(there, level, at);
                if (refreshed != there) level.setBlock(at, refreshed, Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * {@code renderBottomBelt}: não, se embaixo há uma esteira que sobe para dentro desta; sim, se outra entra por um
     * lado que não a frente.
     */
    public static boolean renderBottomBelt(BlockGetter level, BlockPos pos, Direction facing) {
        BlockState below = level.getBlockState(pos.below());
        if (below.getBlock() instanceof ConveyorBlock && transportDirections(below).contains(Direction.UP)) return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side != facing && isInwardConveyor(level, pos, side)) return true;
        }
        return false;
    }

    /** {@code VerticalConveyor.isInwardConveyor}: do lado {@code side} entra uma esteira, no nível ou subindo de um abaixo. */
    public static boolean isInwardConveyor(BlockGetter level, BlockPos pos, Direction side) {
        BlockState next = level.getBlockState(pos.relative(side));
        if (next.getBlock() instanceof ConveyorBlock && transportDirections(next).contains(side.getOpposite())) return true;
        BlockState below = level.getBlockState(pos.below().relative(side));
        if (!(below.getBlock() instanceof ConveyorBlock)) return false;
        int b = 0;
        for (Direction out : transportDirections(below)) {
            if (out == side.getOpposite() || out == Direction.UP) b++;
            if (b == 2) return true;
        }
        return false;
    }

    // --- formas: a seleção é a colisão ---

    /** Coberta: a correia, os lados e as costas da tampa ({@code COVERED_SHAPES}); as costas abrem por cima se entra esteira por trás. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(COVERED)) {
            Direction facing = state.getValue(FACING);
            return ConveyorCovers.vertical(facing, state.getValue(BOTTOM), state.getValue(WALL_LEFT), state.getValue(WALL_RIGHT),
                    wall(level, pos, facing.getOpposite()));
        }
        VoxelShape wall = WALL.get(state.getValue(FACING));
        return state.getValue(BOTTOM) ? Shapes.or(wall, FLAT) : wall;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    // --- o transporte ---

    /** Quanto o centro de quem está em cima fica da face da frente ({@code distToWall}). */
    private static double distToWall(BlockPos pos, Direction facing, Entity entity) {
        BlockPos wall = pos.relative(facing);
        return Math.abs(facing.getAxis() == Direction.Axis.Z ? wall.getZ() + 0.5 - entity.getZ() : wall.getX() + 0.5 - entity.getX());
    }

    /** {@code getNextConveyorCandidates}: a de cima e a adiante dela. */
    @Override
    protected boolean isOutputBlocked(Level level, BlockPos pos, BlockState state) {
        BlockPos up = pos.above();
        for (BlockPos candidate : List.of(up, up.relative(state.getValue(FACING)))) {
            if (!level.isLoaded(candidate)) return true;
            if (level.getBlockState(candidate).getBlock() instanceof ConveyorBlock) return isBlocked(level, candidate);
        }
        return false;
    }

    /** {@code VerticalConveyor.onEntityCollision}: longe da correia, como a deitada; perto, sobe. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        coverDelay(state, entity);
        if (!entity.isAlive()) return;
        if (entity instanceof Player player && player.isShiftKeyDown()) return;
        Direction facing = state.getValue(FACING);
        if (distToWall(pos, facing, entity) > 0.625 + entity.getBbWidth()) {
            if (entity instanceof Player player && player.getAbilities().flying) return;
            flatCollision(state, level, pos, entity);
            return;
        }
        boolean outputBlocked = isOutputBlocked(level, pos, state);
        boolean contact = Math.abs(pos.getY() + 1.5 - entity.getY()) < 0.9;
        entity.setOnGround(false);
        if (entity.fallDistance < 3.0) entity.resetFallDistance();
        else entity.fallDistance *= 0.9;
        Vec3 push = lift(level, pos, facing, entity, contact);
        boolean handledBefore = markHandled(entity, level.getGameTime());
        if (outputBlocked && entity.getY() >= pos.getY() + 0.25) {
            double my = entity.getY() < entity.yOld ? entity.yOld - entity.getY() : entity.getDeltaMovement().y;
            push = handledBefore ? new Vec3(push.x, my, push.z) : new Vec3(0.0, my, 0.0);
        }
        entity.setDeltaMovement(push);
        if (entity instanceof ItemEntity item) {
            if (!contact) {
                if (item.getAge() > ITEM_LIFESPAN - 1200) ((net.industrialnexus.nexus.mixin.ItemEntityAccessor) item).industrialnexus$setAge(ITEM_LIFESPAN - 1200);
            } else if (!level.isClientSide()) {
                BlockPos output = pos.above();
                if (!(level.getBlockState(output).getBlock() instanceof ConveyorBlock)) insertEntity(level, output, Direction.DOWN, item);
            }
        }
    }

    /**
     * {@code getDirection} junto da correia: sobe a 0,15 (0,115 para itens), freando a queda; o que não é jogador encosta
     * na correia e vai para o meio; no topo, sem esteira em cima, o empurrão para cima é 2,25 vezes maior.
     */
    private static Vec3 lift(Level level, BlockPos pos, Direction facing, Entity entity, boolean contact) {
        double base = entity instanceof LivingEntity ? 1.5 : 1.15;
        double vX = entity.getDeltaMovement().x;
        double vY = 0.1 * base;
        double vZ = entity.getDeltaMovement().z;
        if (entity.getDeltaMovement().y < 0.0) vY += entity.getDeltaMovement().y * 0.9;
        if (!(entity instanceof Player)) {
            vX = 0.05 * facing.getStepX();
            vZ = 0.05 * facing.getStepZ();
            if (facing.getAxis() == Direction.Axis.X) {
                if (entity.getZ() > pos.getZ() + 0.65) vZ = -0.1 * base;
                else if (entity.getZ() < pos.getZ() + 0.35) vZ = 0.1 * base;
            } else {
                if (entity.getX() > pos.getX() + 0.65) vX = -0.1 * base;
                else if (entity.getX() < pos.getX() + 0.35) vX = 0.1 * base;
            }
        }
        if (contact && !(level.getBlockState(pos.above()).getBlock() instanceof ConveyorBlock)) vY *= 2.25;
        return new Vec3(vX, vY, vZ);
    }
}
