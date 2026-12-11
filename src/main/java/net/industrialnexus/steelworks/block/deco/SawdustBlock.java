package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * O piso de serragem ({@code SawdustBlock} do IE): camadas como a neve, mas nove, a primeira com 1 px e as outras de 2
 * em 2; a de nove é o bloco cheio. A colisão é a da camada de baixo (uma camada só não segura nada). Só fica em cima de
 * face cheia ou de outra serragem completa; queima depressa (60 e 60).
 */
public class SawdustBlock extends Block {
    public static final int MAX_LAYER = 9;
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, MAX_LAYER);
    private static final VoxelShape[] SHAPES = new VoxelShape[MAX_LAYER + 1];

    static {
        SHAPES[0] = Shapes.empty();
        for (int layer = 1; layer <= MAX_LAYER; layer++) {
            SHAPES[layer] = layer == MAX_LAYER ? Shapes.block() : Shapes.box(0.0, 0.0, 0.0, 1.0, 0.0625 + 0.125 * (layer - 1), 1.0);
        }
    }

    public SawdustBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(LAYERS, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.LAND && state.getValue(LAYERS) < 5;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LAYERS)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LAYERS) - 1];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return Block.isFaceFull(below.getCollisionShape(level, pos.below()), Direction.UP)
                || below.getBlock() == this && below.getValue(LAYERS) == MAX_LAYER;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        int layers = state.getValue(LAYERS);
        if (context.getItemInHand().getItem() != this.asItem() || layers >= MAX_LAYER) return layers == 1;
        return !context.replacingClickedOnBlock() || context.getClickedFace() == Direction.UP;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState there = context.getLevel().getBlockState(context.getClickedPos());
        return there.getBlock() == this ? there.setValue(LAYERS, Math.min(MAX_LAYER, there.getValue(LAYERS) + 1)) : super.getStateForPlacement(context);
    }
}
