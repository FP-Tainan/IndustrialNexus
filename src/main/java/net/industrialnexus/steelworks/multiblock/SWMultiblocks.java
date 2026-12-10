package net.industrialnexus.steelworks.multiblock;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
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

    public static final List<StoneMultiblock> ALL = List.of(COKE_OVEN, CRUDE_BLAST_FURNACE);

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
