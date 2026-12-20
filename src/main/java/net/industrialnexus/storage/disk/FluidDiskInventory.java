package net.industrialnexus.storage.disk;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Um disco de fluidos aberto para uso; funciona como o {@link DiskInventory}, em gotas. */
public final class FluidDiskInventory {
    private final ItemStack stack;
    private final long capacity;
    private final Runnable changed;
    private final Map<FluidVariant, Long> fluids = new LinkedHashMap<>();
    private long total;

    public FluidDiskInventory(ItemStack stack, Runnable changed) {
        this.stack = stack;
        this.capacity = ((FluidDiskItem) stack.getItem()).capacity();
        this.changed = changed;
        for (FluidContents.Entry entry : FluidDiskItem.contents(stack).entries()) {
            if (entry.variant().isBlank() || entry.amount() <= 0) continue;
            this.fluids.merge(entry.variant(), entry.amount(), Long::sum);
            this.total += entry.amount();
        }
    }

    public ItemStack stack() {
        return this.stack;
    }

    public long amount(FluidVariant variant) {
        return this.fluids.getOrDefault(variant, 0L);
    }

    public Map<FluidVariant, Long> fluids() {
        return this.fluids;
    }

    /** Põe até {@code amount} gotas; devolve quanto entrou. */
    public long insert(FluidVariant variant, long amount, boolean simulate) {
        if (variant.isBlank() || amount <= 0) return 0;
        if (!this.fluids.containsKey(variant) && this.fluids.size() >= FluidDiskItem.MAX_TYPES) return 0;
        long moved = Math.min(amount, this.capacity - this.total);
        if (moved <= 0) return 0;
        if (!simulate) {
            this.fluids.merge(variant, moved, Long::sum);
            this.total += moved;
            write();
        }
        return moved;
    }

    /** Tira até {@code amount} gotas; devolve quanto saiu. */
    public long extract(FluidVariant variant, long amount, boolean simulate) {
        Long stored = this.fluids.get(variant);
        if (stored == null || amount <= 0) return 0;
        long moved = Math.min(amount, stored);
        if (!simulate) {
            if (moved == stored) this.fluids.remove(variant);
            else this.fluids.put(variant, stored - moved);
            this.total -= moved;
            write();
        }
        return moved;
    }

    private void write() {
        if (this.fluids.isEmpty()) {
            this.stack.remove(ASComponents.FLUID_CONTENTS.get());
        } else {
            List<FluidContents.Entry> entries = new ArrayList<>(this.fluids.size());
            this.fluids.forEach((variant, amount) -> entries.add(new FluidContents.Entry(variant, amount)));
            this.stack.set(ASComponents.FLUID_CONTENTS.get(), new FluidContents(entries));
        }
        this.changed.run();
    }
}
