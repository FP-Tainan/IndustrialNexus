package net.industrialnexus.storage.menu;

import net.industrialnexus.storage.item.WirelessTerminalItem;
import net.industrialnexus.storage.registry.ASMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/**
 * O menu do terminal aberto pelo Terminal Sem Fio. Para o cliente é o terminal comum (mesmo tipo e mesma tela); só o
 * servidor sabe a diferença: ele fecha quando o jogador sai do alcance, troca de dimensão ou solta o aparelho.
 */
public class WirelessTerminalMenu extends TerminalMenu {
    public WirelessTerminalMenu(int containerId, Inventory inventory, BlockPos accessPoint) {
        super(ASMenus.TERMINAL.get(), containerId, inventory, accessPoint, ROWS, INVENTORY_Y);
    }

    @Override
    public boolean stillValid(Player viewer) {
        return WirelessTerminalItem.holdsLinkedTo(viewer, this.pos) && WirelessTerminalItem.reaches(viewer, this.pos);
    }
}
