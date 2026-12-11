package net.industrialnexus.steelworks.block.deco;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Escada de passarela ({@code CatwalkStairsBlock} do IE): dois degraus de meio bloco, subindo para onde o jogador olhava
 * ao pô-la, com grade à esquerda e à direita.
 */
public class CatwalkStairsBlock extends CatwalkBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty RAILING_LEFT = BooleanProperty.create("railing_left");
    public static final BooleanProperty RAILING_RIGHT = BooleanProperty.create("railing_right");
    private static final Map<Integer, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public CatwalkStairsBlock(boolean dyeable, Properties properties) {
        super(dyeable, properties);
    }

    @Override
    protected BlockState initialState(BlockState state) {
        return state.setValue(FACING, Direction.NORTH).setValue(RAILING_LEFT, false).setValue(RAILING_RIGHT, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DYE, WATERLOGGED, FACING, RAILING_LEFT, RAILING_RIGHT);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(FACING, context.getHorizontalDirection());
    }

    /** Agachado, o martelo põe ou tira a grade do lado (esquerdo ou direito, de quem sobe) do ponto clicado. */
    @Override
    public InteractionResult useHammer(BlockState state, Level level, BlockPos pos, Player player, Vec3 clicked) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        Vec3 hit = clicked.subtract(Vec3.atCenterOf(pos));
        BooleanProperty railing = switch (state.getValue(FACING)) {
            case SOUTH -> hit.x < 0 ? RAILING_RIGHT : RAILING_LEFT;
            case WEST -> hit.z < 0 ? RAILING_RIGHT : RAILING_LEFT;
            case EAST -> hit.z < 0 ? RAILING_LEFT : RAILING_RIGHT;
            default -> hit.x < 0 ? RAILING_LEFT : RAILING_RIGHT;
        };
        if (!level.isClientSide()) level.setBlock(pos, state.setValue(railing, !state.getValue(railing)), Block.UPDATE_ALL);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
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
        Direction facing = state.getValue(FACING);
        boolean left = state.getValue(RAILING_LEFT), right = state.getValue(RAILING_RIGHT);
        int key = facing.get2DDataValue() * 8 + (left ? 1 : 0) + (right ? 2 : 0) + (collision ? 4 : 0);
        return SHAPES.computeIfAbsent(key, k -> {
            List<AABB> boxes = new ArrayList<>();
            boxes.add(turn(new AABB(0, 0, 0.5, 1, 0.125, 1), facing));
            boxes.add(turn(new AABB(0, 0.5, 0, 1, 0.625, 0.5), facing));
            double height = collision ? 1.5 : 1.0;
            if (left) {
                boxes.add(turn(new AABB(0, 0, 0.5, 0.0625, height, 1), facing));
                boxes.add(turn(new AABB(0, 0.5, 0, 0.0625, height + 0.5, 0.5), facing));
            }
            if (right) {
                boxes.add(turn(new AABB(0.9375, 0, 0.5, 1, height, 1), facing));
                boxes.add(turn(new AABB(0.9375, 0.5, 0, 1, height + 0.5, 0.5), facing));
            }
            return join(boxes);
        });
    }

    /** {@code ShapeUtils.transformAABB}: a caixa desenhada para o norte, girada em volta do meio do bloco. */
    private static AABB turn(AABB box, Direction facing) {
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
}
