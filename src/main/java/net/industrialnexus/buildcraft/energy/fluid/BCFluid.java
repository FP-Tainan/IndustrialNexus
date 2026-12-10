package net.industrialnexus.buildcraft.energy.fluid;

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
 * Fluido do petróleo no mundo. Viscosidade e espalhamento vêm do BuildCraft: o petróleo e o resíduo
 * andam devagar e pouco; os combustíveis leves correm como água. Não formam fonte infinita.
 *
 * <p>Na 26.4 o fluido é um objeto só: parado e escorrendo são estados dele ({@link #SOURCE} e {@link #LEVEL}).
 * Balde, som de coleta e resistência a explosão vêm do {@code Fluid.Properties} montado no registro.
 */
public class BCFluid extends FlowingFluid {
    protected final BCFluids.Entry entry;

    public BCFluid(BCFluids.Entry entry, Properties properties) {
        super(properties);
        this.entry = entry;
    }

    public BCFluids.Entry entry() {
        return this.entry;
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
        return this.entry.kind().spread >= 8 ? 4 : 2;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return this.entry.kind().spread >= 7 ? 1 : 2;
    }

    /** Água = 5 ticks; petróleo (viscosidade 2.000) = 10; resíduo (4.000) = 20. */
    @Override
    public int getTickDelay(LevelReader level) {
        return Math.clamp(this.entry.kind().viscosity / 200, 2, 30);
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
