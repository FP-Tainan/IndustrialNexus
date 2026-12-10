package net.industrialnexus.steelworks.multiblock;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.InteractionResult;

import java.util.List;

/** As estruturas do Steelworks e o martelo que as forma ({@code MultiblockHandler} do IE). */
public final class SWMultiblocks {
    /** Coqueria: 27 tijolos de coqueria; bate-se no meio da frente ({@code CokeOvenMultiblock}). */
    public static final StoneMultiblock COKE_OVEN = new StoneMultiblock("coke_oven", SWBlocks.COKE_BRICK, SWBlocks.COKE_OVEN,
            3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));
    /** Alto-forno bruto: 27 tijolos refratários ({@code BlastFurnaceMultiblock}). */
    public static final StoneMultiblock CRUDE_BLAST_FURNACE = new StoneMultiblock("crude_blast_furnace", SWBlocks.BLAST_BRICK,
            SWBlocks.CRUDE_BLAST_FURNACE, 3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));

    /** Forno de liga: 8 tijolos de forno de liga, 2×2×2 ({@code AlloySmelterMultiblock}); o gatilho do IE é o bloco de cima, à direita, da frente. */
    public static final StoneMultiblock ALLOY_KILN = new StoneMultiblock("alloy_kiln", SWBlocks.KILN_BRICK, SWBlocks.ALLOY_KILN,
            2, 2, 2, new BlockPos(0, 0, 1), new BlockPos(1, 1, 1));

    /**
     * Alto-forno aprimorado: 27 tijolos refratários reforçados e um funil em cima, no meio
     * ({@code ImprovedBlastfurnaceMultiblock}); o resto da camada de cima é ar.
     */
    public static final StoneMultiblock IMPROVED_BLAST_FURNACE = improved();

    public static final List<StoneMultiblock> ALL = List.of(COKE_OVEN, CRUDE_BLAST_FURNACE, ALLOY_KILN, IMPROVED_BLAST_FURNACE);

    private static StoneMultiblock improved() {
        StoneMultiblock structure = new StoneMultiblock("improved_blast_furnace", SWBlocks.REINFORCED_BLAST_BRICK,
                SWBlocks.IMPROVED_BLAST_FURNACE, 3, 4, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 1 && z == 1) structure.with(new BlockPos(x, 3, z), () -> Blocks.HOPPER);
                else structure.air(new BlockPos(x, 3, z));
            }
        }
        return structure;
    }

    private SWMultiblocks() {}

    /** Martelo do Craft Energy num tijolo: forma a estrutura que tiver ali, se estiver completa. */
    public static void init() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            for (StoneMultiblock structure : ALL) {
                if (structure.tryForm(level, hit.getBlockPos(), hit.getDirection())) return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
    }
}
