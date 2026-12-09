package net.industrialnexus.machines.fluid;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Slot de recipiente das máquinas: esvazia (ou enche) baldes e outros recipientes de fluido num tanque e manda o
 * recipiente resultante para o slot de saída.
 */
public final class MachineFluids {
    private MachineFluids() {}

    /**
     * Resultado de mover fluido entre um item e um tanque.
     *
     * @param amount   gotas movidas
     * @param leftover o que o item virou (balde vazio, balde cheio...), ou vazio se foi consumido
     */
    public record Transfer(long amount, ItemStack leftover) {}

    /** Move fluido entre <b>um</b> item de {@code stack} e {@code tank}; sem {@code commit} só simula. Null se nada se move. */
    public static @Nullable Transfer transfer(ItemStack stack, Storage<FluidVariant> tank, boolean intoItem, boolean commit) {
        if (stack.isEmpty()) return null;
        SlotContext context = new SlotContext(ItemVariant.of(stack));
        Storage<FluidVariant> itemFluids = context.find(FluidStorage.ITEM);
        if (itemFluids == null) return null;

        try (Transaction transaction = Transaction.openOuter()) {
            long moved = intoItem
                    ? StorageUtil.move(tank, itemFluids, variant -> true, Long.MAX_VALUE, transaction)
                    : StorageUtil.move(itemFluids, tank, variant -> true, Long.MAX_VALUE, transaction);
            if (moved <= 0) return null;
            ItemStack leftover = context.leftover();
            if (leftover == null) return null;
            if (commit) transaction.commit();
            return new Transfer(moved, leftover);
        }
    }

    /** Esvazia o recipiente do slot 0 de {@code input} em {@code tank}; o que sobra vai para o slot 0 de {@code output}. */
    public static boolean drainIntoTank(Container input, Container output, Storage<FluidVariant> tank) {
        return moveWithContainer(input, output, tank, false);
    }

    /** Enche o recipiente do slot 0 de {@code input} com {@code tank}; o recipiente cheio vai para {@code output}. */
    public static boolean fillFromTank(Container input, Container output, Storage<FluidVariant> tank) {
        return moveWithContainer(input, output, tank, true);
    }

    private static boolean moveWithContainer(Container input, Container output, Storage<FluidVariant> tank, boolean intoItem) {
        ItemStack stack = input.getItem(0);
        Transfer preview = transfer(stack, tank, intoItem, false);
        if (preview == null || !fits(output.getItem(0), preview.leftover())) return false;

        Transfer done = transfer(stack, tank, intoItem, true);
        if (done == null) return false;
        stack.shrink(1);
        input.setItem(0, stack);
        if (!done.leftover().isEmpty()) {
            ItemStack current = output.getItem(0);
            if (current.isEmpty()) {
                output.setItem(0, done.leftover());
            } else {
                current.grow(done.leftover().getCount());
                output.setItem(0, current);
            }
        }
        return true;
    }

    private static boolean fits(ItemStack slot, ItemStack stack) {
        if (slot.isEmpty() || stack.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(slot, stack) && slot.getCount() + stack.getCount() <= slot.getMaxStackSize();
    }

    /** Contexto de um único item, isolado do inventário: o que ele vira fica guardado para depois. */
    private static final class SlotContext implements ContainerItemContext {
        private final SingleVariantStorage<ItemVariant> main = itemSlot();
        private final SingleVariantStorage<ItemVariant> overflow = itemSlot();

        SlotContext(ItemVariant variant) {
            this.main.variant = variant;
            this.main.amount = 1;
        }

        @Override
        public SingleSlotStorage<ItemVariant> getMainSlot() {
            return this.main;
        }

        @Override
        public long insertOverflow(ItemVariant item, long maxAmount, TransactionContext transaction) {
            return this.overflow.insert(item, maxAmount, transaction);
        }

        @Override
        public List<SingleSlotStorage<ItemVariant>> getAdditionalSlots() {
            return List.of();
        }

        /** O que sobrou do item (vazio se foi consumido); null se sobraram dois itens diferentes. */
        @Nullable ItemStack leftover() {
            ItemStack main = this.main.amount > 0 ? this.main.variant.toStack((int) this.main.amount) : ItemStack.EMPTY;
            ItemStack extra = this.overflow.amount > 0 ? this.overflow.variant.toStack((int) this.overflow.amount) : ItemStack.EMPTY;
            if (main.isEmpty()) return extra;
            if (extra.isEmpty()) return main;
            if (!ItemStack.isSameItemSameComponents(main, extra)) return null;
            main.grow(extra.getCount());
            return main;
        }

        private static SingleVariantStorage<ItemVariant> itemSlot() {
            return new SingleVariantStorage<>() {
                @Override
                protected ItemVariant getBlankVariant() {
                    return ItemVariant.blank();
                }

                @Override
                protected long getCapacity(ItemVariant variant) {
                    return 64;
                }
            };
        }
    }
}
