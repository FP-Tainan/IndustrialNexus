package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.network.NetworkStorage;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Barramento de armazenamento: o inventário à frente passa a fazer parte da rede. Ele não move nada por conta
 * própria; a rede é que põe e tira ali quando precisa. Com amostras no filtro, só elas entram por aqui (e entram
 * aqui antes de ir para os discos); sem amostras, o inventário recebe o que não couber nos discos.
 */
public class StorageBusBlockEntity extends BusBlockEntity {
    public StorageBusBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.STORAGE_BUS.get(), pos, state, DyeColor.GREEN, "gui.industrialnexus.storage_bus.filter", true);
    }

    /** Aqui valem o inversor, a capacidade e o difuso; velocidade e redstone não fazem sentido num barramento parado. */
    @Override
    public boolean acceptsAddon(net.industrialnexus.machines.item.AddonItem.Type type) {
        return type == net.industrialnexus.machines.item.AddonItem.Type.FILTER_INVERTER
                || type == net.industrialnexus.machines.item.AddonItem.Type.FILTER_CAPACITY
                || type == net.industrialnexus.machines.item.AddonItem.Type.FUZZY_MATCH;
    }

    @Override
    public void serverTick() {
    }

    @Override
    protected void step(StorageNetwork network, Storage<ItemVariant> target) {
    }

    /** Tem amostras? Então é um destino escolhido, e vem antes dos discos. */
    public boolean filtered() {
        return !filters().isEmpty();
    }

    /**
     * O inventário à frente, ou nulo se não há ou se não dá para mexer agora: enquanto uma transação está fechando
     * não se pode abrir outra, e a porta de outra rede não entra (duas redes se enxergando dariam volta sem fim).
     */
    private @Nullable Storage<ItemVariant> target() {
        if (this.level == null) return null;
        Transaction.Lifecycle lifecycle = Transaction.getLifecycle();
        if (lifecycle == Transaction.Lifecycle.CLOSING || lifecycle == Transaction.Lifecycle.OUTER_CLOSING) return null;
        Direction facing = getBlockState().getValue(BusBlock.FACING);
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, this.worldPosition.relative(facing), facing.getOpposite());
        return target instanceof NetworkStorage ? null : target;
    }

    public long insert(ItemVariant variant, long amount, boolean simulate) {
        if (!passes(variant)) return 0;
        Storage<ItemVariant> target = target();
        if (target == null || !target.supportsInsertion()) return 0;
        try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            long inserted = target.insert(variant, amount, transaction);
            if (!simulate) transaction.commit();
            return inserted;
        }
    }

    public long extract(ItemVariant variant, long amount, boolean simulate) {
        Storage<ItemVariant> target = target();
        if (target == null || !target.supportsExtraction()) return 0;
        try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            long extracted = target.extract(variant, amount, transaction);
            if (!simulate) transaction.commit();
            return extracted;
        }
    }

    /** Soma em {@code out} o que o inventário à frente guarda. */
    public void collect(Map<ItemVariant, Long> out) {
        Storage<ItemVariant> target = target();
        if (target == null) return;
        for (StorageView<ItemVariant> view : target) {
            if (!view.isResourceBlank() && view.getAmount() > 0) out.merge(view.getResource(), view.getAmount(), Long::sum);
        }
    }
}
