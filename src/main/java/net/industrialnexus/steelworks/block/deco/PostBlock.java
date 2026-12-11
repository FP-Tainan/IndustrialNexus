package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Poste ({@code PostBlock} do IE): quatro blocos de altura (a base, {@code post_slave} 0, e três partes em cima). O
 * martelo nos lados do bloco de cima põe um braço (no máximo dois, em linha); no braço, tira-o. Um bloco debaixo do braço
 * o vira para baixo. As partes do meio se ligam ao que encosta nelas sem cobrir a face inteira (suportes, lanternas).
 * <p>
 * No IE as ligações saem na hora de desenhar ({@code PostCallbacks}); aqui ficam no estado ({@link #LINKS}), refeitas a
 * cada vizinho que muda, porque o modelo comum só escolhe peças pelo estado. As formas continuam calculadas como no IE.
 */
public class PostBlock extends Block implements SimpleWaterloggedBlock {
    public static final IntegerProperty POST_SLAVE = IntegerProperty.create("post_slave", 0, 3);
    public static final EnumProperty<HorizontalOffset> HORIZONTAL_OFFSET = EnumProperty.create("horizontal_offset", HorizontalOffset.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final Map<Direction, EnumProperty<Link>> LINKS = new EnumMap<>(Map.of(
            Direction.NORTH, EnumProperty.create("north", Link.class), Direction.SOUTH, EnumProperty.create("south", Link.class),
            Direction.WEST, EnumProperty.create("west", Link.class), Direction.EAST, EnumProperty.create("east", Link.class)));
    /** {@code DirectionUtils.BY_HORIZONTAL_INDEX}. */
    private static final List<Direction> HORIZONTALS = List.of(Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST);
    private static final ThreadLocal<Boolean> RECURSION_LOCK = new ThreadLocal<>();

    public PostBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(POST_SLAVE, 0).setValue(HORIZONTAL_OFFSET, HorizontalOffset.NONE).setValue(WATERLOGGED, false);
        for (EnumProperty<Link> link : LINKS.values()) state = state.setValue(link, Link.NONE);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POST_SLAVE, HORIZONTAL_OFFSET, WATERLOGGED);
        LINKS.values().forEach(builder::add);
    }

    /** {@code canIEBlockBePlaced}: os três blocos de cima têm de estar livres e dentro do mundo. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        for (int hh = 1; hh <= 3; hh++) {
            BlockPos pos = context.getClickedPos().above(hh);
            if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced(BlockPlaceContext.at(context, pos, context.getClickedFace()))) {
                return null;
            }
        }
        return defaultBlockState().setValue(WATERLOGGED, level.getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    /** {@code onIEBlockPlacedBy}: as três partes de cima. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        for (int i = 1; i <= 3; i++) {
            BlockPos dummyPos = pos.above(i);
            BlockState dummy = state.setValue(POST_SLAVE, i).setValue(WATERLOGGED, level.getFluidState(dummyPos).is(Fluids.WATER));
            level.setBlockAndUpdate(dummyPos, withLinks(dummy, level, dummyPos));
        }
    }

    /**
     * {@code onRemove}: uma parte do meio leva a base, e a base leva as quatro partes e os braços de cima; nada disso cai
     * (só o bloco quebrado dá o item, e o braço não dá).
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        int dummy = state.getValue(POST_SLAVE);
        HorizontalOffset offset = state.getValue(HORIZONTAL_OFFSET);
        if (dummy > 0 && offset == HorizontalOffset.NONE) {
            removePart(level, pos.below(dummy));
        } else if (dummy == 0) {
            BlockPos armStart = pos.above(3);
            for (Direction d : HORIZONTALS) {
                BlockPos armPos = armStart.relative(d);
                BlockState armState = level.getBlockState(armPos);
                if (armState.is(this) && armState.getValue(HORIZONTAL_OFFSET).getOffset().equals(d.getUnitVec3i())) level.removeBlock(armPos, false);
            }
            for (int i = 0; i <= 3; i++) removePart(level, pos.above(i));
        }
    }

    private void removePart(Level level, BlockPos pos) {
        if (level.getBlockState(pos).is(this)) level.removeBlock(pos, false);
    }

    private static boolean hasArmFor(BlockPos center, Direction side, BlockGetter level, Block expected) {
        BlockState centerState = level.getBlockState(center);
        if (!centerState.is(expected) || centerState.getValue(POST_SLAVE) != 3 || centerState.getValue(HORIZONTAL_OFFSET) != HorizontalOffset.NONE) return false;
        BlockState armState = level.getBlockState(center.relative(side));
        return armState.is(expected) && armState.getValue(POST_SLAVE) == 3
                && armState.getValue(HORIZONTAL_OFFSET).getOffset().equals(side.getUnitVec3i());
    }

    /**
     * {@code hammerUseSide}: nos lados do bloco de cima, um braço novo (se a casa está livre e não há braço de través); no
     * braço, tira-o. Chamado pelo {@link DecoTools}.
     */
    public InteractionResult useHammer(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Direction side = hit.getDirection();
        int dummy = state.getValue(POST_SLAVE);
        HorizontalOffset offset = state.getValue(HORIZONTAL_OFFSET);
        if (dummy == 3 && offset == HorizontalOffset.NONE && side.getAxis() != Direction.Axis.Y) {
            BlockPos offsetPos = pos.relative(side);
            BlockPlaceContext context = new BlockPlaceContext(new UseOnContext(player, hand, hit));
            if (!level.getBlockState(offsetPos).canBeReplaced(context)) return InteractionResult.FAIL;
            for (Direction forbidden : List.of(side.getClockWise(), side.getCounterClockWise())) {
                if (hasArmFor(pos, forbidden, level, this)) return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                BlockState arm = defaultBlockState().setValue(POST_SLAVE, 3).setValue(HORIZONTAL_OFFSET, HorizontalOffset.get(side))
                        .setValue(WATERLOGGED, level.getFluidState(offsetPos).is(Fluids.WATER));
                level.setBlockAndUpdate(offsetPos, withLinks(arm, level, offsetPos));
            }
            return InteractionResult.SUCCESS;
        } else if (dummy == 3 && offset != HorizontalOffset.NONE) {
            if (!level.isClientSide()) level.removeBlock(pos, false);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.joinUnoptimized(mainShape(state, level, pos), connectionShapes(state, level, pos), BooleanOp.OR);
    }

    private static VoxelShape mainShape(BlockState state, BlockGetter level, BlockPos pos) {
        int dummy = state.getValue(POST_SLAVE);
        if (dummy == 0) return Shapes.box(0.25, 0.0, 0.25, 0.75, 1.0, 0.75);
        if (dummy <= 2) return Shapes.box(0.3125, 0.0, 0.3125, 0.6875, 1.0, 0.6875);
        double down = hasConnection(state, Direction.DOWN, level, pos) ? 0.0 : 0.4375;
        double up = down > 0.0 ? 1.0 : 0.5625;
        return switch (state.getValue(HORIZONTAL_OFFSET)) {
            case NONE -> Shapes.box(0.3125, 0.0, 0.3125, 0.6875, 1.0, 0.6875);
            case NORTH -> Shapes.box(0.3125, down, 0.3125, 0.6875, up, 1.0);
            case SOUTH -> Shapes.box(0.3125, down, 0.0, 0.6875, up, 0.6875);
            case EAST -> Shapes.box(0.0, down, 0.3125, 0.6875, up, 0.6875);
            case WEST -> Shapes.box(0.3125, down, 0.3125, 1.0, up, 0.6875);
        };
    }

    private static VoxelShape connectionShapes(BlockState state, BlockGetter level, BlockPos pos) {
        if (state.getValue(HORIZONTAL_OFFSET) != HorizontalOffset.NONE) return Shapes.empty();
        int dummy = state.getValue(POST_SLAVE);
        if (dummy == 0) return Shapes.empty();
        double baseWidth = dummy == 3 ? 0.375 : 0.25;
        VoxelShape ret = Shapes.empty();
        for (Direction neighbor : HORIZONTALS) {
            if (!hasConnection(state, neighbor, level, pos)) continue;
            double minY, maxY;
            if (dummy < 3) {
                minY = 0.25;
                maxY = 0.8125;
            } else {
                BlockPos neighborPos = pos.relative(neighbor);
                if (hasConnection(level.getBlockState(neighborPos), Direction.DOWN, level, neighborPos)) {
                    minY = 0.0;
                    maxY = 0.5625;
                } else {
                    minY = 0.4375;
                    maxY = 1.0;
                }
            }
            double[] bounds = {(1.0 - baseWidth) / 2.0, (1.0 + baseWidth) / 2.0, (1.0 - baseWidth) / 2.0, (1.0 + baseWidth) / 2.0};
            int minIndex = neighbor.getAxis() == Direction.Axis.X ? 0 : 2;
            int maxIndex = minIndex + 1;
            if (neighbor.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                bounds[minIndex] = bounds[maxIndex];
                bounds[maxIndex] = 1.0;
            } else {
                bounds[maxIndex] = bounds[minIndex];
                bounds[minIndex] = 0.0;
            }
            ret = Shapes.joinUnoptimized(ret, Shapes.box(bounds[0], minY, bounds[2], bounds[1], maxY, bounds[3]), BooleanOp.OR);
        }
        return ret;
    }

    public static boolean hasConnection(BlockState stateHere, Direction dir, BlockGetter level, BlockPos pos) {
        if (Boolean.TRUE.equals(RECURSION_LOCK.get())) return true;
        RECURSION_LOCK.set(true);
        try {
            return hasConnectionInner(stateHere, dir, level, pos);
        } finally {
            RECURSION_LOCK.set(false);
        }
    }

    private static boolean hasConnectionInner(BlockState stateHere, Direction dir, BlockGetter level, BlockPos pos) {
        if (!(stateHere.getBlock() instanceof PostBlock)) return false;
        BlockPos neighborPos = pos.relative(dir);
        int dummy = stateHere.getValue(POST_SLAVE);
        if (dummy > 0 && dummy < 3) {
            VoxelShape shape = level.getBlockState(neighborPos).getShape(level, neighborPos);
            if (shape.isEmpty()) return false;
            AABB box = shape.bounds();
            double distance = dir == Direction.NORTH ? box.maxZ - 1.0 : dir == Direction.SOUTH ? box.minZ : dir == Direction.WEST ? box.maxX - 1.0 : box.minX;
            if (distance >= 1.0E-7 || distance <= -1.0E-7) return false;
            return dir.getAxis() == Direction.Axis.Z ? box.minX > 1.0E-7 && box.maxX < 0.9999999 : box.minZ > 1.0E-7 && box.maxZ < 0.9999999;
        } else if (dummy == 3) {
            HorizontalOffset offset = stateHere.getValue(HORIZONTAL_OFFSET);
            if (offset == HorizontalOffset.NONE) return hasArmFor(pos, dir, level, stateHere.getBlock());
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.isAir() || dir.getAxis() != Direction.Axis.Y || neighborState.canBeReplaced()) return false;
            return shapeReachesBlockFace(neighborState.getShape(level, neighborPos), dir.getOpposite());
        }
        return false;
    }

    private static boolean shapeReachesBlockFace(VoxelShape shape, Direction face) {
        return face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? shape.max(face.getAxis()) == 1.0 : shape.min(face.getAxis()) == 0.0;
    }

    /** O que o desenho mostra de cada lado, como o {@code PostCallbacks.extractKey} do IE. */
    public static BlockState withLinks(BlockState state, BlockGetter level, BlockPos pos) {
        int height = state.getValue(POST_SLAVE);
        HorizontalOffset offset = state.getValue(HORIZONTAL_OFFSET);
        for (Direction f : HORIZONTALS) {
            Link link = Link.NONE;
            if (offset == HorizontalOffset.NONE && height > 0 && hasConnection(state, f, level, pos)) {
                if (height < 3) link = Link.UP;
                else {
                    BlockPos armPos = pos.relative(f);
                    link = hasConnection(level.getBlockState(armPos), Direction.DOWN, level, armPos) ? Link.DOWN : Link.UP;
                }
            } else if (offset != HorizontalOffset.NONE && offset.getOffset().equals(f.getUnitVec3i())) {
                // o braço guarda se está virado para baixo só para avisar o centro, que é quem o desenha
                link = hasConnection(state, Direction.DOWN, level, pos) ? Link.DOWN : Link.UP;
            }
            state = state.setValue(LINKS.get(f), link);
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return withLinks(state, level, pos);
    }

    /** {@code getLightBlock} 0. */
    @Override
    protected int getLightDampening(BlockState state) {
        return 0;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    public enum Link implements StringRepresentable {
        NONE, UP, DOWN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ENGLISH);
        }
    }

    public enum HorizontalOffset implements StringRepresentable {
        NONE, NORTH, SOUTH, EAST, WEST;

        public static HorizontalOffset get(Direction side) {
            return switch (side) {
                case NORTH -> NORTH;
                case SOUTH -> SOUTH;
                case WEST -> WEST;
                case EAST -> EAST;
                default -> throw new IllegalArgumentException("sem braço para " + side);
            };
        }

        public Vec3i getOffset() {
            return switch (this) {
                case NONE -> Vec3i.ZERO;
                case NORTH -> Direction.NORTH.getUnitVec3i();
                case SOUTH -> Direction.SOUTH.getUnitVec3i();
                case EAST -> Direction.EAST.getUnitVec3i();
                case WEST -> Direction.WEST.getUnitVec3i();
            };
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ENGLISH);
        }
    }
}
