package net.industrialnexus.storage.menu;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.disk.DiskInventory;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.registry.ASMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * O terminal aberto por um Disco Portátil. Para o cliente é o terminal comum (mesmo tipo e mesma tela); no servidor a
 * grade mostra e mexe no próprio disco que está na mão, sem rede nenhuma: não há fabricação nem fluidos. Fecha se o
 * disco sair da mão.
 */
public class PortableDiskMenu extends TerminalMenu {
    private final InteractionHand hand;
    private final ItemStack disk;
    private final DiskInventory inventory;

    public PortableDiskMenu(int containerId, Inventory inventory, InteractionHand hand) {
        super(ASMenus.TERMINAL.get(), containerId, inventory, BlockPos.ZERO, ROWS, INVENTORY_Y);
        this.hand = hand;
        this.disk = inventory.player.getItemInHand(hand);
        this.inventory = new DiskInventory(this.disk, () -> {});
    }

    @Override
    protected @Nullable StorageNetwork network() {
        return null;
    }

    @Override
    protected boolean sourceOnline() {
        return true;
    }

    @Override
    protected Map<ItemVariant, Long> sourceContents() {
        return this.inventory.items();
    }

    /** O próprio disco não entra nele, nem outro disco com coisa dentro. */
    @Override
    protected long sourceInsert(ItemVariant variant, long amount, boolean simulate) {
        ItemStack sample = variant.toStack();
        if (sample.getItem() == this.disk.getItem() || DiskItem.isFilledDisk(sample)) return 0;
        return this.inventory.insert(variant, amount, simulate);
    }

    @Override
    protected long sourceExtract(ItemVariant variant, long amount, boolean simulate) {
        return this.inventory.extract(variant, amount, simulate);
    }

    @Override
    public boolean stillValid(Player viewer) {
        return viewer.getItemInHand(this.hand) == this.disk && !this.disk.isEmpty();
    }
}
