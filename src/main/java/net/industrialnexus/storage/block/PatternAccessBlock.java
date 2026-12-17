package net.industrialnexus.storage.block;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.storage.block.entity.PatternAccessBlockEntity;
import net.industrialnexus.storage.menu.PatternAccessMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** O bloco do Terminal de Acesso a Padrões: abre a grade com os padrões de todos os provedores da rede. */
public class PatternAccessBlock extends StorageMachineBlock {
    public PatternAccessBlock(Properties properties, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory) {
        super(properties, factory);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof PatternAccessBlockEntity terminal) {
            serverPlayer.openMenu(new ExtendedMenuProvider<BlockPos>() {
                @Override
                public BlockPos getScreenOpeningData(ServerPlayer opener) {
                    return pos;
                }

                @Override
                public Component getDisplayName() {
                    return getName();
                }

                @Override
                public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                    return new PatternAccessMenu(containerId, inventory, terminal);
                }
            });
        }
        return InteractionResult.SUCCESS;
    }
}
