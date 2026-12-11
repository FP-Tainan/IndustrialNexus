package net.industrialnexus.steelworks.block;

import java.util.EnumMap;
import java.util.Map;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.CurrentTransformerBlockEntity;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Transformador de corrente ({@code EnergyMeterBlock} do IE): dois blocos de altura, a base embaixo e o medidor em cima,
 * de frente para quem o pôs. Os dois fios prendem no alto e a energia passa de um para o outro por dentro; clicando,
 * diz a média do que passou, e o comparador na base lê quanto dos fios ela enche.
 */
public class CurrentTransformerBlock extends Block implements EntityBlock, SimpleWaterloggedBlock, WireConnectable.Part {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** {@code MULTIBLOCKSLAVE}: a parte de cima. */
    public static final BooleanProperty DUMMY = BooleanProperty.create("dummy");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** {@code getShape}: a coluna e a chapa da base; cada metade tem a forma toda, como no IE. */
    private static final VoxelShape LOWER = Shapes.or(Shapes.box(0.1875, 0.375, 0.1875, 0.8125, 1.8125, 0.8125), Shapes.box(0, 0, 0, 1, 0.375, 1));
    private static final VoxelShape UPPER = LOWER.move(0, -1, 0);

    public CurrentTransformerBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DUMMY, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DUMMY, FACING, WATERLOGGED);
    }

    @Override
    public BlockPos wireMaster(BlockPos pos, BlockState state) {
        return state.getValue(DUMMY) ? pos.below() : pos;
    }

    /** {@code HORIZONTAL} com {@code mirrorFacingOnPlacement}: de frente para quem põe; os dois blocos livres. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        BlockPos above = pos.above();
        if (above.getY() > level.getMaxY() || !level.getBlockState(above).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        BlockPos above = pos.above();
        level.setBlock(above, state.setValue(DUMMY, true).setValue(WATERLOGGED, level.getFluidState(above).is(Fluids.WATER)), Block.UPDATE_ALL);
        CraftEnergyApi.markChanged(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return state;
    }

    /** Uma metade saiu: a outra sai também, sem derrubar nada ({@code breakDummies}; só a quebrada dá o item). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        boolean dummy = state.getValue(DUMMY);
        BlockPos other = dummy ? pos.below() : pos.above();
        BlockState there = level.getBlockState(other);
        if (there.is(this) && there.getValue(DUMMY) == !dummy) {
            level.setBlock(other, there.getFluidState().createLegacyBlock(), Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(other, this);
        }
        CraftEnergyApi.markChanged(level, wireMaster(pos, state));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.is(CEItems.CUTTER.get())) return ConnectorBlock.cutWires(stack, level, wireMaster(pos, state), player);
        // o rolo de fio fica com o item ({@code PASS_TO_DEFAULT_BLOCK_INTERACTION}); com outra coisa na mão, mede
        if (stack.getItem() instanceof net.industrialnexus.steelworks.item.WireCoilItem) return InteractionResult.PASS;
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** {@code interact}: a média do que passou nos últimos tiques. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(wireMaster(pos, state)) instanceof CurrentTransformerBlockEntity meter) {
            meter.report(player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(wireMaster(pos, state)) instanceof CurrentTransformerBlockEntity meter ? meter.comparatorValue() : 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(DUMMY) ? UPPER : LOWER;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(DUMMY) ? null : new CurrentTransformerBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(DUMMY)) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof CurrentTransformerBlockEntity meter) meter.serverTick((ServerLevel) tickLevel);
        };
    }
}
