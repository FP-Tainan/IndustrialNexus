package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cascalho de escória e areia grossa ({@code SlagGravelBlock} do IE): caem como o cascalho e, debaixo d'água, dão um
 * tique a mais à planta aquática mais alta da coluna em cima delas (a alga cresce mais depressa). O pó que solta ao
 * cair é preto, o padrão de quando o IE não escolhe cor.
 */
public class SlagGravelBlock extends FallingBlock {
    public SlagGravelBlock(Properties properties) {
        super(properties.randomTicks());
    }

    @Override
    public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) {
        return 0xFF000000; // o IE não escolhe cor: fica a padrão, preta
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        BlockState stateAbove = level.getBlockState(above);
        BlockPos topPlant = null;
        while (stateAbove.getFluidState().is(FluidTags.WATER) && stateAbove.getBlock() instanceof BonemealableBlock) {
            topPlant = above;
            above = above.above();
            stateAbove = level.getBlockState(above);
        }
        if (topPlant != null) level.getBlockState(topPlant).randomTick(level, topPlant, random);
    }
}
