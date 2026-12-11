package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.block.entity.CraftingTableBlockEntity;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.menu.CraftingTableMenu;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Fatia 4b do Steelworks: bancada de trabalho do engenheiro, prancheta e plantas. */
public class WorkbenchGameTest {

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", path));
    }

    /** As sete receitas de componentes (a lâmpada da redoma é a última), na ordem dos ids, e a planta que sai da bancada já com a categoria. */
    @GameTest(maxTicks = 20)
    public void blueprintRecipesAndTheBlueprint(GameTestHelper helper) {
        List<SWRecipes.Blueprint> components = SWRecipes.blueprints("components");
        List<Item> results = components.stream().map(SWRecipes.Blueprint::result).toList();
        List<Item> expected = List.of(SWItems.CIRCUIT_BOARD.get(), SWItems.COMPONENT_ELECTRONIC.get(), SWItems.COMPONENT_ELECTRONIC_ADV.get(),
                SWItems.COMPONENT_IRON.get(), SWItems.COMPONENT_STEEL.get(), SWItems.ELECTRON_TUBE.get(), SWItems.LIGHT_BULB.get());
        helper.assertTrue(results.equals(expected), "as receitas de componentes deveriam ser " + expected + ", são " + results);
        helper.assertTrue(components.get(5).resultCount() == 3, "o tubo de vácuo sai de três em três");
        helper.assertTrue(components.get(6).resultCount() == 3, "a lâmpada sai de três em três");

        // cobre, chumbo e ferro; três tintas azuis; três papéis
        ItemStack copper = new ItemStack(Items.COPPER_INGOT), lead = new ItemStack(item("ingot_lead")), iron = new ItemStack(Items.IRON_INGOT);
        ItemStack dye = new ItemStack(Items.DYE.blue()), paper = new ItemStack(Items.PAPER);
        CraftingInput input = CraftingInput.of(3, 3, List.of(copper, lead, iron, dye, dye, dye, paper, paper, paper));
        RecipeHolder<CraftingRecipe> recipe = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow(() -> helper.assertionException("a planta de componentes não tem receita"));
        ItemStack blueprint = recipe.value().assemble(input);
        helper.assertTrue(blueprint.is(SWItems.BLUEPRINT.get()) && "components".equals(blueprint.get(SWComponents.BLUEPRINT.get())),
                "deveria sair uma planta de componentes, saiu " + blueprint);
        helper.assertTrue(blueprint.getMaxStackSize() == 1, "a planta não empilha");
        helper.succeed();
    }

    /**
     * Posta por um jogador olhando para o sul: clicando na metade oeste do bloco de baixo, a outra metade vai para
     * oeste e o bloco clicado é o mestre; na metade leste, a outra vai para leste e o clicado é a outra metade.
     */
    @GameTest(maxTicks = 20)
    public void workbenchPlacesItsOtherHalfOnTheClickedSide(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos floorA = helper.absolutePos(new BlockPos(2, 0, 1)), floorB = helper.absolutePos(new BlockPos(2, 0, 4));
        place(helper, floorA, 0.25);
        place(helper, floorB, 0.75);
        BlockState a = level.getBlockState(floorA.above()), b = level.getBlockState(floorB.above());
        Block bench = SWBlocks.ENGINEERS_WORKBENCH.get();
        helper.assertTrue(a.is(bench) && a.getValue(WorkbenchBlock.FACING) == Direction.SOUTH && !a.getValue(WorkbenchBlock.DUMMY),
                "clicando a oeste o bloco clicado deveria ser o mestre virado para o sul: " + a);
        BlockState aWest = level.getBlockState(floorA.above().west());
        helper.assertTrue(aWest.is(bench) && aWest.getValue(WorkbenchBlock.DUMMY), "a outra metade deveria ir para oeste: " + aWest);
        helper.assertTrue(level.getBlockEntity(floorA.above()) instanceof WorkbenchBlockEntity, "o mestre tem o block entity");
        helper.assertTrue(b.is(bench) && b.getValue(WorkbenchBlock.DUMMY), "clicando a leste o bloco clicado deveria ser a outra metade: " + b);
        BlockState bEast = level.getBlockState(floorB.above().east());
        helper.assertTrue(bEast.is(bench) && !bEast.getValue(WorkbenchBlock.DUMMY), "o mestre deveria ir para leste: " + bEast);
        helper.succeed();
    }

    private static void place(GameTestHelper helper, BlockPos floor, double alongX) {
        helper.getLevel().setBlock(floor, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setYRot(0.0F);
        ItemStack stack = new ItemStack(SWBlocks.ENGINEERS_WORKBENCH.get().asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(new Vec3(floor.getX() + alongX, floor.getY() + 1.0, floor.getZ() + 0.5), Direction.UP, floor, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** Prancheta montada à mão, virada para o norte, com o mestre em {@code rel}. */
    private static WorkbenchBlockEntity workbench(GameTestHelper helper, BlockPos rel) {
        BlockPos master = helper.absolutePos(rel);
        BlockState state = SWBlocks.ENGINEERS_WORKBENCH.get().defaultBlockState().setValue(WorkbenchBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlock(master, state, Block.UPDATE_ALL);
        helper.getLevel().setBlock(WorkbenchBlock.otherHalf(master, state), state.setValue(WorkbenchBlock.DUMMY, true), Block.UPDATE_ALL);
        return (WorkbenchBlockEntity) helper.getLevel().getBlockEntity(master);
    }

    /** Quebrando a outra metade, o mestre some junto, cai uma prancheta só e o que estava na mesa. */
    @GameTest(maxTicks = 20)
    public void breakingOneHalfTakesTheOther(GameTestHelper helper) {
        WorkbenchBlockEntity bench = workbench(helper, new BlockPos(1, 1, 1));
        BlockPos master = bench.getBlockPos();
        BlockPos dummy = WorkbenchBlock.otherHalf(master, bench.getBlockState());
        bench.inventory().setItem(1, new ItemStack(Items.REDSTONE, 5));
        helper.getLevel().destroyBlock(dummy, true);
        helper.assertTrue(helper.getLevel().getBlockState(master).isAir() && helper.getLevel().getBlockState(dummy).isAir(),
                "as duas metades deveriam sumir");
        helper.assertItemEntityCountIs(SWBlocks.ENGINEERS_WORKBENCH.get().asItem(), helper.relativePos(master), 3.0, 1);
        helper.assertItemEntityPresent(Items.REDSTONE, helper.relativePos(master), 3.0);
        helper.succeed();
    }

    /**
     * Com a planta de componentes e o bastante para dois tubos de vácuo, a saída do tubo aparece; pegá-la gasta uma
     * leva das entradas, e o Shift faz a leva que sobra direto no inventário.
     */
    @GameTest(maxTicks = 20)
    public void blueprintCraftsOnTheWorkbench(GameTestHelper helper) {
        WorkbenchBlockEntity bench = workbench(helper, new BlockPos(1, 1, 1));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        WorkbenchMenu menu = new WorkbenchMenu(1, player.getInventory(), bench);
        menu.getSlot(0).set(BlueprintItem.typed(SWItems.BLUEPRINT.get(), "components"));
        helper.assertTrue(menu.recipes().size() == 7, "a planta deveria trazer as sete receitas");
        List<ItemStack> inputs = List.of(new ItemStack(Items.GLASS, 2), new ItemStack(item("plate_nickel"), 2),
                new ItemStack(SWItems.WIRES.get("copper").get(), 2), new ItemStack(Items.REDSTONE, 2));
        for (int i = 0; i < inputs.size(); i++) menu.getSlot(WorkbenchMenu.FIRST_INPUT + i).set(inputs.get(i));
        int tube = WorkbenchMenu.FIRST_OUTPUT + 5;
        ItemStack shown = menu.getSlot(tube).getItem();
        helper.assertTrue(shown.is(SWItems.ELECTRON_TUBE.get()) && shown.getCount() == 3, "a saída do tubo deveria mostrar 3 tubos: " + shown);
        // sem papel nem lingote de cobre, a lâmpada (a sétima) também não aparece
        for (int i : new int[] {0, 1, 2, 3, 4, 6}) {
            helper.assertTrue(menu.getSlot(WorkbenchMenu.FIRST_OUTPUT + i).getItem().isEmpty(), "a saída " + i + " não deveria aparecer");
        }

        menu.clicked(tube, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(SWItems.ELECTRON_TUBE.get()) && menu.getCarried().getCount() == 3, "deveria pegar 3 tubos");
        for (int i = 0; i < inputs.size(); i++) {
            helper.assertTrue(bench.inventory().getItem(WorkbenchMenu.FIRST_INPUT + i).getCount() == 1, "cada entrada deveria ficar com 1");
        }
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(tube, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertTrue(player.getInventory().countItem(SWItems.ELECTRON_TUBE.get()) == 3, "o Shift deveria pôr os outros 3 no inventário");
        for (int i = 0; i < inputs.size(); i++) {
            helper.assertTrue(bench.inventory().getItem(WorkbenchMenu.FIRST_INPUT + i).isEmpty(), "as entradas deveriam acabar");
        }
        helper.assertTrue(menu.getSlot(tube).getItem().isEmpty(), "sem entradas a saída some");
        helper.succeed();
    }

    /** A conta do IE: cada entrada leva o que lhe serve e o que uma levou a outra não usa. */
    @GameTest(maxTicks = 20)
    public void maxCraftedSharesNothing(GameTestHelper helper) {
        SWRecipes.Blueprint iron = SWRecipes.blueprints("components").get(3);
        List<ItemStack> plates = new ArrayList<>(List.of(new ItemStack(item("plate_iron"), 5), new ItemStack(Items.COPPER_INGOT, 4)));
        helper.assertTrue(iron.maxCrafted(plates) == 2, "5 chapas de ferro e 4 cobres dão 2 componentes, deu " + iron.maxCrafted(plates));
        iron.consume(plates, 2);
        helper.assertTrue(plates.get(0).getCount() == 1 && plates.get(1).getCount() == 2, "deveria sobrar 1 chapa e 2 cobres: " + plates);
        helper.succeed();
    }

    /** A grade fica na bancada ao fechar a tela; o resultado sai da receita vanilla e gasta a grade. */
    @GameTest(maxTicks = 20)
    public void craftingTableKeepsItsGrid(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, SWBlocks.ENGINEERS_CRAFTING_TABLE.get());
        CraftingTableBlockEntity table = helper.getBlockEntity(pos, CraftingTableBlockEntity.class);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        CraftingTableMenu menu = new CraftingTableMenu(1, player.getInventory(), table);
        for (int i : new int[]{0, 1, 3, 4}) menu.getSlot(CraftingTableMenu.FIRST_GRID + i).set(new ItemStack(Items.OAK_PLANKS, 2));
        ItemStack result = menu.getSlot(CraftingTableMenu.RESULT).getItem();
        helper.assertTrue(result.is(Items.CRAFTING_TABLE), "quatro tábuas deveriam dar uma bancada: " + result);
        menu.removed(player);
        helper.assertTrue(table.grid().get(0).is(Items.OAK_PLANKS) && table.grid().get(4).getCount() == 2, "a grade deveria ficar na bancada");

        CraftingTableMenu again = new CraftingTableMenu(2, player.getInventory(), table);
        again.clicked(CraftingTableMenu.RESULT, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(again.getCarried().is(Items.CRAFTING_TABLE), "deveria pegar a bancada");
        helper.assertTrue(table.grid().get(0).getCount() == 1, "cada tábua da grade deveria ir de 2 para 1: " + table.grid());
        helper.succeed();
    }

    /** Os 18 espaços de guardar recebem dos canos; quebrando, cai tudo (grade e guardados). */
    @GameTest(maxTicks = 20)
    public void craftingTableStorageAndDrops(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, SWBlocks.ENGINEERS_CRAFTING_TABLE.get());
        CraftingTableBlockEntity table = helper.getBlockEntity(pos, CraftingTableBlockEntity.class);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(storage != null, "a bancada deveria abrir para os canos");
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(Items.COBBLESTONE), 100, tx);
            helper.assertTrue(inserted == 100, "deveriam entrar 100 pedras, entraram " + inserted);
            tx.commit();
        }
        table.grid().set(0, new ItemStack(Items.STICK, 3));
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        helper.assertItemEntityPresent(Items.COBBLESTONE, pos, 2.0);
        helper.assertItemEntityPresent(Items.STICK, pos, 2.0);
        helper.assertItemEntityPresent(SWBlocks.ENGINEERS_CRAFTING_TABLE.get().asItem(), pos, 2.0);
        helper.succeed();
    }
}
