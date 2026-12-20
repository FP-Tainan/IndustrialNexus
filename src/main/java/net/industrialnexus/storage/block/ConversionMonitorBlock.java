package net.industrialnexus.storage.block;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Monitor de Conversão: o Monitor de Armazenamento com as mãos na rede. Sem amostra, o primeiro item clicado vira a
 * amostra. Com amostra, clicar com um item guarda a pilha da mão na rede; de mão vazia, tira uma pilha da amostra;
 * agachado e de mão vazia, limpa.
 */
public class ConversionMonitorBlock extends StorageMonitorBlock {
    public ConversionMonitorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof StorageMonitorBlockEntity monitor)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (monitor.sample().isEmpty()) {
            monitor.setSample(stack);
        } else {
            stack.shrink(deposit(level, pos, stack));
            monitor.refresh();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof StorageMonitorBlockEntity monitor)) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            monitor.setSample(ItemStack.EMPTY);
            return InteractionResult.SUCCESS;
        }
        ItemStack taken = withdraw(level, pos, monitor.sample());
        if (!taken.isEmpty()) {
            if (!player.getInventory().add(taken)) net.minecraft.world.level.block.Block.popResource(level, player.blockPosition(), taken);
            monitor.refresh();
        }
        return InteractionResult.SUCCESS;
    }

    /** Guarda a pilha na rede do monitor; devolve quantos itens entraram. */
    public static int deposit(Level level, BlockPos pos, ItemStack stack) {
        StorageNetwork network = StorageNetworks.find(level, pos);
        if (network == null || !network.online() || stack.isEmpty()) return 0;
        return (int) network.insert(ItemVariant.of(stack), stack.getCount(), false);
    }

    /** Tira da rede até uma pilha do item de amostra. */
    public static ItemStack withdraw(Level level, BlockPos pos, ItemStack sample) {
        StorageNetwork network = StorageNetworks.find(level, pos);
        if (network == null || !network.online() || sample.isEmpty()) return ItemStack.EMPTY;
        long taken = network.extract(ItemVariant.of(sample), sample.getMaxStackSize(), false);
        return taken <= 0 ? ItemStack.EMPTY : sample.copyWithCount((int) taken);
    }
}
