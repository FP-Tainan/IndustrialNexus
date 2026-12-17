package net.industrialnexus.storage.block;

import net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity;
import net.industrialnexus.storage.network.NetworkBlock;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Monitor de Armazenamento: mostra na frente um item e quanto a rede tem dele. Clicar com um item na mão escolhe a
 * amostra (o item não é gasto); agachado e de mão vazia, limpa.
 */
public class StorageMonitorBlock extends Block implements NetworkBlock, EntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    /** Falso no Monitor de Fabricação, que é um bloco inteiro. */
    private final boolean part;

    public StorageMonitorBlock(Properties properties) {
        this(properties, true);
    }

    protected StorageMonitorBlock(Properties properties, boolean part) {
        super(part ? properties.noOcclusion() : properties);
        this.part = part;
        registerDefaultState(PartShapes.unlinked(this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighbor, net.minecraft.util.RandomSource random) {
        return this.part ? PartShapes.link(state, state.getValue(FACING), direction, neighbor) : state;
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                                                  net.minecraft.world.phys.shapes.CollisionContext context) {
        return this.part ? PartShapes.shape(state, state.getValue(FACING)) : net.minecraft.world.phys.shapes.Shapes.block();
    }

    /** Posto por comando ou estrutura, chega sem braços: confere os vizinhos aqui também. */
    private void relink(BlockState state, Level level, BlockPos pos) {
        if (!this.part) return;
        BlockState joined = PartShapes.linkAll(state, state.getValue(FACING), level, pos);
        if (joined != state) level.setBlock(pos, joined, Block.UPDATE_CLIENTS);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StorageMonitorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof StorageMonitorBlockEntity monitor) monitor.serverTick();
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return this.part ? PartShapes.linkAll(state, state.getValue(FACING), context.getLevel(), context.getClickedPos()) : state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        PartShapes.define(builder);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(state.getBlock())) {
            StorageNetworks.changed(level);
            relink(state, level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        StorageNetworks.changed(level);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof StorageMonitorBlockEntity monitor)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) monitor.setSample(stack);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof StorageMonitorBlockEntity monitor) {
            monitor.setSample(ItemStack.EMPTY);
        }
        return InteractionResult.SUCCESS;
    }
}
