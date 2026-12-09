package net.industrialnexus.machines.item;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantItemStorage;
import net.industrialnexus.machines.machine.storage.BlackHoleContents;
import net.industrialnexus.machines.registry.IMComponents;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * Tanque guardado dentro de um item (alimentador de carne, broca infinita): o fluido fica no componente
 * {@code item_fluid}, então canos e máquinas enchem e esvaziam o item como qualquer recipiente.
 */
public class ItemFluidStorage extends SingleVariantItemStorage<FluidVariant> {
    private final long capacity;
    private final Predicate<FluidVariant> filter;

    public ItemFluidStorage(ContainerItemContext context, long capacity, Predicate<FluidVariant> filter) {
        super(context);
        this.capacity = capacity;
        this.filter = filter;
    }

    /** Quanto tem no item (em gotas). */
    public static long amount(ItemStack stack) {
        BlackHoleContents.StoredFluid stored = stack.get(IMComponents.ITEM_FLUID.get());
        return stored == null ? 0 : stored.amount();
    }

    public static FluidVariant fluid(ItemStack stack) {
        BlackHoleContents.StoredFluid stored = stack.get(IMComponents.ITEM_FLUID.get());
        return stored == null ? FluidVariant.blank() : stored.variant();
    }

    public static void set(ItemStack stack, FluidVariant variant, long amount) {
        if (variant.isBlank() || amount <= 0) stack.remove(IMComponents.ITEM_FLUID.get());
        else stack.set(IMComponents.ITEM_FLUID.get(), new BlackHoleContents.StoredFluid(variant, amount));
    }

    @Override
    protected FluidVariant getBlankResource() {
        return FluidVariant.blank();
    }

    @Override
    protected FluidVariant getResource(ItemVariant currentVariant) {
        return fluid(currentVariant.toStack());
    }

    @Override
    protected long getAmount(ItemVariant currentVariant) {
        return amount(currentVariant.toStack());
    }

    @Override
    protected long getCapacity(FluidVariant variant) {
        return this.capacity;
    }

    @Override
    protected boolean canInsert(FluidVariant variant) {
        return this.filter.test(variant);
    }

    @Override
    protected ItemVariant getUpdatedVariant(ItemVariant currentVariant, FluidVariant newResource, long newAmount) {
        ItemStack stack = currentVariant.toStack();
        set(stack, newResource, newAmount);
        return ItemVariant.of(stack);
    }
}
