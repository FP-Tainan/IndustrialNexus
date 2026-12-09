package net.industrialnexus.machines.machine.magic;

import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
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
 * Extrator de encantamentos ({@code EnchantmentExtractorTile}): tira um encantamento por operação do item (sem
 * estragar o item) e passa para um livro. Quando o item fica sem encantamentos vai para a saída de baixo, com o custo
 * de reparo reduzido. 5.000 FE a 100 FE/t, sem essência.
 */
public class EnchantmentExtractorBlockEntity extends ElectricMachineBlockEntity {
    private final MachineInventory books;
    private final MachineInventory input;
    private final MachineInventory enchantedBooks;
    private final MachineInventory plainItems;

    public EnchantmentExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ENCHANTMENT_EXTRACTOR.get(), pos, state, 5_000, 100);
        this.books = addInventory("books", 1, DyeColor.BROWN, 54, 25, 1, stack -> stack.is(Items.BOOK), false);
        this.input = addInventory("input", 1, DyeColor.PURPLE, 54, 61, 1, stack -> stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK), false).setSlotLimit(1);
        this.enchantedBooks = addInventory("enchanted_books", 4, DyeColor.MAGENTA, 86, 25, 4, stack -> false, true);
        this.plainItems = addInventory("plain_items", 4, DyeColor.YELLOW, 86, 61, 4, stack -> false, true);
    }

    private static int storedCount(ItemStack stack) {
        return stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).size();
    }

    @Override
    protected float work() {
        ItemStack stack = this.input.getItem(0);
        // livro com um encantamento só: passa direto
        if (stack.is(Items.ENCHANTED_BOOK) && storedCount(stack) == 1 && this.enchantedBooks.fits(stack)) {
            this.enchantedBooks.insert(stack.copy(), false);
            stack.setCount(0);
            this.input.container().setChanged();
            return 1;
        }
        ItemStack blank = this.books.getItem(0);
        if (blank.isEmpty() || stack.isEmpty()) return 0;
        ItemStack newBook = new ItemStack(Items.ENCHANTED_BOOK);
        if (!this.enchantedBooks.fits(newBook) || !this.plainItems.fits(stack)) return 0;
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        if (enchantments.isEmpty()) return 0;

        Holder<Enchantment> first = enchantments.keySet().iterator().next();
        int level = enchantments.getLevel(first);
        EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.removeIf(first::equals));
        EnchantmentHelper.updateEnchantments(newBook, mutable -> mutable.set(first, level));
        this.enchantedBooks.insert(newBook, false);
        blank.shrink(1);

        boolean done = stack.is(Items.ENCHANTED_BOOK) ? storedCount(stack) == 1 : !stack.isEnchanted();
        if (done) {
            ItemStack plain = stack.copy();
            int repairCost = (plain.getOrDefault(DataComponents.REPAIR_COST, 0) - 1) / 2;
            if (repairCost <= 0) plain.remove(DataComponents.REPAIR_COST);
            else plain.set(DataComponents.REPAIR_COST, repairCost);
            this.plainItems.insert(plain, false);
            stack.shrink(1);
        }
        this.input.container().setChanged();
        this.books.container().setChanged();
        return 1;
    }

    public MachineInventory books() {
        return this.books;
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineInventory enchantedBooks() {
        return this.enchantedBooks;
    }

    public MachineInventory plainItems() {
        return this.plainItems;
    }
}
