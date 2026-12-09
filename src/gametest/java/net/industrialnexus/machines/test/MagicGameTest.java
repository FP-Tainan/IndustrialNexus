package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.magic.EnchantmentAplicatorBlockEntity;
import net.industrialnexus.machines.machine.magic.EnchantmentExtractorBlockEntity;
import net.industrialnexus.machines.machine.magic.EnchantmentInvokerBlockEntity;
import net.industrialnexus.machines.machine.magic.EnchantmentRefinerBlockEntity;
import net.industrialnexus.machines.machine.magic.PotionEnervatorBlockEntity;
import net.industrialnexus.machines.machine.magic.ResourcefulFurnaceBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.material.Fluids;

/** Sessão 7: encantamentos, poções e fornalha de recursos. */
public class MagicGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static Holder<Enchantment> sharpness(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
    }

    /** Livro de Afiação III numa espada de diamante, pagando com essência. */
    @GameTest(maxTicks = 100)
    public void applicatorAppliesBook(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ENCHANTMENT_APLICATOR.get());
        EnchantmentAplicatorBlockEntity applicator = helper.getBlockEntity(POS, EnchantmentAplicatorBlockEntity.class);
        applicator.energy().setStored(applicator.energy().capacity());
        applicator.essence().fill(IMFluids.fluid(IMFluids.Kind.ESSENCE), 1_000 * MachineTank.MB);
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.updateEnchantments(book, enchantments -> enchantments.set(sharpness, 3));
        applicator.book().container().setItem(0, book);
        applicator.item().container().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
        helper.succeedWhen(() -> {
            int level = applicator.output().getItem(0).getEnchantments().getLevel(sharpness);
            if (level != 3) helper.fail("espada deveria ter Afiação III, tem " + level);
            if (applicator.essence().amountMb() >= 1_000) helper.fail("deveria gastar essência");
        });
    }

    /** Afiação II sai da espada para o livro. */
    @GameTest(maxTicks = 100)
    public void extractorMovesEnchantment(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ENCHANTMENT_EXTRACTOR.get());
        EnchantmentExtractorBlockEntity extractor = helper.getBlockEntity(POS, EnchantmentExtractorBlockEntity.class);
        extractor.energy().setStored(extractor.energy().capacity());
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(sharpness, 2);
        extractor.input().container().setItem(0, sword);
        extractor.books().container().setItem(0, new ItemStack(Items.BOOK));
        helper.succeedWhen(() -> {
            int stored = extractor.enchantedBooks().getItem(0).getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(sharpness);
            if (stored != 2) helper.fail("o livro deveria ter Afiação II, tem " + stored);
            ItemStack plain = extractor.plainItems().getItem(0);
            if (!plain.is(Items.DIAMOND_SWORD) || plain.isEnchanted()) helper.fail("a espada deveria sair sem encantamento");
        });
    }

    /** Livro + 3.000 CL de essência = livro encantado. */
    @GameTest(maxTicks = 100)
    public void invokerEnchantsBook(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ENCHANTMENT_INVOKER.get());
        EnchantmentInvokerBlockEntity invoker = helper.getBlockEntity(POS, EnchantmentInvokerBlockEntity.class);
        invoker.energy().setStored(invoker.energy().capacity());
        invoker.essence().fill(IMFluids.fluid(IMFluids.Kind.ESSENCE), 4_000 * MachineTank.MB);
        invoker.input().container().setItem(0, new ItemStack(Items.BOOK));
        helper.succeedWhen(() -> {
            if (!invoker.output().getItem(0).is(Items.ENCHANTED_BOOK)) helper.fail("ainda sem livro encantado");
            if (invoker.essence().amountMb() != 1_000) helper.fail("deveria sobrar 1.000 CL, sobra " + invoker.essence().amountMb());
        });
    }

    /** Encantado em cima, comum embaixo. */
    @GameTest(maxTicks = 100)
    public void refinerSortsItems(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ENCHANTMENT_REFINER.get());
        EnchantmentRefinerBlockEntity refiner = helper.getBlockEntity(POS, EnchantmentRefinerBlockEntity.class);
        refiner.energy().setStored(refiner.energy().capacity());
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(sharpness(helper), 1);
        refiner.input().container().setItem(0, sword);
        refiner.input().container().setItem(1, new ItemStack(Items.STICK, 5));
        helper.succeedWhen(() -> {
            if (!refiner.enchanted().getItem(0).is(Items.IRON_SWORD)) helper.fail("a espada encantada deveria ir para cima");
            if (!refiner.plain().getItem(0).is(Items.STICK)) helper.fail("os gravetos deveriam ir para baixo");
        });
    }

    /** Água nas garrafas e depois verruga do Nether: 3 poções estranhas. */
    @GameTest(maxTicks = 300)
    public void potionBrewerMakesAwkwardPotions(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.POTION_ENERVATOR.get());
        PotionEnervatorBlockEntity brewer = helper.getBlockEntity(POS, PotionEnervatorBlockEntity.class);
        brewer.energy().setStored(brewer.energy().capacity());
        brewer.addons().setItem(0, new ItemStack(IMItems.SPEED_UPGRADE_2.get()));
        brewer.water().fill(Fluids.WATER, 8_000 * MachineTank.MB);
        brewer.bottles().container().setItem(0, new ItemStack(Items.GLASS_BOTTLE, 3));
        brewer.ingredients().container().setItem(0, new ItemStack(Items.NETHER_WART));
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        helper.succeedWhen(() -> {
            for (int slot = 0; slot < 3; slot++) {
                if (!ItemStack.isSameItemSameComponents(brewer.potions().getItem(slot), awkward)) helper.fail("slot " + slot + " ainda não é poção estranha");
            }
        });
    }

    /** Ferro cru vira lingote e a experiência vira essência. */
    @GameTest(maxTicks = 200)
    public void resourcefulFurnaceSmeltsWithEssence(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.RESOURCEFUL_FURNACE.get());
        ResourcefulFurnaceBlockEntity furnace = helper.getBlockEntity(POS, ResourcefulFurnaceBlockEntity.class);
        furnace.energy().setStored(furnace.energy().capacity());
        furnace.addons().setItem(0, new ItemStack(IMItems.SPEED_UPGRADE_2.get()));
        furnace.input().container().setItem(0, new ItemStack(Items.RAW_IRON, 3));
        helper.succeedWhen(() -> {
            if (!furnace.output().getItem(0).is(Items.IRON_INGOT)) helper.fail("ainda sem lingote");
            if (furnace.essence().amountMb() <= 0) helper.fail("sem essência");
        });
    }
}
