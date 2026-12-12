package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.TurretBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

/**
 * As torretas do IE ({@code TurretBlock} e a parte de bloco do {@code TurretBlockEntity}): dois blocos de altura, a
 * base com a entidade e a parte de cima ({@code MULTIBLOCKSLAVE}) vazia, só com a forma do canhão. Viradas para onde
 * o jogador olhava; o martelo não as gira. Só o dono (ou quem está no criativo) abre a tela e consegue quebrá-las.
 */
public class TurretBlock extends Block implements EntityBlock {
    /** {@code FACING_HORIZONTAL}: para onde o canhão aponta parado. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** {@code IEProperties.MULTIBLOCKSLAVE}: a parte de cima. */
    public static final BooleanProperty DUMMY = BooleanProperty.create("dummy");
    private static final VoxelShape TOP_NORTH = Shapes.box(0.125, 0.0625, 0.125, 0.875, 0.875, 1.0);
    private static final VoxelShape TOP_SOUTH = Shapes.box(0.125, 0.0625, 0.0, 0.875, 0.875, 0.875);
    private static final VoxelShape TOP_WEST = Shapes.box(0.125, 0.0625, 0.125, 1.0, 0.875, 0.875);
    private static final VoxelShape TOP_EAST = Shapes.box(0.0, 0.0625, 0.125, 0.875, 0.875, 0.875);

    private final BiFunction<BlockPos, BlockState, ? extends TurretBlockEntity> factory;

    public TurretBlock(BiFunction<BlockPos, BlockState, ? extends TurretBlockEntity> factory, Properties properties) {
        super(properties);
        this.factory = factory;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DUMMY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DUMMY);
    }

    /** {@code canIEBlockBePlaced}: a casa e a de cima livres; {@code HORIZONTAL}: para onde o jogador olha. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (!context.getLevel().isInWorldBounds(above) || !context.getLevel().getBlockState(above).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    /** {@code onBEPlaced} e {@code placeDummies}: o dono e a parte de cima. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof TurretBlockEntity turret) {
            turret.placedBy(player);
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
        level.setBlock(pos.above(), state.setValue(DUMMY, true), Block.UPDATE_ALL);
    }

    /** A base: ela mesma, ou a de baixo da parte de cima. */
    public static @Nullable TurretBlockEntity master(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos at = state.getValue(DUMMY) ? pos.below() : pos;
        return level.getBlockEntity(at) instanceof TurretBlockEntity turret ? turret : null;
    }

    private static BlockPos other(BlockState state, BlockPos pos) {
        return state.getValue(DUMMY) ? pos.below() : pos.above();
    }

    /**
     * {@code breakDummies}: uma parte saiu, a outra sai também, sem dar item. Quebrando a de cima, a base some sem
     * soltar o que tinha dentro e a torreta volta sem configuração — é o que o IE faz ({@code removeBlock} na base).
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos other = other(state, pos);
        BlockState there = level.getBlockState(other);
        if (there.is(this) && there.getValue(DUMMY) != state.getValue(DUMMY)) {
            level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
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

    /** {@code getBlockBounds}: a base inteira; em cima, o miolo do canhão, encostado atrás. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(DUMMY)) return Shapes.block();
        return switch (state.getValue(FACING)) {
            case SOUTH -> TOP_SOUTH;
            case WEST -> TOP_WEST;
            case EAST -> TOP_EAST;
            default -> TOP_NORTH;
        };
    }

    /** {@code IEntityProof}: quem não é o dono não consegue quebrar (o {@code BreakSpeed} cancelado do IE). */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        TurretBlockEntity turret = master(level, pos, state);
        if (turret != null && !turret.hasOwnerRights(player)) return 0.0F;
        return super.getDestroyProgress(state, player, level, pos);
    }

    /** A tela, pela mão principal e sem agachar, com qualquer coisa na mão — como as telas do IE. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                          BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        TurretBlockEntity turret = master(level, pos, state);
        if (turret == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (player instanceof ServerPlayer serverPlayer && turret.canUseGui(serverPlayer)) serverPlayer.openMenu(turret);
        return InteractionResult.SUCCESS;
    }

    /**
     * A chave de fenda ({@code screwdriverUseSide}, também na parte de cima): agachado, inverte a redstone; em pé, não faz
     * nada, mas também não abre a tela. Vai pelo evento de uso porque, agachado com algo na mão, o vanilla nem chama o bloco.
     */
    public static void registerScrewdriver() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(SWItems.SCREWDRIVER.get())) return InteractionResult.PASS;
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (!(state.getBlock() instanceof TurretBlock)) return InteractionResult.PASS;
            TurretBlockEntity turret = master(level, hit.getBlockPos(), state);
            if (turret == null) return InteractionResult.PASS;
            if (level instanceof ServerLevel) turret.screwdriver(player);
            return InteractionResult.SUCCESS;
        });
    }

    /** {@code receiveMessageFromServer} da torreta de balas: o ferrolho corre no cliente. */
    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity != null && entity.triggerEvent(b0, b1);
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
        return state.getValue(DUMMY) ? null : this.factory.apply(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(DUMMY)) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (!(entity instanceof TurretBlockEntity turret)) return;
            if (tickLevel instanceof ServerLevel server) turret.serverTick(server);
            else turret.clientTick(tickLevel);
        };
    }
}
