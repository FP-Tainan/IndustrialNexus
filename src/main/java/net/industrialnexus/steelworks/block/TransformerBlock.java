package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.TransformerBlockEntity;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Transformador ({@code TransformerBlockEntity} do IE) e o de alta tensão: três blocos de altura, virado para onde o
 * jogador olhava. Os fios prendem nos dois isoladores do topo; o block entity fica só no bloco de baixo.
 * {@code mirrored} troca de lado o isolador alto, conforme o lado em que entrou o fio da tensão maior.
 */
public class TransformerBlock extends Block implements EntityBlock, WireConnectable.Part {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    public static final BooleanProperty MIRRORED = BooleanProperty.create("mirrored");

    private final boolean hv;
    private final Map<Direction, VoxelShape> topShapes = new EnumMap<>(Direction.class);
    private final Map<Direction, VoxelShape> topShapesMirrored = new EnumMap<>(Direction.class);

    public TransformerBlock(boolean hv, Properties properties) {
        super(properties);
        this.hv = hv;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(MIRRORED, false));
        double low = TransformerBlockEntity.lowerOffset(hv), high = TransformerBlockEntity.higherOffset(hv);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (boolean mirrored : new boolean[]{false, true}) {
                VoxelShape shape = Shapes.empty();
                for (AABB box : new AABB[]{new AABB(0.0, 0.0, 0.3125, 0.375, low, 0.6875), new AABB(0.625, 0.0, 0.3125, 1.0, high, 0.6875)}) {
                    // como no IE: o espelho entra quando o estado não está espelhado
                    shape = Shapes.joinUnoptimized(shape, Shapes.create(withFacingAndMirror(box, facing, !mirrored)), BooleanOp.OR);
                }
                (mirrored ? this.topShapesMirrored : this.topShapes).put(facing, shape.optimize());
            }
        }
    }

    public boolean hv() {
        return this.hv;
    }

    /** {@code CachedShapesWithTransform.withFacingAndMirror}: espelha em x e gira em volta do centro. */
    private static AABB withFacingAndMirror(AABB in, Direction facing, boolean mirror) {
        AABB box = mirror ? new AABB(1.0 - in.minX, in.minY, in.minZ, 1.0 - in.maxX, in.maxY, in.maxZ) : in;
        double ax = box.minX - 0.5, az = box.minZ - 0.5, bx = box.maxX - 0.5, bz = box.maxZ - 0.5;
        return switch (facing) {
            case SOUTH -> new AABB(-ax + 0.5, box.minY, -az + 0.5, -bx + 0.5, box.maxY, -bz + 0.5);
            case EAST -> new AABB(-az + 0.5, box.minY, ax + 0.5, -bz + 0.5, box.maxY, bx + 0.5);
            case WEST -> new AABB(az + 0.5, box.minY, -ax + 0.5, bz + 0.5, box.maxY, -bx + 0.5);
            default -> box;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, MIRRORED);
    }

    @Override
    public BlockPos wireMaster(BlockPos pos, BlockState state) {
        return pos.below(state.getValue(PART));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        for (int i = 1; i <= 2; i++) {
            BlockPos above = pos.above(i);
            if (above.getY() > level.getMaxY() || !level.getBlockState(above).canBeReplaced(context)) return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        for (int i = 1; i <= 2; i++) level.setBlock(pos.above(i), state.setValue(PART, i), Block.UPDATE_ALL);
        CraftEnergyApi.markChanged(level, pos);
    }

    /** Uma parte saiu: as outras saem também, sem derrubar nada (só a quebrada dá o item). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos bottom = pos.below(state.getValue(PART));
        for (int i = 0; i <= 2; i++) {
            BlockPos other = bottom.above(i);
            if (other.equals(pos)) continue;
            BlockState there = level.getBlockState(other);
            if (there.is(this) && there.getValue(PART) == i && there.getValue(FACING) == state.getValue(FACING)) {
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighborsAt(other, this);
            }
        }
        CraftEnergyApi.markChanged(level, bottom);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CEItems.CUTTER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return ConnectorBlock.cutWires(stack, level, wireMaster(pos, state), player);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(PART) != 2) return Shapes.block();
        return (state.getValue(MIRRORED) ? this.topShapesMirrored : this.topShapes).get(state.getValue(FACING));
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
        return state.getValue(PART) == 0 ? new TransformerBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(PART) != 0) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof TransformerBlockEntity transformer) transformer.serverTick((ServerLevel) tickLevel);
        };
    }
}
