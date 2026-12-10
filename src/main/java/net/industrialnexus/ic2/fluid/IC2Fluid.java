package net.industrialnexus.ic2.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

/**
 * Fluido do IC2 no mundo: espalha como a água, mas não forma fonte infinita.
 *
 * <p>Na 26.4 o fluido é um objeto só: parado e escorrendo são estados dele ({@link #SOURCE} e {@link #LEVEL}).
 * Balde, som de coleta e resistência a explosão vêm do {@code Fluid.Properties} montado no registro.
 */
public class IC2Fluid extends FlowingFluid {
    protected final IC2Fluids.Entry entry;

    public IC2Fluid(IC2Fluids.Entry entry, Properties properties) {
        super(properties);
        this.entry = entry;
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, blockEntity);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return 4;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return 1;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 5;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
        return direction == Direction.DOWN && !other.is(this);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return this.entry.block().get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
}
