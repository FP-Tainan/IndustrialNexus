package net.industrialnexus.steelworks.block;

import java.util.function.BiFunction;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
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

/**
 * Prancheta do engenheiro ({@code DeskBlock}): dois blocos lado a lado, o mestre à esquerda de quem olha para a frente
 * e a outra metade ({@code dummy}) à direita. A frente é para onde o jogador olhava ao pôr; a metade nova vai para o
 * lado do bloco em que se clicou, ou para o outro se aquele estiver ocupado. A bancada de circuitos é a mesma mesa, com
 * outra entidade no mestre.
 */
public class WorkbenchBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty DUMMY = BooleanProperty.create("dummy");

    /** Tampo inteiro e o corpo um pouco recuado, como no IE; [metade][giro a partir do norte]. */
    private static final VoxelShape[][] SHAPES = new VoxelShape[2][4];

    static {
        for (int dummy = 0; dummy < 2; dummy++) {
            double xMin = dummy == 1 ? 0.0 : 0.0625;
            for (int turn = 0; turn < 4; turn++) {
                SHAPES[dummy][turn] = Shapes.or(box(turn, 0.0, 0.8125, 0.0, 1.0, 1.0, 1.0),
                        box(turn, xMin, 0.0, 0.0625, xMin + 0.9375, 0.8125, 0.9375));
            }
        }
    }

    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;

    public WorkbenchBlock(Properties properties) {
        this(properties, WorkbenchBlockEntity::new);
    }

    public WorkbenchBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory) {
        super(properties);
        this.factory = factory;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DUMMY, false));
    }

    /** Caixa do IE (vista com a frente ao norte) girada {@code turn} quartos de volta no sentido do relógio. */
    private static VoxelShape box(int turn, double x0, double y0, double z0, double x1, double y1, double z1) {
        for (int i = 0; i < turn; i++) {
            double nx0 = 1 - z1, nx1 = 1 - z0, nz0 = x0, nz1 = x1;
            x0 = nx0;
            x1 = nx1;
            z0 = nz0;
            z1 = nz1;
        }
        return Shapes.box(x0, y0, z0, x1, y1, z1);
    }

    /** Quartos de volta do norte até {@code facing}, no sentido do relógio. */
    static int turns(Direction facing) {
        return switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DUMMY);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(DUMMY) ? 1 : 0][turns(state.getValue(FACING))];
    }

    /** A outra metade: o mestre tem a sua à direita ({@code getClockWise}), a outra metade o seu à esquerda. */
    public static BlockPos otherHalf(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING).getClockWise(), state.getValue(DUMMY) ? -1 : 1);
    }

    public static BlockPos masterPos(BlockPos pos, BlockState state) {
        return state.getValue(DUMMY) ? otherHalf(pos, state) : pos;
    }

    public static @Nullable WorkbenchBlockEntity master(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(masterPos(pos, state)) instanceof WorkbenchBlockEntity workbench ? workbench : null;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos pos = context.getClickedPos();
        // getDeskDummyOffset: a metade nova vai para o lado do bloco em que se clicou (o IE compara a coordenada
        // absoluta do clique com 0,5; aqui a relativa, que é o que a conta quer)
        double along = facing.getAxis() == Direction.Axis.X ? context.getClickLocation().z - pos.getZ() : context.getClickLocation().x - pos.getX();
        Direction side = facing.getAxis() == Direction.Axis.X
                ? (along < 0.5 ? Direction.NORTH : Direction.SOUTH)
                : (along < 0.5 ? Direction.WEST : Direction.EAST);
        if (!free(context, side)) side = side.getOpposite();
        if (!free(context, side)) return null;
        // a metade nova fica à direita: o bloco clicado é o mestre; à esquerda: o clicado é a outra metade
        return defaultBlockState().setValue(FACING, facing).setValue(DUMMY, side != facing.getClockWise());
    }

    private static boolean free(BlockPlaceContext context, Direction side) {
        BlockPos other = context.getClickedPos().relative(side);
        return context.getLevel().getBlockState(other).canBeReplaced(BlockPlaceContext.at(context, other, side));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) level.setBlock(otherHalf(pos, state), state.setValue(DUMMY, !state.getValue(DUMMY)), Block.UPDATE_ALL);
    }

    /** Uma metade saiu: a outra sai também, sem derrubar nada (só a quebrada dá o item). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos other = otherHalf(pos, state);
        BlockState there = level.getBlockState(other);
        if (there.is(this) && there.getValue(FACING) == state.getValue(FACING) && there.getValue(DUMMY) != state.getValue(DUMMY)) {
            level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(masterPos(pos, state)) instanceof MenuProvider master)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(master);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** Espelhada, a metade da direita passa para a esquerda: as duas trocam de papel. */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(DUMMY, !state.getValue(DUMMY));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(DUMMY) ? null : this.factory.apply(pos, state);
    }
}
