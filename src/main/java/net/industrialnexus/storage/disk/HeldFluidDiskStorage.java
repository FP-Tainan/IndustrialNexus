package net.industrialnexus.storage.disk;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Um disco de fluidos visto como recipiente na mão ou num espaço: cada movimento monta uma cópia do disco já com a
 * conta nova e troca a pilha pelo contexto, então a transação desfaz sozinha se for abortada.
 */
public final class HeldFluidDiskStorage implements Storage<FluidVariant> {
    private final ContainerItemContext context;

    public HeldFluidDiskStorage(ContainerItemContext context) {
        this.context = context;
    }

    private @Nullable ItemStack copy() {
        if (this.context.getAmount() < 1) return null;
        ItemStack stack = this.context.getItemVariant().toStack();
        return stack.getItem() instanceof FluidDiskItem ? stack : null;
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        ItemStack stack = copy();
        if (stack == null) return 0;
        long moved = new FluidDiskInventory(stack, () -> {}).insert(resource, maxAmount, false);
        if (moved <= 0) return 0;
        return this.context.exchange(ItemVariant.of(stack), 1, transaction) == 1 ? moved : 0;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        ItemStack stack = copy();
        if (stack == null) return 0;
        long moved = new FluidDiskInventory(stack, () -> {}).extract(resource, maxAmount, false);
        if (moved <= 0) return 0;
        return this.context.exchange(ItemVariant.of(stack), 1, transaction) == 1 ? moved : 0;
    }

    @Override
    public Iterator<StorageView<FluidVariant>> iterator() {
        List<StorageView<FluidVariant>> views = new ArrayList<>();
        ItemStack stack = copy();
        if (stack == null) return views.iterator();
        long capacity = ((FluidDiskItem) stack.getItem()).capacity();
        new FluidDiskInventory(stack, () -> {}).fluids().forEach((variant, amount) -> views.add(new StorageView<>() {
            @Override
            public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                return resource.equals(variant) ? HeldFluidDiskStorage.this.extract(resource, maxAmount, transaction) : 0;
            }

            @Override
            public boolean isResourceBlank() {
                return false;
            }

            @Override
            public FluidVariant getResource() {
                return variant;
            }

            @Override
            public long getAmount() {
                return amount;
            }

            @Override
            public long getCapacity() {
                return capacity;
            }
        }));
        return views.iterator();
    }
}
