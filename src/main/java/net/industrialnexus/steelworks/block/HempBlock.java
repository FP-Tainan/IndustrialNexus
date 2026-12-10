package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cânhamo industrial ({@code HempBlock} do IE): cinco idades e, depois da última, cresce uma metade de cima, que
 * só fica de pé sobre um pé maduro. A metade de cima não recebe tique aleatório.
 */
public class HempBlock extends CropBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_4;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape[] SHAPES = {
            Block.box(0, 0, 0, 16, 6, 16),
            Block.box(0, 0, 0, 16, 10, 16),
            Block.box(0, 0, 0, 16, 14, 16),
            Shapes.block(),
            Shapes.block()
    };

    public HempBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, HALF);
    }

    @Override
    protected IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return 4;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return SWItems.HEMP_SEEDS.get();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState below = level.getBlockState(pos.below());
            return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER && isMaxAge(below);
        }
        return super.canSurvive(state, level, pos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? Shapes.block() : SHAPES[getAge(state)];
    }

    private boolean canGrowTop(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER && level.isEmptyBlock(pos.above());
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos, 0) < 9) return;
        int age = getAge(state);
        boolean notMaxAge = age < getMaxAge();
        boolean canGrowTop = canGrowTop(level, pos, state);
        if (!notMaxAge && !canGrowTop) return;
        float speed = getGrowthSpeed(this, level, pos);
        if (random.nextInt((int) (25.0F / speed) + 1) != 0) return;
        if (notMaxAge) {
            level.setBlock(pos, getStateForAge(age + 1), Block.UPDATE_CLIENTS);
        } else {
            level.setBlockAndUpdate(pos.above(), upper());
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return (!isMaxAge(state) && state.getValue(HALF) == DoubleBlockHalf.LOWER) || canGrowTop(level, pos, state);
    }

    @Override
    public void growCrops(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) return;
        int newAge = getAge(state) + getBonemealAgeIncrease(level);
        boolean growTop = false;
        if (newAge > getMaxAge()) {
            newAge = getMaxAge();
            growTop = canGrowTop(level, pos, state);
        }
        level.setBlock(pos, getStateForAge(newAge), Block.UPDATE_CLIENTS);
        if (growTop) level.setBlockAndUpdate(pos.above(), upper());
    }

    private BlockState upper() {
        return getStateForAge(getMaxAge()).setValue(HALF, DoubleBlockHalf.UPPER);
    }
}
