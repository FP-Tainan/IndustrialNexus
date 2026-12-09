package net.industrialnexus.machines.fluid;

import net.industrialnexus.machines.registry.IMEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Slime rosa no mundo: a fonte, com o tempo, some e vira um slime rosa. */
public class PinkSlimeFluidBlock extends IMFluidBlock {
    public PinkSlimeFluidBlock(IMFluids.Entry entry, Properties properties) {
        super(entry, properties);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getFluidState().isSource()) return;
        // removeBlock recolocaria o próprio fluido (ele usa o estado de fluido do bloco)
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        IMEntities.PINK_SLIME.get().spawn(level, pos, EntitySpawnReason.TRIGGERED);
    }
}
