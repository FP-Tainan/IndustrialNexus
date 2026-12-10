package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.menu.CraftingTableMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela da bancada de trabalho do engenheiro ({@code CraftingTableScreen}): mais alta, com os espaços de guardar. */
public class CraftingTableScreen extends SWScreen<CraftingTableMenu> {
    public CraftingTableScreen(CraftingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "craftingtable", 176, 210);
        this.inventoryLabelY = 210 - 91;
    }
}
