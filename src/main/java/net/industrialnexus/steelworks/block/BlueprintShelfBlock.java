package net.industrialnexus.steelworks.block;

import java.util.EnumMap;
import java.util.Map;

import net.industrialnexus.steelworks.block.entity.BlueprintShelfBlockEntity;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Estante de plantas ({@code BlueprintShelfBlock} do IE): nove vagas, em três fileiras de três, para as plantas do
 * engenheiro. Cada vaga cheia aparece no modelo por um estado ({@code blueprint_0} a {@code blueprint_8}). Vira para
 * quem põe (olhando para baixo, fica de pé); agachado, fica de costas.
 */
public class BlueprintShelfBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty[] FILLED = new BooleanProperty[BlueprintShelfBlockEntity.SLOTS];
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (int i = 0; i < FILLED.length; i++) FILLED[i] = BooleanProperty.create("blueprint_" + i);
        for (Direction d : Direction.values()) {
            SHAPES.put(d, Block.box(d == Direction.WEST ? 3 : 0, 0, d == Direction.NORTH ? 3 : 0, d == Direction.EAST ? 13 : 16,
                    d == Direction.UP ? 13 : 16, d == Direction.SOUTH ? 13 : 16));
        }
    }

    public BlueprintShelfBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(FACING, Direction.NORTH);
        for (BooleanProperty filled : FILLED) state = state.setValue(filled, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING).add(FILLED);
    }

    /** {@code PISTON_INVERTED_NO_DOWN}: de frente para quem põe; olhando para baixo, para cima. Agachado, o contrário. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction look = context.getNearestLookingDirection();
        Direction facing = look == Direction.DOWN ? Direction.UP : look.getOpposite();
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) facing = facing.getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlueprintShelfBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                          BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BlueprintShelfBlockEntity shelf)) return InteractionResult.PASS;
        Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(pos));
        return shelf.interact(hit.getDirection(), player, hand, stack, local) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BlueprintShelfBlockEntity shelf)) return InteractionResult.PASS;
        Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(pos));
        return shelf.interact(hit.getDirection(), player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, local) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
