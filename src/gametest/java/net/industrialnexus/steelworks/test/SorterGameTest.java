package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.entity.SorterBlockEntity;
import net.industrialnexus.steelworks.block.entity.SorterBlockEntity.FilterConfig;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

/**
 * Fatia 7ai do Steelworks: o roteador de itens. Tudo em posições e direções absolutas, para não depender do giro da
 * arena: o roteador no meio, baús em volta, e o item entra pelo oeste como se viesse de um funil.
 */
public class SorterGameTest {
    private static final BlockPos ROUTER = new BlockPos(3, 2, 3);

    private static BlockPos router(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(ROUTER);
        helper.getLevel().setBlock(abs, SWBlocks.SORTER.get().defaultBlockState(), Block.UPDATE_ALL);
        return abs;
    }

    private static SorterBlockEntity sorter(GameTestHelper helper, BlockPos abs) {
        return (SorterBlockEntity) helper.getLevel().getBlockEntity(abs);
    }

    private static Container chest(GameTestHelper helper, BlockPos abs, Direction side) {
        helper.getLevel().setBlock(abs.relative(side), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        return (Container) helper.getLevel().getBlockEntity(abs.relative(side));
    }

    /** Põe {@code count} do item pelo lado {@code from} e devolve quanto entrou. */
    private static long insert(GameTestHelper helper, BlockPos abs, Direction from, ItemStack stack) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), abs, from);
        helper.assertTrue(storage != null, "o roteador deveria aceitar itens pelo lado " + from);
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
            transaction.commit();
            return inserted;
        }
    }

    private static int count(Container container, Item item) {
        return container.countItem(item);
    }

    private static void filter(SorterBlockEntity sorter, Direction side, int slot, ItemStack stack) {
        sorter.filter().setItem(SorterBlockEntity.slotId(side, slot), stack);
    }

    /** Sem filtro nenhum, o item sai pelos lados livres, nunca pelo de entrada. */
    @GameTest
    public void unfilteredGoesToOpenSides(GameTestHelper helper) {
        BlockPos abs = router(helper);
        Container east = chest(helper, abs, Direction.EAST);
        Container input = chest(helper, abs, Direction.WEST);
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, new ItemStack(Items.COBBLESTONE, 10)), 10L, "entrou");
        helper.assertValueEqual(count(east, Items.COBBLESTONE), 10, "pedregulho no baú do leste");
        helper.assertValueEqual(count(input, Items.COBBLESTONE), 0, "nada volta pelo lado de entrada");
        helper.succeed();
    }

    /** O lado com filtro leva o que casa; o resto vai para os lados livres; o lado com filtro recusa o resto. */
    @GameTest
    public void filterSendsToMatchingSide(GameTestHelper helper) {
        BlockPos abs = router(helper);
        SorterBlockEntity sorter = sorter(helper, abs);
        Container east = chest(helper, abs, Direction.EAST);
        Container north = chest(helper, abs, Direction.NORTH);
        filter(sorter, Direction.EAST, 0, new ItemStack(Items.IRON_INGOT));
        insert(helper, abs, Direction.WEST, new ItemStack(Items.IRON_INGOT, 5));
        insert(helper, abs, Direction.WEST, new ItemStack(Items.STONE, 7));
        helper.assertValueEqual(count(east, Items.IRON_INGOT), 5, "ferro no leste, o lado do filtro");
        helper.assertValueEqual(count(north, Items.IRON_INGOT), 0, "o filtrado vai só para o lado do filtro");
        helper.assertValueEqual(count(north, Items.STONE), 7, "a pedra vai para o lado livre");
        helper.assertValueEqual(count(east, Items.STONE), 0, "o lado com filtro recusa a pedra");
        helper.succeed();
    }

    /** Sem lado que aceite, a entrada é recusada. */
    @GameTest
    public void refusesWhatCannotBeSorted(GameTestHelper helper) {
        BlockPos abs = router(helper);
        SorterBlockEntity sorter = sorter(helper, abs);
        chest(helper, abs, Direction.EAST);
        // os outros quatro lados também com filtro de ferro: não sobra lado livre
        for (Direction side : Direction.values()) if (side != Direction.WEST) filter(sorter, side, 0, new ItemStack(Items.IRON_INGOT));
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, new ItemStack(Items.STONE, 4)), 0L, "pedra recusada");
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, new ItemStack(Items.IRON_INGOT, 4)), 4L, "ferro aceito");
        helper.succeed();
    }

    /** Com o filtro por rótulo, um tronco de carvalho com o rótulo dos troncos deixa passar o de bétula; e o do mod, tudo do jogo. */
    @GameTest
    public void tagFilterMatchesTheTag(GameTestHelper helper) {
        BlockPos abs = router(helper);
        SorterBlockEntity sorter = sorter(helper, abs);
        Container east = chest(helper, abs, Direction.EAST);
        Container north = chest(helper, abs, Direction.NORTH);
        filter(sorter, Direction.EAST, 0, new ItemStack(Items.OAK_LOG));
        insert(helper, abs, Direction.WEST, new ItemStack(Items.BIRCH_LOG, 3));
        helper.assertValueEqual(count(north, Items.BIRCH_LOG), 3, "sem o filtro por rótulo, a bétula não casa com o carvalho");
        sorter.setConfig(Direction.EAST, new FilterConfig(true, false, false));
        int slot = SorterBlockEntity.slotId(Direction.EAST, 0);
        helper.assertTrue(SorterBlockEntity.FilterTag.availableFor(new ItemStack(Items.OAK_LOG)).contains(Identifier.withDefaultNamespace("logs")),
                "o carvalho deveria ter o rótulo dos troncos");
        sorter.setSelectedTag(slot, Identifier.withDefaultNamespace("logs"));
        insert(helper, abs, Direction.WEST, new ItemStack(Items.BIRCH_LOG, 4));
        helper.assertValueEqual(count(east, Items.BIRCH_LOG), 4, "com o rótulo dos troncos, a bétula vai para o leste");
        insert(helper, abs, Direction.WEST, new ItemStack(Items.STONE, 2));
        helper.assertValueEqual(count(north, Items.STONE), 2, "a pedra não é tronco");
        sorter.setSelectedTag(slot, Identifier.fromNamespaceAndPath("modid", "minecraft"));
        insert(helper, abs, Direction.WEST, new ItemStack(Items.STONE, 5));
        helper.assertValueEqual(count(east, Items.STONE), 5, "pelo mod, a pedra do jogo também passa");
        sorter.filter().setItem(slot, new ItemStack(Items.IRON_INGOT));
        helper.assertTrue(sorter.selectedTag(slot) == null, "trocar o item da casa esquece o rótulo");
        helper.succeed();
    }

    /** O desgaste conta, a não ser que o lado o ignore. */
    @GameTest
    public void damageFilter(GameTestHelper helper) {
        BlockPos abs = router(helper);
        SorterBlockEntity sorter = sorter(helper, abs);
        Container east = chest(helper, abs, Direction.EAST);
        Container north = chest(helper, abs, Direction.NORTH);
        filter(sorter, Direction.EAST, 0, new ItemStack(Items.IRON_PICKAXE));
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamageValue(10);
        insert(helper, abs, Direction.WEST, worn.copy());
        helper.assertValueEqual(count(north, Items.IRON_PICKAXE), 1, "a picareta gasta não casa com a nova");
        sorter.setConfig(Direction.EAST, new FilterConfig(false, false, true));
        insert(helper, abs, Direction.WEST, worn.copy());
        helper.assertValueEqual(count(east, Items.IRON_PICKAXE), 1, "ignorando o desgaste, casa");
        helper.succeed();
    }

    /** Puxado por baixo, o roteador tira do baú do norte; com filtro no norte, só o que o filtro deixa. */
    @GameTest
    public void pullsThroughTheRouter(GameTestHelper helper) {
        BlockPos abs = router(helper);
        SorterBlockEntity sorter = sorter(helper, abs);
        Container north = chest(helper, abs, Direction.NORTH);
        north.setItem(0, new ItemStack(Items.COBBLESTONE, 20));
        north.setItem(1, new ItemStack(Items.IRON_INGOT, 6));
        Storage<ItemVariant> down = ItemStorage.SIDED.find(helper.getLevel(), abs, Direction.DOWN);
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(down.extract(ItemVariant.of(Items.COBBLESTONE), 5, transaction), 5L, "tira pedregulho");
            transaction.commit();
        }
        helper.assertValueEqual(count(north, Items.COBBLESTONE), 15, "o baú perdeu cinco");
        filter(sorter, Direction.NORTH, 0, new ItemStack(Items.IRON_INGOT));
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(down.extract(ItemVariant.of(Items.COBBLESTONE), 5, transaction), 0L, "o filtro do norte segura o pedregulho");
            helper.assertValueEqual(down.extract(ItemVariant.of(Items.IRON_INGOT), 2, transaction), 2L, "o ferro passa");
            transaction.commit();
        }
        // um funil de verdade embaixo puxa pelo roteador
        helper.getLevel().setBlock(abs.below(), Blocks.HOPPER.defaultBlockState(), Block.UPDATE_ALL);
        Container hopper = (Container) helper.getLevel().getBlockEntity(abs.below());
        helper.succeedWhen(() -> helper.assertTrue(hopper.countItem(Items.IRON_INGOT) > 0, "o funil deveria puxar ferro pelo roteador"));
    }

    /** Dois roteadores lado a lado passam adiante sem ficar se devolvendo. */
    @GameTest
    public void routersPassAlong(GameTestHelper helper) {
        BlockPos abs = router(helper);
        BlockPos second = abs.east();
        helper.getLevel().setBlock(second, SWBlocks.SORTER.get().defaultBlockState(), Block.UPDATE_ALL);
        Container far = chest(helper, second, Direction.NORTH);
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, new ItemStack(Items.COBBLESTONE, 8)), 8L, "entrou");
        helper.assertValueEqual(count(far, Items.COBBLESTONE), 8, "chegou ao baú do segundo roteador");
        helper.getLevel().setBlock(second.north(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, new ItemStack(Items.COBBLESTONE, 8)), 0L, "sem saída, nada entra (e nada volta)");
        helper.succeed();
    }

    /** Os filtros vão no item quebrado e voltam ao pôr; e se guardam ao salvar. */
    @GameTest
    public void keepsFiltersWhenBroken(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = router(helper);
        SorterBlockEntity sorter = sorter(helper, abs);
        filter(sorter, Direction.UP, 3, new ItemStack(Items.OAK_LOG));
        sorter.setConfig(Direction.UP, new FilterConfig(true, true, false));
        sorter.setSelectedTag(SorterBlockEntity.slotId(Direction.UP, 3), Identifier.withDefaultNamespace("logs"));
        List<ItemStack> drops = Block.getDrops(sorter.getBlockState(), level, abs, sorter, null, ItemStack.EMPTY);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().has(SWComponents.SORTER_FILTER.get()), "o item deveria levar os filtros: " + drops);
        BlockPos other = abs.north(2);
        level.setBlock(other, SWBlocks.SORTER.get().defaultBlockState(), Block.UPDATE_ALL);
        SorterBlockEntity placed = sorter(helper, other);
        placed.applyComponentsFromItemStack(drops.getFirst());
        int slot = SorterBlockEntity.slotId(Direction.UP, 3);
        helper.assertTrue(placed.filter().getItem(slot).is(Items.OAK_LOG), "o tronco deveria voltar à casa");
        helper.assertValueEqual(placed.config(Direction.UP), new FilterConfig(true, true, false), "configuração de cima");
        helper.assertValueEqual(placed.selectedTag(slot), Identifier.withDefaultNamespace("logs"), "rótulo escolhido");
        var tag = sorter.saveWithFullMetadata(level.registryAccess());
        SorterBlockEntity copy = (SorterBlockEntity) BlockEntity.loadStatic(abs, sorter.getBlockState(), tag, level.registryAccess());
        helper.assertTrue(copy != null && copy.filter().getItem(slot).is(Items.OAK_LOG)
                && Identifier.withDefaultNamespace("logs").equals(copy.selectedTag(slot)), "a cópia salva deveria ter os filtros");
        List<ItemStack> plain = Block.getDrops(SWBlocks.SORTER.get().defaultBlockState(), level, abs.south(2), null, null, ItemStack.EMPTY);
        helper.assertTrue(plain.size() == 1 && !plain.getFirst().has(SWComponents.SORTER_FILTER.get()), "sem filtros, o item sai limpo");
        helper.succeed();
    }
}
