package net.industrialnexus.storage.item;

import net.industrialnexus.storage.registry.ASBlocks;
import net.industrialnexus.storage.registry.ASItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Faca de Corte: clicada num bloco de quartzo, corta o bloco de volta em quatro cristais (Bloco de Quartzo Ressonante
 * em Quartzo Ressonante, Bloco de Quartzo comum em Quartzo do Nether). Cinquenta cortes.
 */
public class CuttingKnifeItem extends Item {
    public static final int USES = 50;

    public CuttingKnifeItem(Properties properties) {
        super(properties.durability(USES));
    }

    /** O que sai do corte deste bloco, ou vazio se a faca não corta. */
    public static ItemStack cut(BlockState state) {
        if (state.is(ASBlocks.RESONANT_QUARTZ_BLOCK.get())) return new ItemStack(ASItems.RESONANT_QUARTZ.get(), 4);
        if (state.is(Blocks.QUARTZ_BLOCK)) return new ItemStack(net.minecraft.world.item.Items.QUARTZ, 4);
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack pieces = cut(level.getBlockState(pos));
        if (pieces.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        Block.popResource(level, pos, pieces);
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6F, 1.4F);
        if (context.getPlayer() != null) context.getItemInHand().hurtAndBreak(1, context.getPlayer(), context.getHand());
        return InteractionResult.SUCCESS;
    }
}
