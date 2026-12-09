package net.industrialnexus.machines.machine.world;

import net.industrialnexus.energy.content.CEBlocks;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Látex por tronco do extrator de fluido de árvore ({@code RecipeHandlers.loadWoodToLatexEntries}): tronco de
 * borracha 4 CL, acácia 3, carvalho escuro 2, qualquer outro tronco 1, a cada 5 ticks.
 */
public final class ExtractorEntries {
    /** Chance por extração de avançar a rachadura do tronco; na 8ª o tronco some. */
    public static final double BREAK_CHANCE = 0.005;

    private ExtractorEntries() {}

    public static int latexPerExtraction(BlockState state) {
        Block block = state.getBlock();
        if (block == CEBlocks.RUBBER_LOG.get()) return 4;
        if (!state.is(BlockTags.LOGS)) return 0;
        if (block == Blocks.ACACIA_LOG || block == Blocks.ACACIA_WOOD) return 3;
        if (block == Blocks.DARK_OAK_LOG || block == Blocks.DARK_OAK_WOOD) return 2;
        return 1;
    }
}
