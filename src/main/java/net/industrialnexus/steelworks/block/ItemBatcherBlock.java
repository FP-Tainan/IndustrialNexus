package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Loteador de itens ({@code IEEntityBlock} com {@code ItemBatcherBlockEntity}): seis frentes, posto olhando para onde o
 * jogador olha (agachado, ao contrário: {@code PISTON_LIKE} com {@code mirrorFacingOnPlacement}). Recebe por trás e
 * entrega pela frente. O martelo o vira em volta do eixo da face clicada; agachado, no outro sentido.
 */
public class ItemBatcherBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public ItemBatcherBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getNearestLookingDirection();
        Player player = context.getPlayer();
        return defaultBlockState().setValue(FACING, player != null && player.isShiftKeyDown() ? facing.getOpposite() : facing);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** O giro do martelo ({@code useItemOn} do {@code IEEntityBlock}, caso {@code PISTON_LIKE}). */
    private static void hammer(Level level, BlockPos pos, BlockState state, Direction side, boolean sneaking) {
        Direction facing = state.getValue(FACING);
        Direction turned = TurntableBlock.rotateAround(facing, side.getAxis());
        if (sneaking != (side.getAxisDirection() == Direction.AxisDirection.NEGATIVE)) turned = turned.getOpposite();
        if (turned != facing) level.setBlock(pos, state.setValue(FACING, turned), Block.UPDATE_ALL);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CEItems.HAMMER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) hammer(level, pos, state, hit.getDirection(), false);
        return InteractionResult.SUCCESS;
    }

    /** Agachado com algo na mão o jogo não pergunta ao bloco: o martelo agachado vai pelo evento de uso. */
    public static void registerHammer() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isSpectator() || !player.isShiftKeyDown() || !stack.is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (!(state.getBlock() instanceof ItemBatcherBlock)) return InteractionResult.PASS;
            if (!level.isClientSide()) hammer(level, hit.getBlockPos(), state, hit.getDirection(), true);
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ItemBatcherBlockEntity batcher)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(batcher);
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemBatcherBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof ItemBatcherBlockEntity batcher) batcher.serverTick();
        };
    }
}
