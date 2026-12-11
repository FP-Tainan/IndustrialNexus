package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Quadro de interruptores de redstone ({@code HorizontalFacingEntityBlock} com {@code RedstoneSwitchboardBlockEntity}):
 * virado para um dos quatro lados, com os dois bornes de fio em cima. A chave de fenda abre a tela das ligações; o
 * alicate tira os fios.
 */
public class RedstoneSwitchboardBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Definido pelo cliente: abre a tela das ligações ({@code openTileScreen}). */
    public static Consumer<RedstoneSwitchboardBlockEntity> configScreen = entity -> {
    };
    /** {@code SHAPES}: a caixa e os dois bornes, girados para a frente ({@code ShapeUtils.transformAABB}). */
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        AABB[] boxes = {new AABB(0.125, 0.0, 0.0, 0.875, 0.75, 0.375), new AABB(0.1875, 0.75, 0.0625, 0.4375, 1.0, 0.3125),
                new AABB(0.5625, 0.75, 0.0625, 0.8125, 1.0, 0.3125)};
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (AABB box : boxes) shape = Shapes.or(shape, Shapes.create(transform(box, facing)));
            SHAPES.put(facing, shape.optimize());
        }
    }

    public RedstoneSwitchboardBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** {@code ShapeUtils.transformAABB}: gira a caixa em volta do meio do bloco, do norte para {@code facing}. */
    private static AABB transform(AABB box, Direction facing) {
        Vec3 a = rotate(new Vec3(box.minX - 0.5, box.minY - 0.5, box.minZ - 0.5), facing);
        Vec3 b = rotate(new Vec3(box.maxX - 0.5, box.maxY - 0.5, box.maxZ - 0.5), facing);
        return new AABB(a.x + 0.5, a.y + 0.5, a.z + 0.5, b.x + 0.5, b.y + 0.5, b.z + 0.5);
    }

    private static Vec3 rotate(Vec3 in, Direction to) {
        return switch (to) {
            case SOUTH -> new Vec3(-in.x, in.y, -in.z);
            case EAST -> new Vec3(-in.z, in.y, in.x);
            case WEST -> new Vec3(in.z, in.y, -in.x);
            default -> in;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** {@code HORIZONTAL_PREFER_SIDE}: clicado num lado, as costas no bloco clicado; no chão ou no teto, para onde o jogador olha. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        return defaultBlockState().setValue(FACING, side.getAxis() != Direction.Axis.Y ? side.getOpposite() : context.getHorizontalDirection());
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
        if (level.isClientSide() && level.getBlockEntity(pos) instanceof RedstoneSwitchboardBlockEntity board) configScreen.accept(board);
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
        return new RedstoneSwitchboardBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof RedstoneSwitchboardBlockEntity board && tickLevel instanceof ServerLevel server) board.serverTick(server);
        };
    }
}
