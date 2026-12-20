package net.industrialnexus.storage.network;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Os fluidos da rede vistos por canos, tanques e baldes; o par do {@link NetworkStorage}. O que entra e sai fica
 * anotado e só vai para os discos quando a transação de fora fecha. Fluido não cai no chão: se no fecho faltar
 * espaço (alguém tirou o disco naquele instante), a sobra se perde.
 */
public final class NetworkFluidStorage extends SnapshotParticipant<Map<FluidVariant, Long>> implements Storage<FluidVariant> {
    private final ServerLevel level;
    private final BlockPos pos;
    private Map<FluidVariant, Long> pending = new LinkedHashMap<>();

    public NetworkFluidStorage(ServerLevel level, BlockPos pos) {
        this.level = level;
        this.pos = pos.immutable();
    }

    private @Nullable StorageNetwork network() {
        StorageNetwork network = StorageNetworks.find(this.level, this.pos);
        return network != null && network.online() ? network : null;
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        StorageNetwork network = network();
        if (network == null || maxAmount == 0) return 0;
        long entering = Math.max(0, this.pending.getOrDefault(resource, 0L));
        long fits = network.insertFluid(resource, entering + maxAmount, true) - entering;
        if (fits <= 0) return 0;
        updateSnapshots(transaction);
        this.pending.merge(resource, fits, Long::sum);
        return fits;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        StorageNetwork network = network();
        if (network == null || maxAmount == 0) return 0;
        long leaving = Math.max(0, -this.pending.getOrDefault(resource, 0L));
        long available = network.extractFluid(resource, leaving + maxAmount, true) - leaving;
        if (available <= 0) return 0;
        updateSnapshots(transaction);
        this.pending.merge(resource, -available, Long::sum);
        return available;
    }

    @Override
    public Iterator<StorageView<FluidVariant>> iterator() {
        List<StorageView<FluidVariant>> views = new ArrayList<>();
        StorageNetwork network = network();
        if (network != null) network.fluidContents().forEach((variant, amount) -> views.add(new View(variant, amount)));
        return views.iterator();
    }

    @Override
    protected Map<FluidVariant, Long> createSnapshot() {
        return new LinkedHashMap<>(this.pending);
    }

    @Override
    protected void readSnapshot(Map<FluidVariant, Long> snapshot) {
        this.pending = snapshot;
    }

    @Override
    protected void onFinalCommit() {
        Map<FluidVariant, Long> done = this.pending;
        this.pending = new LinkedHashMap<>();
        StorageNetwork network = StorageNetworks.find(this.level, this.pos);
        if (network == null) return;
        done.forEach((variant, amount) -> {
            if (amount < 0) network.extractFluid(variant, -amount, false);
            else network.insertFluid(variant, amount, false);
        });
    }

    private final class View implements StorageView<FluidVariant> {
        private final FluidVariant variant;
        private final long amount;

        private View(FluidVariant variant, long amount) {
            this.variant = variant;
            this.amount = amount;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return resource.equals(this.variant) ? NetworkFluidStorage.this.extract(resource, maxAmount, transaction) : 0;
        }

        @Override
        public boolean isResourceBlank() {
            return getAmount() <= 0;
        }

        @Override
        public FluidVariant getResource() {
            return this.variant;
        }

        @Override
        public long getAmount() {
            return Math.max(0, this.amount + NetworkFluidStorage.this.pending.getOrDefault(this.variant, 0L));
        }

        @Override
        public long getCapacity() {
            return Math.max(this.amount, getAmount());
        }
    }
}
