package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.SirenBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Sirene de alerta ({@code AnyFacingEntityBlock} com o {@code SirenBlockEntity} do IE). A frente aponta para onde o
 * jogador olhava ({@code PISTON_LIKE_NO_DOWN}): de pé no chão (ou num poste) quando ele olhava para baixo, presa na
 * parede que ele olhava nos outros casos. A chave de fenda abre a tela do canal e do som; o alicate tira os fios.
 */
public class SirenBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Definido pelo cliente: abre a tela da chave de fenda ({@code openTileScreen("siren")}). */
    public static Consumer<SirenBlockEntity> configScreen = entity -> {
    };
    private static final List<AABB> BASE_SHAPE = List.of(new AABB(0.0, 0.25, 0.25, 1.0, 0.75, 0.75),
            new AABB(0.25, 0.25, 0.25, 0.75, 0.75, 1.0), new AABB(0.3125, 0.75, 0.3125, 0.6875, 1.0, 0.6875));
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            List<AABB> boxes = new ArrayList<>(BASE_SHAPE);
            if (facing.getAxis() == Direction.Axis.Y) {
                boxes.add(new AABB(0.3125, 0.0, 0.3125, 0.6875, 0.25, 0.6875));
                boxes.add(new AABB(0.25, 0.25, 0.0, 0.75, 0.75, 0.25));
            } else {
                boxes.add(new AABB(0.3125, 0.1875, 0.0, 0.6875, 0.6875, 0.25));
            }
            VoxelShape shape = Shapes.empty();
            for (AABB box : boxes) shape = Shapes.or(shape, Shapes.create(facing.getAxis() == Direction.Axis.Y ? box : turn(box, facing)));
            SHAPES.put(facing, shape.optimize());
        }
    }

    public SirenBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    /** {@code ShapeUtils.transformAABB}: a caixa desenhada para o norte, girada em volta do meio do bloco. */
    private static AABB turn(AABB box, Direction facing) {
        double[] a = turn(box.minX - 0.5, box.minZ - 0.5, facing), b = turn(box.maxX - 0.5, box.maxZ - 0.5, facing);
        return new AABB(a[0] + 0.5, box.minY, a[1] + 0.5, b[0] + 0.5, box.maxY, b[1] + 0.5);
    }

    private static double[] turn(double x, double z, Direction facing) {
        return switch (facing) {
            case SOUTH -> new double[]{-x, -z};
            case EAST -> new double[]{-z, x};
            case WEST -> new double[]{z, -x};
            default -> new double[]{x, z};
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction looking = context.getNearestLookingDirection();
        return defaultBlockState().setValue(FACING, looking == Direction.DOWN ? Direction.UP : looking);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.is(CEItems.CUTTER.get())) return ConnectorBlock.cutWires(stack, level, pos, player);
        if (!stack.is(SWItems.SCREWDRIVER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide() && level.getBlockEntity(pos) instanceof SirenBlockEntity siren) configScreen.accept(siren);
        return InteractionResult.SUCCESS;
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
        return new SirenBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof SirenBlockEntity siren && tickLevel instanceof ServerLevel server) siren.serverTick(server);
        };
    }
}
