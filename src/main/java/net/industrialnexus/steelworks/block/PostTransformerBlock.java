package net.industrialnexus.steelworks.block;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.deco.PostBlock;
import net.industrialnexus.steelworks.block.entity.TransformerBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
 * Transformador de poste ({@code PostTransformerBlock} do IE): o transformador de MT posto contra um poste fica
 * pendurado nele, num bloco só, virado para o poste. É o mesmo transformador (o mesmo bloco-entidade, os mesmos fios),
 * com os isoladores em outro lugar: um no alto, outro embaixo, escolhidos pela metade clicada. Sem poste ao lado, cai como
 * transformador.
 */
public class PostTransformerBlock extends Block implements EntityBlock, SimpleWaterloggedBlock, WireConnectable.Part {
    public static final EnumProperty<Direction> FACING = TransformerBlock.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        // {@code new AABB(0.25, 0, -0.375, 0.75, 1, 0.3125)}, de frente para o norte, girada como o {@code createDirectional}
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES.put(facing, switch (facing) {
                case SOUTH -> Shapes.box(0.25, 0, 0.6875, 0.75, 1, 1.375);
                case EAST -> Shapes.box(0.6875, 0, 0.25, 1.375, 1, 0.75);
                case WEST -> Shapes.box(-0.375, 0, 0.25, 0.3125, 1, 0.75);
                default -> Shapes.box(0.25, 0, -0.375, 0.75, 1, 0.3125);
            });
        }
    }

    public PostTransformerBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    /** {@code isAttacheablePost}: as partes de cima de um poste (não a base). */
    public static boolean attachablePost(BlockPos pos, BlockGetter level) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof PostBlock && state.getValue(PostBlock.POST_SLAVE) > 0;
    }

    /** {@code findAttacheablePost}: o lado com poste, de preferência {@code preferred}. */
    private static Optional<Direction> findPost(BlockPos pos, BlockGetter level, Direction preferred) {
        Optional<Direction> found = Optional.empty();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (attachablePost(pos.relative(d), level)) {
                found = Optional.of(d);
                if (d == preferred) break;
            }
        }
        return found;
    }

    /** {@code HORIZONTAL_PREFER_SIDE}: clicando num lado, para o bloco clicado; em cima ou embaixo, para onde se olha. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        Direction preferred = side.getAxis() != Direction.Axis.Y ? side.getOpposite() : context.getHorizontalDirection();
        return findPost(context.getClickedPos(), context.getLevel(), preferred)
                .map(post -> defaultBlockState().setValue(FACING, post)
                        .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER)))
                .orElse(null);
    }

    /** Sem poste ao lado vira ar e cai como transformador; com outro poste, vira para ele. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return findPost(pos, level, state.getValue(FACING)).map(post -> state.setValue(FACING, post)).orElse(Blocks.AIR.defaultBlockState());
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    /** O item é o do transformador ({@code asItem}). */
    @Override
    public Item asItem() {
        return SWBlocks.TRANSFORMER.get().asItem();
    }

    @Override
    public BlockPos wireMaster(BlockPos pos, BlockState state) {
        return pos;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) CraftEnergyApi.markChanged(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        CraftEnergyApi.markChanged(level, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CEItems.CUTTER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return ConnectorBlock.cutWires(stack, level, pos, player);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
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
        return new TransformerBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof TransformerBlockEntity transformer) transformer.serverTick((ServerLevel) tickLevel);
        };
    }
}
