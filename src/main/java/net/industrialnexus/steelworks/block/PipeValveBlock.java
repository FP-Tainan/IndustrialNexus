package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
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

import java.util.EnumMap;
import java.util.Map;

/**
 * Válvula de cano ({@code PipeValveBlock} e {@code PipeValveBlockEntity} do IE): um pedaço de cano que só deixa o fluido
 * correr num sentido, o da seta — entra por trás e sai pela frente — e fecha com sinal de redstone. Os lados encostam em
 * alavancas e conectores, e a válvula mostra a peça de ligação do lado em que há uma fonte de sinal.
 *
 * <p>Sem entidade de bloco: não guarda nada. Para a rede de canos é uma saída que aceita fluido sob pressão
 * ({@code canOutputPressurized}), como a bomba com energia; a pressão que o fluido traz passa adiante.
 */
public class PipeValveBlock extends Block implements SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final Map<Direction, BooleanProperty> CONNECTORS = new EnumMap<>(Map.of(
            Direction.UP, BlockStateProperties.UP, Direction.DOWN, BlockStateProperties.DOWN,
            Direction.NORTH, BlockStateProperties.NORTH, Direction.SOUTH, BlockStateProperties.SOUTH,
            Direction.WEST, BlockStateProperties.WEST, Direction.EAST, BlockStateProperties.EAST));
    private static final VoxelShape SHAPE_X = Shapes.or(Shapes.box(0.0, 0.125, 0.125, 0.125, 0.875, 0.875),
            Shapes.box(0.125, 0.25, 0.25, 0.3125, 0.75, 0.75), Shapes.box(0.3125, 0.1875, 0.1875, 0.6875, 0.8125, 0.8125),
            Shapes.box(0.6875, 0.25, 0.25, 0.875, 0.75, 0.75), Shapes.box(0.875, 0.125, 0.125, 1.0, 0.875, 0.875));
    private static final VoxelShape SHAPE_Y = Shapes.or(Shapes.box(0.125, 0.0, 0.125, 0.875, 0.125, 0.875),
            Shapes.box(0.25, 0.125, 0.25, 0.75, 0.3125, 0.75), Shapes.box(0.1875, 0.3125, 0.1875, 0.8125, 0.6875, 0.8125),
            Shapes.box(0.25, 0.6875, 0.25, 0.75, 0.875, 0.75), Shapes.box(0.125, 0.875, 0.125, 0.875, 1.0, 0.875));
    private static final VoxelShape SHAPE_Z = Shapes.or(Shapes.box(0.125, 0.125, 0.0, 0.875, 0.875, 0.125),
            Shapes.box(0.25, 0.25, 0.125, 0.75, 0.75, 0.3125), Shapes.box(0.1875, 0.1875, 0.3125, 0.8125, 0.8125, 0.6875),
            Shapes.box(0.25, 0.25, 0.6875, 0.75, 0.75, 0.875), Shapes.box(0.125, 0.125, 0.875, 0.875, 0.875, 1.0));

    public PipeValveBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false);
        for (BooleanProperty connector : CONNECTORS.values()) state = state.setValue(connector, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
        for (BooleanProperty connector : CONNECTORS.values()) builder.add(connector);
    }

    /** {@code SIDE_CLICKED_INVERTED}: a seta aponta para dentro da face clicada. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING).getAxis()) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    /** Alavancas e tochas se prendem nela como num bloco inteiro ({@code getBlockSupportShape}). */
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    /**
     * {@code neighborChanged}: um vizinho fora do eixo do cano mudou — a peça de ligação daquele lado aparece se ele é
     * uma fonte de sinal.
     */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        Direction.Axis axis = state.getValue(FACING).getAxis();
        BlockState next = state;
        for (Map.Entry<Direction, BooleanProperty> connector : CONNECTORS.entrySet()) {
            if (connector.getKey().getAxis() == axis) continue;
            next = next.setValue(connector.getValue(), level.getBlockState(pos.relative(connector.getKey())).isSignalSource());
        }
        if (next != state) level.setBlock(pos, next, Block.UPDATE_ALL);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return state;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState rotated = state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        for (Map.Entry<Direction, BooleanProperty> connector : CONNECTORS.entrySet()) {
            rotated = rotated.setValue(CONNECTORS.get(rotation.rotate(connector.getKey())), state.getValue(connector.getValue()));
        }
        return rotated;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        for (Map.Entry<Direction, BooleanProperty> connector : CONNECTORS.entrySet()) {
            mirrored = mirrored.setValue(CONNECTORS.get(mirror.mirror(connector.getKey())), state.getValue(connector.getValue()));
        }
        return mirrored;
    }

    /**
     * {@code SidedFluidHandler}: por trás só entra, e o que entra vai direto ao que está na frente; pela frente só sai, e
     * o que sai vem do que está atrás. Com sinal de redstone, nada passa. Nos outros lados não há cano.
     */
    public static @Nullable Storage<FluidVariant> storage(Level level, BlockPos pos, BlockState state, @Nullable Direction side) {
        Direction facing = state.getValue(FACING);
        if (side == facing.getOpposite()) return new Passage(level, pos, facing, true);
        if (side == facing) return new Passage(level, pos, facing.getOpposite(), false);
        return null;
    }

    /** Uma passagem da válvula: o tanque do outro lado, só para pôr ({@code fill}) ou só para tirar ({@code drain}). */
    private static final class Passage extends FilteringStorage<FluidVariant> {
        /** {@code inUse}: a rede que dá a volta e cai de novo na mesma válvula não entra em laço. */
        private static final ThreadLocal<java.util.Set<BlockPos>> IN_USE = ThreadLocal.withInitial(java.util.HashSet::new);
        private final Level level;
        private final BlockPos pos;
        private final boolean fill;

        Passage(Level level, BlockPos pos, Direction toward, boolean fill) {
            super(() -> {
                Storage<FluidVariant> found = FluidStorage.SIDED.find(level, pos.relative(toward), toward.getOpposite());
                return found != null ? found : Storage.empty();
            });
            this.level = level;
            this.pos = pos;
            this.fill = fill;
        }

        private boolean open() {
            return !this.level.hasNeighborSignal(this.pos);
        }

        private boolean busy() {
            return IN_USE.get().contains(this.pos);
        }

        @Override
        protected boolean canInsert(FluidVariant resource) {
            return this.fill && open();
        }

        @Override
        protected boolean canExtract(FluidVariant resource) {
            return !this.fill && open();
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!canInsert(resource) || busy()) return 0;
            IN_USE.get().add(this.pos);
            try {
                return super.insert(resource, maxAmount, transaction);
            } finally {
                IN_USE.get().remove(this.pos);
            }
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!canExtract(resource) || busy()) return 0;
            IN_USE.get().add(this.pos);
            try {
                return super.extract(resource, maxAmount, transaction);
            } finally {
                IN_USE.get().remove(this.pos);
            }
        }
    }
}
