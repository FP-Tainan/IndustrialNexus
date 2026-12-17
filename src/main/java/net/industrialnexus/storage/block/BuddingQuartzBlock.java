package net.industrialnexus.storage.block;

import net.industrialnexus.storage.registry.ASBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

/**
 * Quartzo Ressonante Brotador: de tempos em tempos faz nascer um broto numa face livre, ou faz crescer o que já está
 * ali, até virar um aglomerado. A cada crescimento há uma chance de o bloco se gastar e virar um bloco de quartzo comum.
 */
public class BuddingQuartzBlock extends Block {
    /** Um tique aleatório em cinco faz crescer, como a ametista. */
    public static final int GROWTH_CHANCE = 5;
    /** Um crescimento em doze gasta o bloco. */
    public static final int DECAY_CHANCE = 12;

    public BuddingQuartzBlock(Properties properties) {
        super(properties.randomTicks());
    }

    /** Os quatro estágios, do broto pequeno ao aglomerado. */
    public static List<Block> stages() {
        return List.of(ASBlocks.SMALL_QUARTZ_BUD.get(), ASBlocks.MEDIUM_QUARTZ_BUD.get(), ASBlocks.LARGE_QUARTZ_BUD.get(), ASBlocks.QUARTZ_CLUSTER.get());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(GROWTH_CHANCE) != 0) return;
        if (grow(level, pos, Direction.getRandom(random)) && random.nextInt(DECAY_CHANCE) == 0) {
            level.setBlockAndUpdate(pos, ASBlocks.RESONANT_QUARTZ_BLOCK.get().defaultBlockState());
        }
    }

    /** Faz nascer ou crescer o broto da face {@code direction}; devolve se algo mudou. */
    public static boolean grow(ServerLevel level, BlockPos pos, Direction direction) {
        BlockPos target = pos.relative(direction);
        BlockState there = level.getBlockState(target);
        List<Block> stages = stages();
        Block next = null;
        if (there.isAir() || (there.is(net.minecraft.world.level.block.Blocks.WATER) && there.getFluidState().isSource())) {
            next = stages.get(0);
        } else {
            int stage = stages.indexOf(there.getBlock());
            if (stage >= 0 && stage < stages.size() - 1 && there.getValue(AmethystClusterBlock.FACING) == direction) next = stages.get(stage + 1);
        }
        if (next == null) return false;
        level.setBlockAndUpdate(target, next.defaultBlockState().setValue(AmethystClusterBlock.FACING, direction)
                .setValue(BlockStateProperties.WATERLOGGED, there.getFluidState().getType() == Fluids.WATER));
        return true;
    }
}
