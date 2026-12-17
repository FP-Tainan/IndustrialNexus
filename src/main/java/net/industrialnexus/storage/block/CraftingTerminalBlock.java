package net.industrialnexus.storage.block;

import net.industrialnexus.storage.menu.CraftingTerminalMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Terminal de Fabricação: o terminal de armazenamento com uma bancada 3 × 3 que se reabastece da rede. */
public class CraftingTerminalBlock extends StorageTerminalBlock {
    public CraftingTerminalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory, BlockPos pos) {
        return new CraftingTerminalMenu(containerId, inventory, pos);
    }
}
