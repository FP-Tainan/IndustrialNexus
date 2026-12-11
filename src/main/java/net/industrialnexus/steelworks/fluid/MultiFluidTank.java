package net.industrialnexus.steelworks.fluid;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Tanque de vários fluidos ({@code MultiFluidTank} do IE): uma capacidade só, dividida entre quantos fluidos couberem,
 * numa lista. O que entra de fora vai para o começo da lista; o que uma receita faz vai para o fim. O último da lista é
 * o "de baixo": é o que a tela e o mundo desenham no fundo, e o que sai quando só um sai.
 *
 * <p>Por fora, dois pontos de vista ({@code ArrayFluidHandler.fillOnly} e {@code drainOnly}): {@link #fillOnly()}, que
 * só recebe, e {@link #drainOnly()}, que só deixa tirar — começando pelo de baixo.
 */
public final class MultiFluidTank extends SnapshotParticipant<List<StoredFluid>> {
    /** Um fluido da lista e quanto dele há, em gotas. */
    public static final class Entry {
        private final FluidVariant variant;
        private long amount;

        Entry(FluidVariant variant, long amount) {
            this.variant = variant;
            this.amount = amount;
        }

        public FluidVariant variant() {
            return this.variant;
        }

        public long amount() {
            return this.amount;
        }
    }

    private final List<Entry> fluids = new ArrayList<>();
    private final long capacity;
    private final Runnable onChange;
    private final Storage<FluidVariant> fillOnly = new FillOnly();
    private final Storage<FluidVariant> drainOnly = new DrainOnly();

    public MultiFluidTank(long capacity, Runnable onChange) {
        this.capacity = capacity;
        this.onChange = onChange;
    }

    public long capacity() {
        return this.capacity;
    }

    /** A lista, do primeiro que entrou (em cima) ao de baixo. */
    public List<Entry> fluids() {
        return Collections.unmodifiableList(this.fluids);
    }

    public int types() {
        return this.fluids.size();
    }

    public long total() {
        long sum = 0;
        for (Entry entry : this.fluids) sum += entry.amount;
        return sum;
    }

    /** {@code getFluid}: o de baixo, o último da lista, ou nada. */
    public @Nullable Entry bottom() {
        return this.fluids.isEmpty() ? null : this.fluids.getLast();
    }

    // --- por dentro (sem transação) ---

    /** {@code fill}: o que entra de fora; junta com o mesmo fluido, senão entra no começo. Devolve o que coube. */
    public long fill(FluidVariant variant, long amount) {
        return add(variant, amount, true);
    }

    /** {@code fillRecipe}: o que a receita faz; junta com o mesmo fluido, senão entra no fim. Devolve o que coube. */
    public long fillRecipe(FluidVariant variant, long amount) {
        return add(variant, amount, false);
    }

    private long add(FluidVariant variant, long amount, boolean front) {
        if (variant.isBlank() || amount <= 0) return 0;
        long moved = Math.min(amount, this.capacity - total());
        if (moved <= 0) return 0;
        for (Entry entry : this.fluids) {
            if (entry.variant.equals(variant)) {
                entry.amount += moved;
                this.onChange.run();
                return moved;
            }
        }
        if (front) this.fluids.addFirst(new Entry(variant, moved));
        else this.fluids.add(new Entry(variant, moved));
        this.onChange.run();
        return moved;
    }

    /** {@code drain(FluidIngredient, ...)}: tira do primeiro fluido que serve até {@code amount}; devolve o que saiu. */
    public @Nullable StoredFluid drain(Predicate<Fluid> fluid, long amount, boolean execute) {
        for (Iterator<Entry> it = this.fluids.iterator(); it.hasNext(); ) {
            Entry entry = it.next();
            if (!fluid.test(entry.variant.getFluid())) continue;
            long moved = Math.min(amount, entry.amount);
            if (execute && moved > 0) {
                entry.amount -= moved;
                if (entry.amount <= 0) it.remove();
                this.onChange.run();
            }
            return new StoredFluid(entry.variant, moved);
        }
        return null;
    }

    /** Tira {@code amount} de um fluido da lista (o tanque de fora puxou); some da lista quando acaba. */
    public void remove(Entry entry, long amount) {
        entry.amount -= Math.min(amount, entry.amount);
        if (entry.amount <= 0) this.fluids.remove(entry);
        this.onChange.run();
    }

    public void clear() {
        this.fluids.clear();
        this.onChange.run();
    }

    // --- gravação ---

    public List<StoredFluid> save() {
        List<StoredFluid> saved = new ArrayList<>(this.fluids.size());
        for (Entry entry : this.fluids) saved.add(new StoredFluid(entry.variant, entry.amount));
        return saved;
    }

    public void load(List<StoredFluid> saved) {
        this.fluids.clear();
        long room = this.capacity;
        for (StoredFluid fluid : saved) {
            if (fluid.variant().isBlank() || fluid.amount() <= 0 || room <= 0) continue;
            long amount = Math.min(fluid.amount(), room);
            this.fluids.add(new Entry(fluid.variant(), amount));
            room -= amount;
        }
    }

    // --- transações ---

    @Override
    protected List<StoredFluid> createSnapshot() {
        return save();
    }

    @Override
    protected void readSnapshot(List<StoredFluid> snapshot) {
        load(snapshot);
    }

    @Override
    protected void onFinalCommit() {
        this.onChange.run();
    }

    /** O que os canos e os baldes põem: só entra. */
    public Storage<FluidVariant> fillOnly() {
        return this.fillOnly;
    }

    /** O que os canos e os baldes tiram: só sai, o de baixo primeiro. */
    public Storage<FluidVariant> drainOnly() {
        return this.drainOnly;
    }

    private final class FillOnly implements Storage<FluidVariant> {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            long moved = Math.min(maxAmount, MultiFluidTank.this.capacity - total());
            if (moved <= 0) return 0;
            updateSnapshots(transaction);
            for (Entry entry : MultiFluidTank.this.fluids) {
                if (entry.variant.equals(resource)) {
                    entry.amount += moved;
                    return moved;
                }
            }
            MultiFluidTank.this.fluids.addFirst(new Entry(resource, moved));
            return moved;
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            return Collections.emptyIterator();
        }
    }

    private final class DrainOnly implements Storage<FluidVariant> {
        @Override
        public boolean supportsInsertion() {
            return false;
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            for (Entry entry : MultiFluidTank.this.fluids) {
                if (!entry.variant.equals(resource)) continue;
                long moved = Math.min(maxAmount, entry.amount);
                if (moved <= 0) return 0;
                updateSnapshots(transaction);
                entry.amount -= moved;
                if (entry.amount <= 0) MultiFluidTank.this.fluids.remove(entry);
                return moved;
            }
            return 0;
        }

        /** Do de baixo para o de cima, como o {@code drain(int)} do IE, que tira do último. */
        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            List<StorageView<FluidVariant>> views = new ArrayList<>();
            for (int i = MultiFluidTank.this.fluids.size() - 1; i >= 0; i--) views.add(new View(MultiFluidTank.this.fluids.get(i).variant));
            return views.iterator();
        }
    }

    /** Um fluido visto de fora, que só deixa tirar. */
    private final class View implements StorageView<FluidVariant> {
        private final FluidVariant variant;

        View(FluidVariant variant) {
            this.variant = variant;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return resource.equals(this.variant) ? MultiFluidTank.this.drainOnly.extract(resource, maxAmount, transaction) : 0;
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
            for (Entry entry : MultiFluidTank.this.fluids) if (entry.variant.equals(this.variant)) return entry.amount;
            return 0;
        }

        @Override
        public long getCapacity() {
            return MultiFluidTank.this.capacity;
        }
    }
}
