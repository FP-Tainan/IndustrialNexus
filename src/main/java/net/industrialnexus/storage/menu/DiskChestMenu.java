package net.industrialnexus.storage.menu;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.block.entity.DiskChestBlockEntity;
import net.industrialnexus.storage.disk.DiskInventory;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.registry.ASMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * O terminal aberto por um Baú de Disco. Para o cliente é o terminal comum; no servidor a grade mostra e mexe no disco
 * que está no baú, sem rede. Fecha se o disco for tirado ou o jogador se afastar.
 */
public class DiskChestMenu extends TerminalMenu {
    private final DiskChestBlockEntity chest;
    private final ItemStack disk;
    private final DiskInventory inventory;

    public DiskChestMenu(int containerId, Inventory inventory, DiskChestBlockEntity chest) {
        super(ASMenus.TERMINAL.get(), containerId, inventory, chest.getBlockPos(), ROWS, INVENTORY_Y);
        this.chest = chest;
        this.disk = chest.disk();
        this.inventory = new DiskInventory(this.disk, chest::setChanged);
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

    /** Disco com coisa dentro não entra em disco. */
    @Override
    protected long sourceInsert(ItemVariant variant, long amount, boolean simulate) {
        if (DiskItem.isFilledDisk(variant.toStack())) return 0;
        return this.inventory.insert(variant, amount, simulate);
    }

    @Override
    protected long sourceExtract(ItemVariant variant, long amount, boolean simulate) {
        return this.inventory.extract(variant, amount, simulate);
    }

    @Override
    public boolean stillValid(Player viewer) {
        return !this.chest.isRemoved() && this.chest.disk() == this.disk && !this.disk.isEmpty()
                && viewer.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
