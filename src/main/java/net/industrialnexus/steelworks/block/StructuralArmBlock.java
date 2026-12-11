package net.industrialnexus.steelworks.block;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.industrialnexus.steelworks.block.entity.StructuralArmBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Braço estrutural ({@code StructuralArmBlock} do IE): uma rampa de andaime que sobe para a frente de quem a põe. Postos
 * em fila, virados para o mesmo lado, os braços viram uma rampa só, que sobe um bloco no comprimento todo; cada um sabe
 * o seu lugar na rampa ({@link StructuralArmBlockEntity}). Clicando embaixo de um bloco, ou na metade de cima de um
 * lado, a rampa fica pendurada no teto. Aço não se junta com alumínio, nem a do chão com a do teto.
 */
public class StructuralArmBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** No teto. No IE fica no bloco-entidade ({@code onCeiling}); aqui é estado, que já se sabe ao pôr. */
    public static final BooleanProperty CEILING = BooleanProperty.create("ceiling");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private record ShapeKey(int position, int length, boolean ceiling, Direction facing) {
    }

    private static final Map<ShapeKey, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public StructuralArmBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CEILING, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CEILING, WATERLOGGED);
    }

    /** Para onde se olha ({@code HORIZONTAL}); no teto clicando embaixo, ou num lado acima do meio ({@code getFacingForPlacement}). */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        double y = context.getClickLocation().y - context.getClickedPos().getY();
        boolean ceiling = side == Direction.DOWN || side != Direction.UP && y > 0.5;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection()).setValue(CEILING, ceiling)
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    /** A forma em degrau do IE ({@code getBounds}): embaixo até o meio do pedaço da rampa, e a outra metade só na frente. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int position = 0, length = 1;
        if (level.getBlockEntity(pos) instanceof StructuralArmBlockEntity arm) {
            position = arm.position();
            length = arm.length();
        }
        return shape(position, length, state.getValue(CEILING), state.getValue(FACING));
    }

    public static VoxelShape shape(int position, int length, boolean ceiling, Direction facing) {
        return SHAPES.computeIfAbsent(new ShapeKey(position, length, ceiling, facing), StructuralArmBlock::makeShape);
    }

    private static VoxelShape makeShape(ShapeKey key) {
        double lower = (key.position() + 0.5) / key.length();
        double upper = (key.position() + 1.0) / key.length();
        if (!key.ceiling()) return Shapes.or(box(key.facing(), 0, 0, 0, 1, lower, 1), box(key.facing(), 0, lower, 0, 1, upper, 0.5));
        return Shapes.or(box(key.facing(), 0, 1 - lower, 0, 1, 1, 1), box(key.facing(), 0, 1 - upper, 0, 1, 1 - lower, 0.5));
    }

    /** Uma caixa desenhada virada para o norte, girada para {@code facing} em volta do centro do bloco. */
    private static VoxelShape box(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        return switch (facing) {
            case SOUTH -> Shapes.box(1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0);
            case EAST -> Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1);
            case WEST -> Shapes.box(z0, y0, 1 - x1, z1, y1, 1 - x0);
            default -> Shapes.box(x0, y0, z0, x1, y1, z1);
        };
    }

    /** {@code onNeighborBlockChange}: a 26.4 não diz qual vizinho mudou, então a frente e as costas olham os dois. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof StructuralArmBlockEntity arm) arm.neighborsChanged();
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StructuralArmBlockEntity(pos, state);
    }
}
