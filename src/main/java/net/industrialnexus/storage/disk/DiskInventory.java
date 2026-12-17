package net.industrialnexus.storage.disk;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Um disco aberto para uso: o conteúdo do componente fica num mapa na memória, e cada mudança é gravada de volta no
 * item na mesma hora. Assim, quem tira o disco da baia no mesmo tique leva exatamente o que estava nele.
 */
public final class DiskInventory {
    private final ItemStack stack;
    private final long capacity;
    private final Runnable changed;
    private final Map<ItemVariant, Long> items = new LinkedHashMap<>();
    private long total;

    public DiskInventory(ItemStack stack, Runnable changed) {
        this.stack = stack;
        this.capacity = ((DiskItem) stack.getItem()).capacity();
        this.changed = changed;
        for (DiskContents.Entry entry : DiskItem.contents(stack).entries()) {
            if (entry.variant().isBlank() || entry.amount() <= 0) continue;
            this.items.merge(entry.variant(), entry.amount(), Long::sum);
            this.total += entry.amount();
        }
    }

    /** O item em que este inventário grava (a baia confere se ainda é o mesmo que está no espaço). */
    public ItemStack stack() {
        return this.stack;
    }

    public long total() {
        return this.total;
    }

    public long capacity() {
        return this.capacity;
    }

    public int types() {
        return this.items.size();
    }

    public long amount(ItemVariant variant) {
        return this.items.getOrDefault(variant, 0L);
    }

    public Map<ItemVariant, Long> items() {
        return this.items;
    }

    /** Põe até {@code amount}; devolve quanto entrou. */
    public long insert(ItemVariant variant, long amount, boolean simulate) {
        if (variant.isBlank() || amount <= 0) return 0;
        boolean known = this.items.containsKey(variant);
        if (!known && this.items.size() >= DiskItem.MAX_TYPES) return 0;
        long moved = Math.min(amount, this.capacity - this.total);
        if (moved <= 0) return 0;
        if (!simulate) {
            this.items.merge(variant, moved, Long::sum);
            this.total += moved;
            write();
        }
        return moved;
    }

    /** Tira até {@code amount}; devolve quanto saiu. */
    public long extract(ItemVariant variant, long amount, boolean simulate) {
        Long stored = this.items.get(variant);
        if (stored == null || amount <= 0) return 0;
        long moved = Math.min(amount, stored);
        if (!simulate) {
            if (moved == stored) this.items.remove(variant);
            else this.items.put(variant, stored - moved);
            this.total -= moved;
            write();
        }
        return moved;
    }

    private void write() {
        if (this.items.isEmpty()) {
            this.stack.remove(ASComponents.DISK_CONTENTS.get());
        } else {
            List<DiskContents.Entry> entries = new ArrayList<>(this.items.size());
            this.items.forEach((variant, amount) -> entries.add(new DiskContents.Entry(variant, amount)));
            this.stack.set(ASComponents.DISK_CONTENTS.get(), new DiskContents(entries));
        }
        this.changed.run();
    }
}
