package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity;
import net.industrialnexus.steelworks.menu.FluidSorterMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

/**
 * Fatia 7aj do Steelworks: o roteador de fluidos. Posições e direções absolutas; os destinos são caldeirões, que
 * aceitam um balde inteiro de água ou de lava. O fluido entra pelo oeste, como se viesse de um cano.
 */
public class FluidSorterGameTest {
    private static final BlockPos ROUTER = new BlockPos(3, 2, 3);
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);
    private static final FluidVariant LAVA = FluidVariant.of(Fluids.LAVA);

    private static BlockPos router(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(ROUTER);
        helper.getLevel().setBlock(abs, SWBlocks.FLUID_SORTER.get().defaultBlockState(), Block.UPDATE_ALL);
        return abs;
    }

    private static FluidSorterBlockEntity sorter(GameTestHelper helper, BlockPos abs) {
        return (FluidSorterBlockEntity) helper.getLevel().getBlockEntity(abs);
    }

    private static void cauldron(GameTestHelper helper, BlockPos at) {
        helper.getLevel().setBlock(at, Blocks.CAULDRON.defaultBlockState(), Block.UPDATE_ALL);
    }

    private static long insert(GameTestHelper helper, BlockPos abs, Direction from, FluidVariant fluid) {
        Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), abs, from);
        helper.assertTrue(storage != null, "o roteador deveria aceitar fluido pelo lado " + from);
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(fluid, FluidConstants.BUCKET, transaction);
            transaction.commit();
            return inserted;
        }
    }

    private static boolean is(GameTestHelper helper, BlockPos at, Block block) {
        return helper.getLevel().getBlockState(at).is(block);
    }

    /** Sem filtro nenhum, o fluido sai por um lado livre, nunca pelo de entrada. */
    @GameTest
    public void unfilteredGoesToOpenSides(GameTestHelper helper) {
        BlockPos abs = router(helper);
        cauldron(helper, abs.east());
        cauldron(helper, abs.west());
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, WATER), FluidConstants.BUCKET, "entrou um balde");
        helper.assertTrue(is(helper, abs.east(), Blocks.WATER_CAULDRON), "a água deveria estar no caldeirão do leste");
        helper.assertTrue(is(helper, abs.west(), Blocks.CAULDRON), "nada volta pelo lado de entrada");
        helper.succeed();
    }

    /** O lado com filtro leva o fluido que casa; o outro vai para o lado livre; o lado com filtro recusa o resto. */
    @GameTest
    public void filterSendsToMatchingSide(GameTestHelper helper) {
        BlockPos abs = router(helper);
        FluidSorterBlockEntity sorter = sorter(helper, abs);
        cauldron(helper, abs.east());
        cauldron(helper, abs.north());
        sorter.setFilter(FluidSorterBlockEntity.slotId(Direction.EAST, 2), LAVA);
        insert(helper, abs, Direction.WEST, WATER);
        helper.assertTrue(is(helper, abs.north(), Blocks.WATER_CAULDRON), "a água vai para o lado livre");
        helper.assertTrue(is(helper, abs.east(), Blocks.CAULDRON), "o lado da lava recusa a água");
        insert(helper, abs, Direction.WEST, LAVA);
        helper.assertTrue(is(helper, abs.east(), Blocks.LAVA_CAULDRON), "a lava vai para o lado do filtro");
        helper.succeed();
    }

    /** Sem caminho possível, nada entra. */
    @GameTest
    public void refusesWhatCannotBeSorted(GameTestHelper helper) {
        BlockPos abs = router(helper);
        FluidSorterBlockEntity sorter = sorter(helper, abs);
        cauldron(helper, abs.east());
        for (Direction side : Direction.values()) if (side != Direction.WEST) sorter.setFilter(FluidSorterBlockEntity.slotId(side, 0), LAVA);
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, WATER), 0L, "água recusada");
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, LAVA), FluidConstants.BUCKET, "lava aceita");
        helper.succeed();
    }

    /** Comparando os componentes (de fábrica), a água com nome não casa com a comum; sem comparar, casa. */
    @GameTest
    public void componentsToggle(GameTestHelper helper) {
        BlockPos abs = router(helper);
        FluidSorterBlockEntity sorter = sorter(helper, abs);
        cauldron(helper, abs.east());
        cauldron(helper, abs.north());
        FluidVariant named = FluidVariant.of(Fluids.WATER, DataComponentPatch.builder().set(DataComponents.CUSTOM_NAME, Component.literal("água benta")).build());
        sorter.setFilter(FluidSorterBlockEntity.slotId(Direction.EAST, 0), named);
        helper.assertTrue(sorter.sortWithComponents(Direction.EAST), "de fábrica compara os componentes");
        insert(helper, abs, Direction.WEST, WATER);
        helper.assertTrue(is(helper, abs.north(), Blocks.WATER_CAULDRON) && is(helper, abs.east(), Blocks.CAULDRON),
                "a água comum não casa com a de nome e vai para o lado livre");
        sorter.setSortWithComponents(Direction.EAST, false);
        insert(helper, abs, Direction.WEST, WATER);
        helper.assertTrue(is(helper, abs.east(), Blocks.WATER_CAULDRON), "sem comparar os componentes, casa");
        helper.succeed();
    }

    /** Na tela, clicar numa casa com um balde põe o fluido dele; com outra coisa, limpa; o botão troca os componentes. */
    @GameTest
    public void menuTakesTheFluidOfTheBucket(GameTestHelper helper) {
        BlockPos abs = router(helper);
        FluidSorterBlockEntity sorter = sorter(helper, abs);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        FluidSorterMenu menu = new FluidSorterMenu(1, player.getInventory(), sorter);
        int slot = FluidSorterBlockEntity.slotId(Direction.UP, 5);
        menu.setCarried(new ItemStack(Items.LAVA_BUCKET));
        menu.clickMenuButton(player, slot);
        helper.assertValueEqual(sorter.filter(slot), LAVA, "a lava do balde");
        helper.assertTrue(menu.getCarried().is(Items.LAVA_BUCKET), "o balde continua cheio na mão");
        menu.setCarried(new ItemStack(Items.STONE));
        menu.clickMenuButton(player, slot);
        helper.assertTrue(sorter.filter(slot).isBlank(), "a pedra limpa o filtro");
        menu.clickMenuButton(player, FluidSorterMenu.BUTTON_COMPONENTS + Direction.SOUTH.get3DDataValue());
        helper.assertTrue(!sorter.sortWithComponents(Direction.SOUTH) && sorter.sortWithComponents(Direction.NORTH), "o botão do sul troca só o sul");
        helper.succeed();
    }

    /** Dois roteadores lado a lado passam adiante; sem saída, nada entra. */
    @GameTest
    public void routersPassAlong(GameTestHelper helper) {
        BlockPos abs = router(helper);
        BlockPos second = abs.east();
        helper.getLevel().setBlock(second, SWBlocks.FLUID_SORTER.get().defaultBlockState(), Block.UPDATE_ALL);
        cauldron(helper, second.north());
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, WATER), FluidConstants.BUCKET, "entrou");
        helper.assertTrue(is(helper, second.north(), Blocks.WATER_CAULDRON), "chegou ao caldeirão do segundo roteador");
        helper.assertValueEqual(insert(helper, abs, Direction.WEST, WATER), 0L, "caldeirão cheio: nada entra (e nada volta)");
        helper.succeed();
    }

    /** Os filtros vão no item quebrado e voltam ao pôr; e se guardam ao salvar. */
    @GameTest
    public void keepsFiltersWhenBroken(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = router(helper);
        FluidSorterBlockEntity sorter = sorter(helper, abs);
        int slot = FluidSorterBlockEntity.slotId(Direction.DOWN, 7);
        sorter.setFilter(slot, LAVA);
        sorter.setSortWithComponents(Direction.WEST, false);
        List<ItemStack> drops = Block.getDrops(sorter.getBlockState(), level, abs, sorter, null, ItemStack.EMPTY);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().has(SWComponents.FLUID_SORTER_FILTER.get()), "o item deveria levar os filtros: " + drops);
        BlockPos other = abs.north(2);
        level.setBlock(other, SWBlocks.FLUID_SORTER.get().defaultBlockState(), Block.UPDATE_ALL);
        FluidSorterBlockEntity placed = sorter(helper, other);
        placed.applyComponentsFromItemStack(drops.getFirst());
        helper.assertValueEqual(placed.filter(slot), LAVA, "a lava volta ao filtro");
        helper.assertTrue(!placed.sortWithComponents(Direction.WEST) && placed.sortWithComponents(Direction.EAST), "os botões voltam");
        var tag = sorter.saveWithFullMetadata(level.registryAccess());
        FluidSorterBlockEntity copy = (FluidSorterBlockEntity) BlockEntity.loadStatic(abs, sorter.getBlockState(), tag, level.registryAccess());
        helper.assertTrue(copy != null && copy.filter(slot).equals(LAVA) && !copy.sortWithComponents(Direction.WEST), "a cópia salva deveria ter os filtros");
        List<ItemStack> plain = Block.getDrops(SWBlocks.FLUID_SORTER.get().defaultBlockState(), level, abs.south(2), null, null, ItemStack.EMPTY);
        helper.assertTrue(plain.size() == 1 && !plain.getFirst().has(SWComponents.FLUID_SORTER_FILTER.get()), "sem filtros, o item sai limpo");
        helper.succeed();
    }
}
