package net.industrialnexus.steelworks.block;

import java.util.List;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.FeedthroughBlockEntity;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Isolador de passagem ({@code FeedthroughBlock} do IE), feito pelo martelo ({@code Feedthroughs.tryForm}); não tem item.
 * As três casas são desenhadas pelo block entity: o bloco do meio como ele era, e um conector de cada lado. Quebrar
 * leva o tempo do bloco do meio; a casa do meio dá o que ele daria, e as dos lados, o conector.
 */
public class FeedthroughBlock extends Block implements EntityBlock, SimpleWaterloggedBlock, WireConnectable.Part {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public FeedthroughBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FeedthroughBlockEntity(pos, state);
    }

    private static @Nullable FeedthroughBlockEntity part(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FeedthroughBlockEntity feedthrough ? feedthrough : null;
    }

    /** Sem o nível não dá para saber a casa; quem chama é o {@link #wireMaster(BlockGetter, BlockPos, BlockState)}. */
    @Override
    public BlockPos wireMaster(BlockPos pos, BlockState state) {
        return pos;
    }

    /** {@code getConnectionMaster}: o mestre fica no lugar do bloco do meio. */
    @Override
    public BlockPos wireMaster(BlockGetter level, BlockPos pos, BlockState state) {
        FeedthroughBlockEntity part = part(level, pos);
        return part != null ? part.master() : pos;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** {@code getBlockBounds}: a casa do meio é um cubo; as dos lados, o corpo do conector. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        FeedthroughBlockEntity part = part(level, pos);
        if (part == null || part.offset() == 0) return Shapes.block();
        return part.connectorState().getShape(level, pos, context);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        FeedthroughBlockEntity part = part(level, pos);
        return part != null ? part.middle().getDestroyProgress(player, level, pos) : super.getDestroyProgress(state, player, level, pos);
    }

    /** {@code getBlockEntityDrop}: a casa do meio dá o que o bloco do meio daria; as dos lados, o conector. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FeedthroughBlockEntity part) {
            if (part.offset() == 0) return part.middle().getDrops(params);
            return List.of(new ItemStack(part.connectorState().getBlock()));
        }
        return super.getDrops(state, params);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        FeedthroughBlockEntity part = part(level, pos);
        if (part == null) return ItemStack.EMPTY;
        return part.offset() == 0 ? part.middle().getCloneItemStack(level, pos, includeData) : new ItemStack(part.connectorState().getBlock());
    }

    /** As lascas da quebra são as do bloco do meio ({@code getParticleIcon} do modelo do IE). */
    @Override
    public void spawnDestroyByEntityParticles(Level level, @Nullable Entity entity, BlockPos pos, BlockState state) {
        FeedthroughBlockEntity part = part(level, pos);
        super.spawnDestroyByEntityParticles(level, entity, pos, part != null ? part.middle() : state);
    }

    /** O alicate em qualquer casa corta os fios do mestre. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CEItems.CUTTER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return ConnectorBlock.cutWires(stack, level, wireMaster(level, pos, state), player);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }
}
