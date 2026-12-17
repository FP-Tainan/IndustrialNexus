package net.industrialnexus.storage.item;

import net.industrialnexus.storage.AdvancedStorage;
import net.industrialnexus.storage.block.BusBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Chave de Quartzo: num barramento, plano ou emissor, vira a frente para a próxima direção; agachado, em qualquer
 * aparelho do Armazenamento Avançado, desmonta o bloco na hora e solta o que havia dentro.
 */
public class QuartzWrenchItem extends Item {
    public QuartzWrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()) {
            if (!ours(state)) return InteractionResult.PASS;
            if (!level.isClientSide()) level.destroyBlock(pos, true, player);
            return InteractionResult.SUCCESS;
        }
        if (!state.hasProperty(BusBlock.FACING)) return InteractionResult.PASS;
        if (!level.isClientSide()) level.setBlockAndUpdate(pos, state.setValue(BusBlock.FACING, next(state.getValue(BusBlock.FACING))));
        return InteractionResult.SUCCESS;
    }

    /** A direção seguinte, na ordem das seis faces. */
    public static Direction next(Direction facing) {
        return Direction.values()[(facing.ordinal() + 1) % Direction.values().length];
    }

    /** O bloco é do Armazenamento Avançado? (os aparelhos todos moram no pacote deste módulo) */
    private static boolean ours(BlockState state) {
        return state.getBlock().getClass().getName().startsWith("net.industrialnexus.storage.")
                || net.industrialnexus.storage.registry.ASBlocks.BLOCKS.getEntries().stream().anyMatch(entry -> entry.get() == state.getBlock());
    }
}
