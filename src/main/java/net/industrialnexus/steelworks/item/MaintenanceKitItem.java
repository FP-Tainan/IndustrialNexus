package net.industrialnexus.steelworks.item;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.steelworks.menu.MaintenanceKitMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Kit de manutenção ({@code MaintenanceKitItem}): usado na mão, abre a prancheta de bolso, para montar e ajustar as
 * ferramentas longe da bancada. Tem 50 usos.
 */
public class MaintenanceKitItem extends Item {
    public MaintenanceKitItem(Properties properties) {
        super(properties.durability(50));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) open(serverPlayer, hand);
        return InteractionResult.SUCCESS;
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack kit = player.getItemInHand(hand);
        player.openMenu(new ExtendedMenuProvider<InteractionHand>() {
            @Override
            public InteractionHand getScreenOpeningData(ServerPlayer opener) {
                return hand;
            }

            @Override
            public Component getDisplayName() {
                return kit.getHoverName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return new MaintenanceKitMenu(containerId, inventory, hand);
            }
        });
    }
}
