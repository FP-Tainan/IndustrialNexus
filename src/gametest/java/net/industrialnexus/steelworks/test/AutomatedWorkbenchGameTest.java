package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.List;

/**
 * Prancheta automática: forma pela planta do livro e volta com as esteiras viradas como antes; com a planta de
 * componentes e o componente de ferro escolhido, tira duas chapas e um lingote de cobre por peça e põe o componente no
 * baú da direita; sem receita escolhida ou com sinal de redstone, nada anda; canos só põem nas casas de materiais; o
 * comparador acompanha o quanto elas estão cheias.
 */
public class AutomatedWorkbenchGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    /** A planta do livro, camada a camada; E é esteira para a direita de quem olha a frente, F para a frente. */
    private static void build(GameTestHelper helper) {
        String[][] layers = {{"SSH", "LSS", "LRS"}, {"EFH", "LEE", "LBB"}};
        for (int y = 0; y < layers.length; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 3; x++) {
                    char c = layers[y][z].charAt(x);
                    Block block = switch (c) {
                        case 'S' -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
                        case 'L' -> SWBlocks.LIGHT_ENGINEERING.get();
                        case 'H' -> SWBlocks.HEAVY_ENGINEERING.get();
                        case 'R' -> SWBlocks.RS_ENGINEERING.get();
                        case 'E', 'F' -> SWBlocks.CONVEYOR_BASIC.get();
                        case 'B' -> SWBlocks.TREATED_WOOD_SLAB.get("horizontal").get();
                        default -> null;
                    };
                    if (block == null) continue;
                    var state = block.defaultBlockState();
                    if (c == 'E') state = state.setValue(ConveyorBlock.FACING, front(helper).getCounterClockWise());
                    if (c == 'F') state = state.setValue(ConveyorBlock.FACING, front(helper));
                    helper.setBlock(at(new BlockPos(x, y, z)), state);
                }
            }
        }
    }

    private static AutomatedWorkbenchBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.AUTOMATED_WORKBENCH.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 1, 2))), front(helper))) {
            helper.fail("a planta do livro deveria formar a prancheta automática com o martelo na laje do meio");
        }
        AutomatedWorkbenchBlockEntity bench = helper.getBlockEntity(at(AutomatedWorkbenchBlockEntity.MASTER), AutomatedWorkbenchBlockEntity.class);
        bench.setStoredEnergy(AutomatedWorkbenchBlockEntity.CAPACITY);
        return bench;
    }

    /** A planta de componentes na mesa, com o componente de ferro escolhido; devolve o índice dele. */
    private static int chooseIronComponent(GameTestHelper helper, AutomatedWorkbenchBlockEntity bench) {
        ItemStack blueprint = BlueprintItem.typed(SWItems.BLUEPRINT.get(), "components");
        bench.inventory().setItem(AutomatedWorkbenchBlockEntity.BLUEPRINT_SLOT, blueprint);
        List<SWRecipes.Blueprint> recipes = SWRecipes.Blueprint.of(blueprint);
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).result() == SWItems.COMPONENT_IRON.get()) {
                bench.setSelected(i);
                return i;
            }
        }
        helper.fail("a planta de componentes devia ter o componente de ferro");
        return -1;
    }

    private static ChestBlockEntity chest(GameTestHelper helper, BlockPos local) {
        helper.setBlock(at(local), Blocks.CHEST);
        return helper.getBlockEntity(at(local), ChestBlockEntity.class);
    }

    private static int count(ChestBlockEntity chest, Item item) {
        int total = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) if (chest.getItem(slot).is(item)) total += chest.getItem(slot).getCount();
        return total;
    }

    private static int materials(AutomatedWorkbenchBlockEntity bench, Item item) {
        int total = 0;
        for (int i = 0; i < AutomatedWorkbenchBlockEntity.INPUTS; i++) {
            ItemStack stack = bench.inventory().getItem(AutomatedWorkbenchBlockEntity.FIRST_INPUT + i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static void stock(AutomatedWorkbenchBlockEntity bench) {
        bench.inventory().setItem(AutomatedWorkbenchBlockEntity.FIRST_INPUT, new ItemStack(net.industrialnexus.energy.content.CEItems.PLATE_IRON.get(), 2));
        bench.inventory().setItem(AutomatedWorkbenchBlockEntity.FIRST_INPUT + 1, new ItemStack(Items.COPPER_INGOT, 1));
    }

    @GameTest(maxTicks = 20)
    public void workbenchFormsAndComesBackApart(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.AUTOMATED_WORKBENCH,
                helper.absolutePos(at(AutomatedWorkbenchBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(1, 1, 2))), false);
        helper.assertBlockProperty(at(new BlockPos(0, 1, 0)), ConveyorBlock.FACING, front(helper).getCounterClockWise());
        helper.assertBlockProperty(at(new BlockPos(1, 1, 0)), ConveyorBlock.FACING, front(helper));
        helper.assertBlockProperty(at(new BlockPos(2, 1, 1)), ConveyorBlock.FACING, front(helper).getCounterClockWise());
        helper.assertBlockPresent(SWBlocks.TREATED_WOOD_SLAB.get("horizontal").get(), at(new BlockPos(2, 1, 2)));
        helper.assertBlockPresent(SWBlocks.RS_ENGINEERING.get(), at(new BlockPos(1, 0, 2)));
        helper.succeed();
    }

    @GameTest(maxTicks = 260)
    public void theChosenRecipeComesOutOnTheRight(GameTestHelper helper) {
        AutomatedWorkbenchBlockEntity bench = form(helper);
        ChestBlockEntity out = chest(helper, AutomatedWorkbenchBlockEntity.OUTPUT);
        chooseIronComponent(helper, bench);
        stock(bench);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(1, count(out, SWItems.COMPONENT_IRON.get()), "componentes de ferro no baú da direita");
            helper.assertValueEqual(0, materials(bench, net.industrialnexus.energy.content.CEItems.PLATE_IRON.get()), "chapas que sobraram");
            helper.assertValueEqual(0, materials(bench, Items.COPPER_INGOT), "cobre que sobrou");
            helper.assertTrue(bench.storedEnergy() <= AutomatedWorkbenchBlockEntity.CAPACITY - AutomatedWorkbenchBlockEntity.PER_TICK * AutomatedWorkbenchBlockEntity.TIME,
                    "a peça devia gastar 23.040 Flux");
        });
    }

    @GameTest(maxTicks = 60)
    public void nothingMovesWithoutARecipeOrWithRedstone(GameTestHelper helper) {
        AutomatedWorkbenchBlockEntity withoutRecipe = form(helper);
        withoutRecipe.inventory().setItem(AutomatedWorkbenchBlockEntity.BLUEPRINT_SLOT, BlueprintItem.typed(SWItems.BLUEPRINT.get(), "components"));
        stock(withoutRecipe);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(withoutRecipe.queue().isEmpty(), "sem receita escolhida nada devia ir para a esteira");
            // agora com a receita, mas desligada por um bloco de redstone encostado na engenharia de redstone
            chooseIronComponent(helper, withoutRecipe);
            helper.setBlock(at(new BlockPos(1, 0, 3)), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(58, () -> {
            helper.assertTrue(withoutRecipe.queue().isEmpty(), "com sinal de redstone nada devia ir para a esteira");
            helper.assertValueEqual(2, materials(withoutRecipe, net.industrialnexus.energy.content.CEItems.PLATE_IRON.get()), "chapas intactas");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 20)
    public void pipesOnlyFillTheMaterialSlots(GameTestHelper helper) {
        AutomatedWorkbenchBlockEntity bench = form(helper);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(AutomatedWorkbenchBlockEntity.INPUT)), Direction.UP);
        helper.assertTrue(storage != null, "a engenharia leve da frente devia aceitar canos");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(1L, storage.insert(ItemVariant.of(SWItems.BLUEPRINT.get()), 1, transaction), "planta posta por cano");
            helper.assertValueEqual(20L, storage.insert(ItemVariant.of(Items.COPPER_INGOT), 20, transaction), "cobre posto por cano");
            helper.assertValueEqual(0L, storage.extract(ItemVariant.of(Items.COPPER_INGOT), 5, transaction), "cano não tira nada");
            transaction.commit();
        }
        helper.assertTrue(bench.blueprint().isEmpty(), "cano não devia pôr nada na mesa da planta");
        helper.assertValueEqual(20, materials(bench, Items.COPPER_INGOT), "cobre nas casas de materiais");
        // canos não alcançam a casa de outra parte da estrutura
        helper.assertTrue(ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(new BlockPos(0, 1, 1))), Direction.UP) == null,
                "só a engenharia leve da frente recebe canos");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void theComparatorFollowsTheMaterialSlots(GameTestHelper helper) {
        AutomatedWorkbenchBlockEntity bench = form(helper);
        helper.assertValueEqual(0, bench.comparator(AutomatedWorkbenchBlockEntity.REDSTONE), "comparador vazio");
        bench.inventory().setItem(AutomatedWorkbenchBlockEntity.FIRST_INPUT, new ItemStack(Items.COPPER_INGOT, 64));
        helper.assertValueEqual(1, bench.comparator(AutomatedWorkbenchBlockEntity.REDSTONE), "uma casa cheia de dezesseis");
        for (int i = 0; i < AutomatedWorkbenchBlockEntity.INPUTS; i++) {
            bench.inventory().setItem(AutomatedWorkbenchBlockEntity.FIRST_INPUT + i, new ItemStack(Items.COPPER_INGOT, 64));
        }
        helper.assertValueEqual(15, bench.comparator(AutomatedWorkbenchBlockEntity.REDSTONE), "todas as casas cheias");
        helper.assertValueEqual(0, bench.comparator(new BlockPos(0, 0, 1)), "só a engenharia de redstone dá sinal");
        helper.succeed();
    }
}
