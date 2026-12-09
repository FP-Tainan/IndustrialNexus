package net.industrialnexus.machines.machine.magic;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Aplicador de encantamentos ({@code EnchantmentAplicatorTile}): uma bigorna que paga com essência. Junta o livro
 * encantado no item (níveis iguais sobem um, até o máximo) e cobra 200 CL por "nível", calculado como na bigorna
 * antiga: custo de bigorna × nível, mais 1 por encantamento incompatível, dividido por 2. 5.000 FE a 100 FE/t.
 */
public class EnchantmentAplicatorBlockEntity extends ElectricMachineBlockEntity {
    public static final int ESSENCE_PER_LEVEL = 200;

    private final MachineTank essence;
    private final MachineInventory book;
    private final MachineInventory item;
    private final MachineInventory output;

    public EnchantmentAplicatorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ENCHANTMENT_APLICATOR.get(), pos, state, 5_000, 100);
        this.essence = addTank("essence", 32_000, DyeColor.LIME, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.ESSENCE)), true, false);
        this.book = addInventory("book", 1, DyeColor.PURPLE, 100, 25, 1, stack -> stack.is(Items.ENCHANTED_BOOK), false);
        this.item = addInventory("item", 1, DyeColor.GREEN, 136, 25, 1, stack -> stack.has(DataComponents.ENCHANTABLE)
                || stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK) || stack.is(Items.ELYTRA), false).setSlotLimit(1);
        this.output = addInventory("output", 3, DyeColor.MAGENTA, 100, 61, 3, stack -> false, true);
    }

    /** Essência (CL) para juntar o livro no item. */
    public static int essenceCost(ItemEnchantments item, ItemEnchantments book) {
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(item);
        int sum = 0;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : book.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int bookLevel = entry.getIntValue();
            int itemLevel = merged.getLevel(enchantment);
            int level = itemLevel == bookLevel ? bookLevel + 1 : Math.max(bookLevel, itemLevel);
            for (Holder<Enchantment> other : merged.keySet()) {
                if (!other.equals(enchantment) && !Enchantment.areCompatible(enchantment, other)) sum++;
            }
            level = Math.min(level, enchantment.value().getMaxLevel());
            merged.set(enchantment, level);
            sum += enchantment.value().getAnvilCost() * level;
        }
        return sum / 2 * ESSENCE_PER_LEVEL;
    }

    @Override
    protected float work() {
        ItemStack stack = this.item.getItem(0);
        ItemStack enchantedBook = this.book.getItem(0);
        if (stack.isEmpty() || enchantedBook.isEmpty()) return 0;
        ItemEnchantments itemEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        ItemEnchantments bookEnchantments = enchantedBook.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (bookEnchantments.isEmpty()) return 0;
        int cost = essenceCost(itemEnchantments, bookEnchantments);
        if (cost > 0 && !this.essence.has(IMFluids.fluid(IMFluids.Kind.ESSENCE), cost * MachineTank.MB)) return 0;
        if (!this.output.fits(stack)) return 0;

        ItemStack result = stack.copy();
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(itemEnchantments);
        int skipped = 0;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : bookEnchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            if (!applicable(enchantment, itemEnchantments, result)) {
                skipped++;
                continue;
            }
            int bookLevel = entry.getIntValue();
            int itemLevel = itemEnchantments.getLevel(enchantment);
            int max = enchantment.value().getMaxLevel();
            // mesmo nível já no máximo: não tem o que melhorar
            if (itemLevel > 0 && itemLevel == bookLevel && bookLevel >= max) return 0;
            merged.set(enchantment, itemLevel > 0 && itemLevel == bookLevel ? Math.min(bookLevel + 1, max) : bookLevel);
        }
        if (skipped == bookEnchantments.size()) return 0;

        EnchantmentHelper.setEnchantments(result, merged.toImmutable());
        this.output.insert(result, false);
        stack.setCount(0);
        enchantedBook.setCount(0);
        this.item.container().setChanged();
        this.book.container().setChanged();
        if (cost > 0) this.essence.drain(cost * MachineTank.MB);
        return 1;
    }

    /** Como no original: só confere se o item já tem outro encantamento. */
    private static boolean applicable(Holder<Enchantment> enchantment, ItemEnchantments existing, ItemStack stack) {
        for (Holder<Enchantment> other : existing.keySet()) {
            if (other.equals(enchantment)) continue;
            if (!Enchantment.areCompatible(enchantment, other) || !enchantment.value().canEnchant(stack)) return false;
        }
        return true;
    }

    public MachineTank essence() {
        return this.essence;
    }

    public MachineInventory book() {
        return this.book;
    }

    public MachineInventory item() {
        return this.item;
    }

    public MachineInventory output() {
        return this.output;
    }
}
