package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.block.entity.WindmillBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Moinho de vento ({@code WindmillBlock}): o cubo do eixo num bloco só; as pás, desenhadas pelo renderizador, varrem
 * um disco de nove de altura à frente. A frente fica para longe do dínamo, que vai atrás. Velas de cânhamo, até oito,
 * põem-se com a mão direita.
 */
public class WindmillBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** {@code getShape}: um pixel de folga dos lados do eixo. */
    private static final VoxelShape SHAPE_Z = Shapes.box(0.0625, 0.0625, 0.0, 0.9375, 0.9375, 1.0);
    private static final VoxelShape SHAPE_X = Shapes.box(0.0, 0.0625, 0.0625, 1.0, 0.9375, 0.9375);

    public WindmillBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, WatermillBlock.placementFacing(context));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_Z : SHAPE_X;
    }

    /** {@code interact}: uma vela de cânhamo na mão põe mais uma, até oito. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(SWItems.WINDMILL_SAIL.get()) || !(level.getBlockEntity(pos) instanceof WindmillBlockEntity windmill)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!windmill.addSail()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WindmillBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != SWBlockEntities.WINDMILL.get()) return null;
        return level.isClientSide()
                ? (l, p, s, be) -> ((WindmillBlockEntity) be).tickClient()
                : (l, p, s, be) -> ((WindmillBlockEntity) be).tickServer();
    }
}
