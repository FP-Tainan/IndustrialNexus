package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Barramento de importação: puxa do inventário à frente para a rede. Filtro vazio puxa tudo; com amostras, só elas. */
public class ImportBusBlockEntity extends BusBlockEntity {
    public ImportBusBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.IMPORT_BUS.get(), pos, state, DyeColor.BLUE, "gui.industrialnexus.import_bus.filter", true);
    }

    @Override
    protected void step(StorageNetwork network, Storage<ItemVariant> target) {
        if (!target.supportsExtraction()) return;
        long left = perStep();
        try (Transaction transaction = Transaction.openOuter()) {
            for (StorageView<ItemVariant> view : target) {
                if (left <= 0) break;
                if (view.isResourceBlank() || view.getAmount() <= 0) continue;
                ItemVariant variant = view.getResource();
                if (!passes(variant)) continue;
                // primeiro pergunta à rede quanto cabe, depois tira só isso do inventário
                long fits = network.insert(variant, Math.min(view.getAmount(), left), true);
                if (fits <= 0) continue;
                long taken = view.extract(variant, fits, transaction);
                if (taken <= 0) continue;
                network.insert(variant, taken, false);
                left -= taken;
                // sem melhoria, o passo é de uma casa só, como sempre foi
                if (speedFactor() == 1) break;
            }
            // o que saiu do inventário já está na rede: a transação sempre fecha
            transaction.commit();
        }
    }
}
