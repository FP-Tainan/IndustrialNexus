package net.industrialnexus.steelworks.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity;
import net.industrialnexus.steelworks.menu.AssemblerMenu;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluids;

/**
 * Montadora: a planta do livro forma com o martelo na esteira da frente e desmonta de volta nos blocos; um molde de
 * gravetos com tábuas de carvalho aceita tábuas de bétula; o balde de água do molde sai do tanque; tábuas feitas num
 * molde viram gravetos no seguinte; no uso recursivo, o que serve a um molde de antes fica; as casas de molde só copiam;
 * a redstone para e a chave de fenda inverte; cada coisa entra pela face certa; e o comparador.
 */
public class AssemblerGameTest {
    /** Casa da arena onde fica a (0, 0, 0) do molde; o que sai vai para z −1, ainda na arena. */
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);
    private static final StoneMultiblock STRUCTURE = SWMultiblocks.ASSEMBLER;
    private static final long CRAFT = Voltages.energy(AssemblerBlockEntity.CONSUMPTION);

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    private static BlockPos at(int x, int y, int z) {
        return ORIGIN.offset(x, y, z);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", path));
    }

    /** Monta a planta do livro letra por letra. */
    private static void build(GameTestHelper helper) {
        GuideStructures.Structure structure = GuideStructures.ALL.get("assembler");
        for (int y = 0; y < structure.sizeY(); y++) {
            for (int z = 0; z < structure.sizeZ(); z++) {
                for (int x = 0; x < structure.sizeX(); x++) {
                    String state = structure.at(x, y, z);
                    if (state == null) continue;
                    try {
                        helper.setBlock(at(x, y, z), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado de bloco que não se lê na planta da montadora: " + state);
                    }
                }
            }
        }
    }

    private static AssemblerBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!STRUCTURE.tryForm(helper.getLevel(), helper.absolutePos(at(1, 1, 2)), front(helper))) {
            helper.fail("a planta do livro deveria formar a montadora com o martelo na esteira da frente");
        }
        AssemblerBlockEntity assembler = helper.getBlockEntity(at(AssemblerBlockEntity.MASTER), AssemblerBlockEntity.class);
        assembler.setStoredEnergy(AssemblerBlockEntity.CAPACITY);
        return assembler;
    }

    /** Põe o molde: {@code grid} são as nove casas, nulo nas vazias. */
    private static void pattern(AssemblerBlockEntity assembler, int pattern, Item... grid) {
        for (int i = 0; i < AssemblerBlockEntity.GRID; i++) {
            Item item = i < grid.length ? grid[i] : null;
            assembler.patterns().setItem(pattern * AssemblerBlockEntity.PATTERN_SIZE + i, item == null ? ItemStack.EMPTY : new ItemStack(item));
        }
        assembler.recalculate(pattern);
    }

    private static ItemStack preview(AssemblerBlockEntity assembler, int pattern) {
        return assembler.patterns().getItem(pattern * AssemblerBlockEntity.PATTERN_SIZE + AssemblerBlockEntity.GRID);
    }

    private static ChestBlockEntity chest(GameTestHelper helper) {
        helper.setBlock(at(AssemblerBlockEntity.OUTPUT_TARGET), Blocks.CHEST);
        return helper.getBlockEntity(at(AssemblerBlockEntity.OUTPUT_TARGET), ChestBlockEntity.class);
    }

    private static int count(net.minecraft.world.Container container, Item item) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) if (container.getItem(slot).is(item)) total += container.getItem(slot).getCount();
        return total;
    }

    /** As 27 casas viram a montadora; quebrar a esteira formada devolve a esteira, e o resto volta como estava. */
    @GameTest(maxTicks = 20)
    public void guideBlueprintFormsAndComesBack(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, STRUCTURE, helper.absolutePos(at(AssemblerBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(1, 1, 2)), true);
        helper.assertItemEntityPresent(SWBlocks.CONVEYOR_BASIC.get().asItem(), at(1, 1, 2), 2.0);
        var conveyor = helper.getBlockState(at(1, 1, 0));
        helper.assertTrue(conveyor.is(SWBlocks.CONVEYOR_BASIC.get()) && conveyor.getValue(ConveyorBlock.FACING) == front(helper).getOpposite(),
                "a esteira de trás devia voltar correndo para trás: " + conveyor);
        var slab = helper.getBlockState(at(0, 2, 0));
        helper.assertTrue(slab.is(SWBlocks.SHEETMETAL_SLAB.get("sheetmetal_iron").get()) && slab.getValue(SlabBlock.TYPE) == SlabType.BOTTOM,
                "a laje do teto devia voltar laje de baixo: " + slab);
        helper.assertBlockPresent(SWBlocks.SHEETMETAL.get("sheetmetal_iron").get(), at(1, 2, 1));
        helper.assertBlockPresent(SWBlocks.LIGHT_ENGINEERING.get(), at(1, 1, 1));
        helper.assertBlockPresent(SWBlocks.RS_ENGINEERING.get(), at(0, 0, 1));
        helper.assertBlockPresent(SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(), at(2, 0, 2));
        helper.succeed();
    }

    /** Molde de gravetos com tábuas de carvalho; duas tábuas de bétula dão quatro gravetos no baú, por 80 Flux. */
    @GameTest(maxTicks = 40)
    public void tagIngredientsTakeAnyPlanks(GameTestHelper helper) {
        AssemblerBlockEntity assembler = form(helper);
        ChestBlockEntity chest = chest(helper);
        pattern(assembler, 0, Items.OAK_PLANKS, null, null, Items.OAK_PLANKS);
        helper.assertValueEqual(preview(assembler, 0).getItem(), Items.STICK, "o que o molde faz");
        helper.assertValueEqual(preview(assembler, 0).getCount(), 4, "quantos o molde faz");
        assembler.inventory().setItem(5, new ItemStack(Items.BIRCH_PLANKS, 2));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(count(chest, Items.STICK), 4, "gravetos no baú");
            helper.assertTrue(assembler.inventory().getItem(5).isEmpty(), "as tábuas de bétula deviam ter sido gastas");
            helper.assertValueEqual(assembler.storedEnergy(), AssemblerBlockEntity.CAPACITY - CRAFT, "energia depois de uma receita");
        });
    }

    /** Quatro serragens e o balde de água do molde: o balde sai do tanque, dois papéis no baú e nenhum balde vazio. */
    @GameTest(maxTicks = 40)
    public void bucketsComeFromTheTanks(GameTestHelper helper) {
        AssemblerBlockEntity assembler = form(helper);
        ChestBlockEntity chest = chest(helper);
        Item sawdust = item("dust_wood");
        pattern(assembler, 0, sawdust, sawdust, sawdust, sawdust, Items.WATER_BUCKET);
        helper.assertValueEqual(preview(assembler, 0).getItem(), Items.PAPER, "o que o molde faz");
        assembler.inventory().setItem(0, new ItemStack(sawdust, 4));
        assembler.setFluid(1, FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(count(chest, Items.PAPER), 2, "papéis no baú");
            helper.assertValueEqual(assembler.fluidAmount(1), 0L, "água que sobrou no tanque");
            helper.assertValueEqual(count(chest, Items.BUCKET) + count(assembler.inventory(), Items.BUCKET), 0, "baldes vazios");
        });
    }

    /** Uma tora: tábuas no primeiro molde, que ficam na saída dele porque o segundo as usa, e oito gravetos no baú. */
    @GameTest(maxTicks = 80)
    public void patternsFeedTheNextOnes(GameTestHelper helper) {
        AssemblerBlockEntity assembler = form(helper);
        ChestBlockEntity chest = chest(helper);
        pattern(assembler, 0, Items.OAK_LOG);
        pattern(assembler, 1, Items.OAK_PLANKS, null, null, Items.OAK_PLANKS);
        assembler.inventory().setItem(0, new ItemStack(Items.OAK_LOG));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(count(chest, Items.STICK), 8, "gravetos no baú");
            helper.assertValueEqual(count(chest, Items.OAK_PLANKS), 0, "tábuas no baú");
            helper.assertTrue(assembler.inventory().getItem(AssemblerBlockEntity.FIRST_OUTPUT_SLOT).isEmpty(), "as tábuas deviam ter sido gastas");
            helper.assertValueEqual(assembler.storedEnergy(), AssemblerBlockEntity.CAPACITY - 3 * CRAFT, "energia depois de três receitas");
        });
    }

    /**
     * Gravetos no primeiro molde, tábuas no segundo: sem o uso recursivo as tábuas vão para o baú; com ele, ficam e viram
     * gravetos.
     */
    @GameTest(maxTicks = 80)
    public void recursiveUseKeepsWhatEarlierPatternsNeed(GameTestHelper helper) {
        AssemblerBlockEntity assembler = form(helper);
        ChestBlockEntity chest = chest(helper);
        pattern(assembler, 0, Items.OAK_PLANKS, null, null, Items.OAK_PLANKS);
        pattern(assembler, 1, Items.OAK_LOG);
        assembler.inventory().setItem(0, new ItemStack(Items.OAK_LOG));
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(count(chest, Items.OAK_PLANKS), 4, "tábuas no baú sem o uso recursivo");
            helper.assertValueEqual(count(chest, Items.STICK), 0, "gravetos sem o uso recursivo");
            assembler.toggleRecursive();
            assembler.inventory().setItem(0, new ItemStack(Items.OAK_LOG));
            chest.clearContent();
        });
        helper.runAfterDelay(78, () -> {
            helper.assertValueEqual(count(chest, Items.STICK), 8, "gravetos no baú com o uso recursivo");
            helper.assertValueEqual(count(chest, Items.OAK_PLANKS), 0, "tábuas no baú com o uso recursivo");
            helper.succeed();
        });
    }

    /** Clicar com cinco tábuas copia uma e o jogador fica com as cinco; o shift-clique no molde não tira nada dele. */
    @GameTest(maxTicks = 20)
    public void patternSlotsOnlyCopy(GameTestHelper helper) {
        AssemblerBlockEntity assembler = form(helper);
        var player = helper.makeMockServerPlayerInLevel();
        AssemblerMenu menu = new AssemblerMenu(1, player.getInventory(), assembler);
        menu.setCarried(new ItemStack(Items.OAK_PLANKS, 5));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        menu.clicked(3, 0, ContainerInput.PICKUP, player);
        helper.assertValueEqual(menu.getCarried().getCount(), 5, "tábuas na mão");
        helper.assertValueEqual(assembler.patterns().getItem(0).getCount(), 1, "tábuas copiadas na casa do molde");
        helper.assertValueEqual(preview(assembler, 0).getItem(), Items.STICK, "o que o molde faz");
        helper.assertTrue(menu.quickMoveStack(player, 0).isEmpty(), "o shift-clique no molde não devia mover nada");
        helper.assertValueEqual(count(player.getInventory(), Items.OAK_PLANKS), 0, "tábuas no inventário do jogador");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(assembler.patterns().getItem(0).isEmpty(), "a mão vazia devia limpar a casa do molde");
        helper.assertTrue(!preview(assembler, 0).is(Items.STICK), "uma tábua só não faz gravetos");
        menu.clickMenuButton(player, 0);
        helper.assertTrue(assembler.patterns().getItem(3).isEmpty(), "o botão devia limpar o molde inteiro");
        helper.succeed();
    }

    @GameTest(maxTicks = 80)
    public void redstoneStopsAndTheScrewdriverInverts(GameTestHelper helper) {
        AssemblerBlockEntity assembler = form(helper);
        ChestBlockEntity chest = chest(helper);
        helper.setBlock(at(-1, 0, 1), Blocks.REDSTONE_BLOCK);
        pattern(assembler, 0, Items.OAK_PLANKS, null, null, Items.OAK_PLANKS);
        assembler.inventory().setItem(0, new ItemStack(Items.OAK_PLANKS, 2));
        helper.runAfterDelay(34, () -> {
            helper.assertValueEqual(count(chest, Items.STICK), 0, "gravetos com sinal");
            assembler.toggleRedstone();
        });
        helper.succeedWhen(() -> helper.assertValueEqual(count(chest, Items.STICK), 4, "gravetos depois da chave de fenda"));
    }

    @GameTest(maxTicks = 20)
    public void everythingGoesThroughItsOwnFace(GameTestHelper helper) {
        AssemblerBlockEntity assembler = form(helper);
        Direction front = front(helper);
        var level = helper.getLevel();
        BlockPos items = helper.absolutePos(at(AssemblerBlockEntity.ITEM_INPUT)), fluids = helper.absolutePos(at(AssemblerBlockEntity.FLUID_INPUT));
        BlockPos energy = helper.absolutePos(at(AssemblerBlockEntity.ENERGY));
        helper.assertTrue(ItemStorage.SIDED.find(level, items, Direction.UP) == null, "nada por cima da esteira da frente");
        Storage<ItemVariant> itemStorage = ItemStorage.SIDED.find(level, items, front);
        helper.assertTrue(itemStorage != null, "itens pela frente da esteira da frente");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(itemStorage.insert(ItemVariant.of(Items.COBBLESTONE), 64 * 20, transaction), 64L * 18, "pedras que cabem");
            transaction.commit();
        }
        helper.assertTrue(assembler.inventory().getItem(AssemblerBlockEntity.FIRST_OUTPUT_SLOT).isEmpty(), "nada devia entrar nas saídas");
        helper.assertTrue(FluidStorage.SIDED.find(level, fluids, Direction.UP) == null, "nada por cima do andaime da frente");
        var fluidStorage = FluidStorage.SIDED.find(level, fluids, front);
        helper.assertTrue(fluidStorage != null, "fluido pela frente do andaime da frente");
        try (Transaction transaction = Transaction.openOuter()) {
            fluidStorage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction);
            fluidStorage.insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET, transaction);
            fluidStorage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        helper.assertValueEqual(assembler.fluidAmount(0), 2 * FluidConstants.BUCKET, "água no primeiro tanque");
        helper.assertValueEqual(assembler.fluid(1), FluidVariant.of(Fluids.LAVA), "fluido do segundo tanque");
        helper.assertTrue(CraftEnergyApi.NODE.find(level, energy, Direction.UP) != null, "energia por cima do teto");
        helper.assertTrue(CraftEnergyApi.NODE.find(level, energy, front) == null, "energia pela frente do teto");
        helper.assertTrue(CraftEnergyApi.NODE.find(level, helper.absolutePos(at(0, 2, 1)), Direction.UP) == null, "energia pela laje");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void comparatorReadsTheIngredients(GameTestHelper helper) {
        AssemblerBlockEntity assembler = form(helper);
        BlockPos port = AssemblerBlockEntity.REDSTONE.getFirst();
        helper.assertValueEqual(assembler.comparator(port), 0, "casas vazias");
        for (int slot = 0; slot < 9; slot++) assembler.inventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        helper.assertValueEqual(assembler.comparator(port), 8, "metade das casas cheia");
        helper.assertValueEqual(assembler.comparator(new BlockPos(1, 0, 1)), 0, "a engenharia leve não tem comparador");
        helper.succeed();
    }
}
