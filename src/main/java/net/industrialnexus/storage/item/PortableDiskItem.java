package net.industrialnexus.storage.item;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.menu.PortableDiskMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;

/**
 * Disco Portátil: um disco com tela. Usado na mão, abre o terminal em cima do que ele mesmo guarda, sem rede. Guarda a
 * metade de um disco comum do mesmo tamanho, e também serve na Baia de Discos como qualquer disco.
 */
public class PortableDiskItem extends DiskItem {
    public PortableDiskItem(Properties properties, int kilo) {
        super(properties, kilo);
    }

    @Override
    public long capacity() {
        return super.capacity() / 2;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        Component title = getName(player.getItemInHand(hand));
        serverPlayer.openMenu(new ExtendedMenuProvider<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer opener) {
                return BlockPos.ZERO;
            }

            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return new PortableDiskMenu(containerId, inventory, hand);
            }
        });
        return InteractionResult.SUCCESS;
    }
}
