package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * Suporte de parede ({@code WallmountBlock} do IE): um braço curto preso de lado (em cima ou embaixo da metade do bloco,
 * conforme a altura do clique) ou de pé no chão ou no teto. Com o martelo, agachado, troca para o par: de lado em cima
 * vira de lado embaixo, de pé embaixo vira de pé em cima. Não segura luz.
 */
public class WallmountBlock extends Block implements SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Orientation> ORIENTATION = EnumProperty.create("orientation", Orientation.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public WallmountBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ORIENTATION, Orientation.SIDE_UP)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ORIENTATION, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        Direction facing = Direction.fromYRot(context.getRotation());
        if (side.getAxis() == Direction.Axis.Y) facing = facing.getOpposite();
        Orientation orientation;
        if (side == Direction.UP) orientation = Orientation.VERT_UP;
        else if (side == Direction.DOWN) orientation = Orientation.VERT_DOWN;
        else if (context.getClickLocation().y - context.getClickedPos().getY() < 0.5) orientation = Orientation.SIDE_DOWN;
        else orientation = Orientation.SIDE_UP;
        return defaultBlockState().setValue(FACING, facing).setValue(ORIENTATION, orientation)
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Orientation orientation = state.getValue(ORIENTATION);
        Direction facing = state.getValue(FACING);
        Direction towards = orientation.attachedToSide() ? facing : facing.getOpposite();
        double minX = towards == Direction.WEST ? 0.0 : 0.3125;
        double minY = orientation == Orientation.SIDE_UP ? 0.375 : orientation == Orientation.VERT_DOWN ? 0.3125 : 0.0;
        double minZ = towards == Direction.NORTH ? 0.0 : 0.3125;
        double maxX = towards == Direction.EAST ? 1.0 : 0.6875;
        double maxY = orientation == Orientation.SIDE_DOWN ? 0.625 : orientation == Orientation.VERT_UP ? 0.6875 : 1.0;
        double maxZ = towards == Direction.SOUTH ? 1.0 : 0.6875;
        return Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** {@code lightOpacity = 0}. */
    @Override
    protected int getLightDampening(BlockState state) {
        return 0;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    /** {@code hammerUseSide}: agachado, o par; em pé, nada (o martelo segue para o resto). */
    public InteractionResult useHammer(BlockState state, Level level, BlockPos pos, Player player) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide()) level.setBlockAndUpdate(pos, state.setValue(ORIENTATION, state.getValue(ORIENTATION).getDual()));
        return InteractionResult.SUCCESS;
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

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    public enum Orientation implements StringRepresentable {
        SIDE_UP, SIDE_DOWN, VERT_DOWN, VERT_UP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ENGLISH);
        }

        public boolean attachedToSide() {
            return this == SIDE_DOWN || this == SIDE_UP;
        }

        public Orientation getDual() {
            return switch (this) {
                case SIDE_UP -> SIDE_DOWN;
                case SIDE_DOWN -> SIDE_UP;
                case VERT_DOWN -> VERT_UP;
                case VERT_UP -> VERT_DOWN;
            };
        }
    }
}
