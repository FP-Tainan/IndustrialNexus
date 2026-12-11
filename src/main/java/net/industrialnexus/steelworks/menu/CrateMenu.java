package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.CrateBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/** Tela do caixote ({@code CrateMenu} do IE): as 27 casas em três linhas e o inventário embaixo. O nome vem da tela. */
public class CrateMenu extends SWMenu {
    private final Container container;

    /** Lado do cliente. */
    public CrateMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, pos, new SimpleContainer(CrateBlockEntity.CONTAINER_SIZE));
    }

    public CrateMenu(int containerId, Inventory inventory, CrateBlockEntity crate) {
        this(containerId, inventory, crate.getBlockPos(), crate);
    }

    /** O carrinho com caixote abre a mesma tela, com ele mesmo como recipiente. */
    public CrateMenu(int containerId, Inventory inventory, BlockPos pos, Container container) {
        super(SWMenus.CRATE.get(), containerId, pos);
        this.container = container;
        container.startOpen(inventory.player);
        for (int i = 0; i < CrateBlockEntity.CONTAINER_SIZE; i++) {
            addMachineSlot(container, i, 8 + i % 9 * 18, 18 + i / 9 * 18, CrateBlockEntity::allowed);
        }
        addPlayerInventory(inventory, 8, 87);
    }

    /** {@code receiveMessageFromScreen}: o nome escrito no alto da tela. */
    public void rename(String name) {
        if (this.container instanceof CrateBlockEntity crate) crate.rename(name);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }
}
