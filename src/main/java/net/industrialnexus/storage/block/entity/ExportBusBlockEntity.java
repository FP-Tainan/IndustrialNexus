package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Barramento de exportação: empurra da rede para o inventário à frente os itens das amostras, um tipo por passo. */
public class ExportBusBlockEntity extends BusBlockEntity {
    /** De qual amostra começar no próximo passo, para nenhuma ficar para trás. */
    private int next;

    public ExportBusBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.EXPORT_BUS.get(), pos, state, DyeColor.ORANGE, "gui.industrialnexus.export_bus.filter", true);
    }

    /** Com o cartão difuso, a amostra vale por qualquer variante do mesmo item que a rede tenha. */
    private ItemVariant pick(StorageNetwork network, ItemVariant sample) {
        if (!fuzzy() || network.count(sample) > 0) return sample;
        for (ItemVariant stored : network.contents().keySet()) {
            if (stored.getItem() == sample.getItem()) return stored;
        }
        return sample;
    }

    @Override
    protected void step(StorageNetwork network, Storage<ItemVariant> target) {
        if (!target.supportsInsertion()) return;
        List<ItemVariant> filters = filters();
        for (int tried = 0; tried < filters.size(); tried++) {
            ItemVariant variant = pick(network, filters.get((this.next + tried) % filters.size()));
            // primeiro pergunta à rede quanto há, depois tira dela só o que o inventário aceitou
            long available = network.extract(variant, perStep(), true);
            if (available <= 0) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                long accepted = target.insert(variant, available, transaction);
                if (accepted <= 0) continue;
                network.extract(variant, accepted, false);
                transaction.commit();
            }
            this.next = (this.next + tried + 1) % filters.size();
            return;
        }
    }
}
