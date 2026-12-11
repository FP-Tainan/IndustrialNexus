package net.industrialnexus.steelworks.block.deco;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Passarela ({@code CatwalkBlock} do IE): um piso de dois pixels, com grade em qualquer dos quatro lados. Agachado, o
 * martelo põe ou tira a grade do lado clicado; nas de metal, a tinta pinta a faixa da grade. Na colisão a grade tem 1,625
 * de altura, para não se pular por cima.
 */
public class CatwalkBlock extends Block implements SimpleWaterloggedBlock {
    public static final Map<Direction, BooleanProperty> RAILINGS = new EnumMap<>(Map.of(Direction.NORTH, BlockStateProperties.NORTH,
            Direction.EAST, BlockStateProperties.EAST, Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST));
    public static final EnumProperty<DyeColor> DYE = EnumProperty.create("dye", DyeColor.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final Map<Integer, VoxelShape> SHAPES = new ConcurrentHashMap<>();
    protected final boolean dyeable;

    public CatwalkBlock(boolean dyeable, Properties properties) {
        super(properties);
        this.dyeable = dyeable;
        registerDefaultState(initialState(this.stateDefinition.any().setValue(WATERLOGGED, false).setValue(DYE, DyeColor.WHITE)));
    }

    protected BlockState initialState(BlockState state) {
        for (BooleanProperty railing : RAILINGS.values()) state = state.setValue(railing, false);
        return state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DYE, WATERLOGGED, BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST);
    }

    public boolean dyeable() {
        return this.dyeable;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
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

    /** Tinta na mão: a faixa da grade fica dessa cor (só nas de metal). */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        DyeColor dye = this.dyeable ? stack.get(DataComponents.DYE) : null;
        if (dye == null) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (!level.isClientSide()) level.setBlock(pos, state.setValue(DYE, dye), Block.UPDATE_ALL);
        return InteractionResult.SUCCESS;
    }

    /** {@code useHammer}, pelo {@link DecoTools}: agachado, a grade do lado mais perto do ponto clicado aparece ou some. */
    public InteractionResult useHammer(BlockState state, Level level, BlockPos pos, Player player, Vec3 clicked) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        Vec3 hit = clicked.subtract(Vec3.atCenterOf(pos));
        Direction target = hit.x * hit.x > hit.z * hit.z ? (hit.x < 0 ? Direction.WEST : Direction.EAST)
                : (hit.z < 0 ? Direction.NORTH : Direction.SOUTH);
        BooleanProperty railing = RAILINGS.get(target);
        if (!level.isClientSide()) level.setBlock(pos, state.setValue(railing, !state.getValue(railing)), Block.UPDATE_ALL);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state, false);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state, true);
    }

    private static VoxelShape shape(BlockState state, boolean collision) {
        boolean north = state.getValue(BlockStateProperties.NORTH), east = state.getValue(BlockStateProperties.EAST);
        boolean south = state.getValue(BlockStateProperties.SOUTH), west = state.getValue(BlockStateProperties.WEST);
        int key = (north ? 1 : 0) | (east ? 2 : 0) | (south ? 4 : 0) | (west ? 8 : 0) | (collision ? 16 : 0);
        return SHAPES.computeIfAbsent(key, k -> {
            List<AABB> boxes = new ArrayList<>();
            boxes.add(new AABB(0, 0, 0, 1, 0.125, 1));
            double height = collision ? 1.625 : 1.0;
            if (north) boxes.add(new AABB(0, 0.125, 0, 1, height, 0.0625));
            if (south) boxes.add(new AABB(0, 0.125, 0.9375, 1, height, 1));
            if (west) boxes.add(new AABB(0, 0.125, 0, 0.0625, height, 1));
            if (east) boxes.add(new AABB(0.9375, 0.125, 0, 1, height, 1));
            return join(boxes);
        });
    }

    static VoxelShape join(List<AABB> boxes) {
        VoxelShape shape = Shapes.empty();
        for (AABB box : boxes) shape = Shapes.or(shape, Shapes.create(box));
        return shape.optimize();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean north = state.getValue(BlockStateProperties.NORTH), east = state.getValue(BlockStateProperties.EAST);
        boolean south = state.getValue(BlockStateProperties.SOUTH), west = state.getValue(BlockStateProperties.WEST);
        return state.setValue(RAILINGS.get(rotation.rotate(Direction.NORTH)), north)
                .setValue(RAILINGS.get(rotation.rotate(Direction.EAST)), east)
                .setValue(RAILINGS.get(rotation.rotate(Direction.SOUTH)), south)
                .setValue(RAILINGS.get(rotation.rotate(Direction.WEST)), west);
    }
}
