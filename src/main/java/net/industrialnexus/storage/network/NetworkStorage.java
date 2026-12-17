package net.industrialnexus.storage.network;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A rede vista por canos e funis, pela Porta de Rede. Os discos gravam na hora e não sabem desfazer, então nada toca
 * neles durante a transação: o que entrou e saiu fica anotado em {@link #pending} (positivo entra, negativo sai) e só
 * vai para os discos quando a transação de fora fecha. Se nesse meio-tempo a rede perdeu espaço, o que sobrar cai no
 * chão ao lado da porta em vez de sumir. A porta só enxerga os discos: os inventários ligados por barramento de
 * armazenamento ficam de fora, porque mexer neles pede uma transação nova, e não se abre uma no fecho de outra.
 */
public final class NetworkStorage extends SnapshotParticipant<Map<ItemVariant, Long>> implements Storage<ItemVariant> {
    private final ServerLevel level;
    private final BlockPos pos;
    private Map<ItemVariant, Long> pending = new LinkedHashMap<>();

    public NetworkStorage(ServerLevel level, BlockPos pos) {
        this.level = level;
        this.pos = pos.immutable();
    }

    private @Nullable StorageNetwork network() {
        StorageNetwork network = StorageNetworks.find(this.level, this.pos);
        return network != null && network.online() ? network : null;
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        StorageNetwork network = network();
        if (network == null || maxAmount == 0) return 0;
        long entering = Math.max(0, this.pending.getOrDefault(resource, 0L));
        long fits = network.insertDisks(resource, entering + maxAmount, true) - entering;
        if (fits <= 0) return 0;
        updateSnapshots(transaction);
        this.pending.merge(resource, fits, Long::sum);
        return fits;
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        StorageNetwork network = network();
        if (network == null || maxAmount == 0) return 0;
        long leaving = Math.max(0, -this.pending.getOrDefault(resource, 0L));
        long available = network.extractDisks(resource, leaving + maxAmount, true) - leaving;
        if (available <= 0) return 0;
        updateSnapshots(transaction);
        this.pending.merge(resource, -available, Long::sum);
        return available;
    }

    @Override
    public Iterator<StorageView<ItemVariant>> iterator() {
        List<StorageView<ItemVariant>> views = new ArrayList<>();
        StorageNetwork network = network();
        if (network != null) network.diskContents().forEach((variant, amount) -> views.add(new View(variant, amount)));
        return views.iterator();
    }

    @Override
    protected Map<ItemVariant, Long> createSnapshot() {
        return new LinkedHashMap<>(this.pending);
    }

    @Override
    protected void readSnapshot(Map<ItemVariant, Long> snapshot) {
        this.pending = snapshot;
    }

    @Override
    protected void onFinalCommit() {
        Map<ItemVariant, Long> done = this.pending;
        this.pending = new LinkedHashMap<>();
        StorageNetwork network = StorageNetworks.find(this.level, this.pos);
        done.forEach((variant, amount) -> {
            if (amount < 0) {
                if (network != null) network.extractDisks(variant, -amount, false);
                return;
            }
            long left = amount - (network == null ? 0 : network.insertDisks(variant, amount, false));
            while (left > 0) {
                int drop = (int) Math.min(left, variant.toStack().getMaxStackSize());
                Block.popResource(this.level, this.pos, variant.toStack(drop));
                left -= drop;
            }
        });
    }

    /** Um tipo de item da rede, como os canos o enxergam. */
    private final class View implements StorageView<ItemVariant> {
        private final ItemVariant variant;
        private final long amount;

        private View(ItemVariant variant, long amount) {
            this.variant = variant;
            this.amount = amount;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            return resource.equals(this.variant) ? NetworkStorage.this.extract(resource, maxAmount, transaction) : 0;
        }

        @Override
        public boolean isResourceBlank() {
            return getAmount() <= 0;
        }

        @Override
        public ItemVariant getResource() {
            return this.variant;
        }

        @Override
        public long getAmount() {
            return Math.max(0, this.amount + NetworkStorage.this.pending.getOrDefault(this.variant, 0L));
        }

        @Override
        public long getCapacity() {
            return Math.max(this.amount, getAmount());
        }
    }
}
