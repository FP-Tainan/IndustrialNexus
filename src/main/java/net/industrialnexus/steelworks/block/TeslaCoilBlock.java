package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A bobina de Tesla do IE ({@code TeslaCoilBlock} e a parte de bloco do {@code TeslaCoilBlockEntity}): a base presa na
 * face clicada e a ponta, um bloco adiante, para onde a face aponta. A energia entra pela base.
 */
public class TeslaCoilBlock extends Block implements EntityBlock {
    /** {@code FACING_ALL}, {@code SIDE_CLICKED}: para onde a ponta aponta. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** {@code IEProperties.MULTIBLOCKSLAVE}: a ponta. */
    public static final BooleanProperty DUMMY = BooleanProperty.create("dummy");
    /** {@code getBlockBounds} da ponta: o miolo de 12 pixels, encostado na base. */
    private static final VoxelShape[] TIP = new VoxelShape[6];

    static {
        TIP[Direction.DOWN.get3DDataValue()] = Shapes.box(0.125, 0.125, 0.125, 0.875, 1.0, 0.875);
        TIP[Direction.UP.get3DDataValue()] = Shapes.box(0.125, 0.0, 0.125, 0.875, 0.875, 0.875);
        TIP[Direction.NORTH.get3DDataValue()] = Shapes.box(0.125, 0.125, 0.125, 0.875, 0.875, 1.0);
        TIP[Direction.SOUTH.get3DDataValue()] = Shapes.box(0.125, 0.125, 0.0, 0.875, 0.875, 0.875);
        TIP[Direction.WEST.get3DDataValue()] = Shapes.box(0.125, 0.125, 0.125, 1.0, 0.875, 0.875);
        TIP[Direction.EAST.get3DDataValue()] = Shapes.box(0.0, 0.125, 0.125, 0.875, 0.875, 0.875);
    }

    public TeslaCoilBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(DUMMY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DUMMY);
    }

    /** {@code canIEBlockBePlaced}: a casa clicada e a seguinte, na direção da face, têm de estar livres. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        BlockPos tip = context.getClickedPos().relative(facing);
        if (!context.getLevel().isInWorldBounds(tip) || !context.getLevel().getBlockState(tip).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    /** {@code placeDummies}: a ponta, um bloco adiante. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        level.setBlock(pos.relative(state.getValue(FACING)), state.setValue(DUMMY, true), Block.UPDATE_ALL);
    }

    /** A outra metade de {@code pos}. */
    private static BlockPos other(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return state.getValue(DUMMY) ? pos.relative(facing.getOpposite()) : pos.relative(facing);
    }

    /** {@code breakDummies}: uma parte saiu, a outra sai também, sem dar item (só a quebrada dá). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos other = other(state, pos);
        BlockState there = level.getBlockState(other);
        if (there.is(this) && there.getValue(DUMMY) != state.getValue(DUMMY)) {
            level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(other, this);
        }
        if (!state.getValue(DUMMY)) CraftEnergyApi.markChanged(level, pos);
    }

    /** Uma metade sem a outra some sem dar nada. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (neighborPos.equals(other(state, pos)) && !(neighborState.is(this) && neighborState.getValue(DUMMY) != state.getValue(DUMMY)
                && neighborState.getValue(FACING) == state.getValue(FACING))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!state.getValue(DUMMY) && !oldState.is(this)) CraftEnergyApi.markChanged(level, pos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(DUMMY) ? TIP[state.getValue(FACING).get3DDataValue()] : Shapes.block();
    }

    /** A base: ela mesma, ou a de trás da ponta. */
    public static @Nullable TeslaCoilBlockEntity master(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos at = state.getValue(DUMMY) ? pos.relative(state.getValue(FACING).getOpposite()) : pos;
        return level.getBlockEntity(at) instanceof TeslaCoilBlockEntity coil ? coil : null;
    }

    /**
     * A chave de fenda ({@code screwdriverUseSide}, também na ponta): inverte a redstone; agachado, troca a potência —
     * mas só com a bobina parada; ligada, quem mexe leva o choque do circuito primário. Vai pelo evento de uso porque,
     * agachado, o vanilla nem chama o bloco.
     */
    public static void registerScrewdriver() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(SWItems.SCREWDRIVER.get())) return InteractionResult.PASS;
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (!(state.getBlock() instanceof TeslaCoilBlock)) return InteractionResult.PASS;
            TeslaCoilBlockEntity coil = master(level, hit.getBlockPos(), state);
            if (coil == null) return InteractionResult.PASS;
            if (level instanceof ServerLevel) coil.screwdriver(player);
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(DUMMY) ? null : new TeslaCoilBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(DUMMY)) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (!(entity instanceof TeslaCoilBlockEntity coil)) return;
            if (tickLevel instanceof ServerLevel server) coil.serverTick(server);
            else coil.clientTick();
        };
    }
}
