package net.industrialnexus.steelworks.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Forno a arco: a planta do livro forma com o martelo no caldeirão e desmonta de volta nos blocos; o minério de ferro
 * vira dois lingotes e uma escória, cada um no inventário do seu lado, gastando um ponto de cada eletrodo por tique; sem
 * os três eletrodos nada anda; duas pilhas de cobre com um estanho só fazem um bronze (os aditivos se repartem); a
 * redstone para e a chave de fenda inverte; cada coisa entra e sai pela face certa; e os dois comparadores.
 */
public class ArcFurnaceGameTest {
    /** Casa da arena onde fica a (0, 0, 0) do molde; a escória sai em z −1 e as saídas em z 5, ainda na arena. */
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);
    private static final StoneMultiblock STRUCTURE = SWMultiblocks.ARC_FURNACE;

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
        GuideStructures.Structure structure = GuideStructures.ALL.get("arc_furnace");
        for (int y = 0; y < structure.sizeY(); y++) {
            for (int z = 0; z < structure.sizeZ(); z++) {
                for (int x = 0; x < structure.sizeX(); x++) {
                    String state = structure.at(x, y, z);
                    if (state == null) continue;
                    try {
                        helper.setBlock(at(x, y, z), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado de bloco que não se lê na planta do forno a arco: " + state);
                    }
                }
            }
        }
    }

    private static ArcFurnaceBlockEntity form(GameTestHelper helper, boolean electrodes) {
        build(helper);
        if (!STRUCTURE.tryForm(helper.getLevel(), helper.absolutePos(at(2, 0, 4)), front(helper))) {
            helper.fail("a planta do livro deveria formar o forno a arco com o martelo no caldeirão");
        }
        ArcFurnaceBlockEntity furnace = helper.getBlockEntity(at(ArcFurnaceBlockEntity.MASTER), ArcFurnaceBlockEntity.class);
        furnace.setStoredEnergy(ArcFurnaceBlockEntity.CAPACITY);
        if (electrodes) {
            for (int i = 0; i < ArcFurnaceBlockEntity.ELECTRODE_COUNT; i++) {
                furnace.inventory().setItem(ArcFurnaceBlockEntity.FIRST_ELECTRODE_SLOT + i, new ItemStack(SWItems.GRAPHITE_ELECTRODE.get()));
            }
        }
        return furnace;
    }

    /** Energia cheia a cada tique, como um cabo forte encostado atrás (o forno guarda menos que a receita gasta). */
    private static void keepCharged(GameTestHelper helper, ArcFurnaceBlockEntity furnace) {
        helper.onEachTick(() -> furnace.setStoredEnergy(ArcFurnaceBlockEntity.CAPACITY));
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

    private static long insert(GameTestHelper helper, BlockPos local, Direction side, Item item, int amount) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(local)), side);
        helper.assertTrue(storage != null, "a casa " + local + " devia aceitar itens pela face " + side);
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(item), amount, transaction);
            transaction.commit();
            return inserted;
        }
    }

    private static int progress(ArcFurnaceBlockEntity furnace, int slot) {
        return furnace.data().get(ArcFurnaceBlockEntity.DATA_PROGRESS + slot);
    }

    /** As 77 casas viram o forno; quebrar o caldeirão formado devolve o caldeirão, e o resto volta como estava. */
    @GameTest(maxTicks = 20)
    public void guideBlueprintFormsAndComesBack(GameTestHelper helper) {
        form(helper, false);
        StoneMultiblockGameTest.expectFormed(helper, STRUCTURE, helper.absolutePos(at(ArcFurnaceBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(2, 0, 4)), true);
        helper.assertItemEntityPresent(Items.CAULDRON, at(2, 0, 4), 2.0);
        var slab = helper.getBlockState(at(1, 0, 1));
        helper.assertTrue(slab.is(SWBlocks.SHEETMETAL_SLAB.get("sheetmetal_steel").get()) && slab.getValue(SlabBlock.TYPE) == SlabType.BOTTOM,
                "a laje do chão devia voltar laje de baixo: " + slab);
        helper.assertBlockPresent(SWBlocks.REINFORCED_BLAST_BRICK.get(), at(2, 1, 2));
        helper.assertBlockPresent(SWBlocks.LIGHT_ENGINEERING.get(), at(2, 1, 0));
        helper.assertBlockPresent(SWBlocks.RS_ENGINEERING.get(), at(0, 1, 4));
        helper.assertBlockPresent(SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(), at(0, 0, 4));
        helper.succeed();
    }

    /** Um minério de ferro: dois lingotes no baú da frente e uma escória no de trás, 200 pontos de cada eletrodo. */
    @GameTest(maxTicks = 300)
    public void oreGivesTwoIngotsAndSlag(GameTestHelper helper) {
        ArcFurnaceBlockEntity furnace = form(helper, true);
        keepCharged(helper, furnace);
        ChestBlockEntity front = chest(helper, ArcFurnaceBlockEntity.OUTPUT_TARGET);
        ChestBlockEntity back = chest(helper, ArcFurnaceBlockEntity.SLAG_TARGET);
        helper.assertValueEqual(1L, insert(helper, ArcFurnaceBlockEntity.INPUT, Direction.UP, Items.IRON_ORE, 1), "minério aceito");
        helper.succeedWhen(() -> {
            helper.assertValueEqual(count(front, Items.IRON_INGOT), 2, "lingotes de ferro no baú da frente");
            helper.assertValueEqual(count(back, item("slag")), 1, "escórias no baú de trás");
            for (int i = 0; i < ArcFurnaceBlockEntity.ELECTRODE_COUNT; i++) {
                helper.assertValueEqual(furnace.inventory().getItem(ArcFurnaceBlockEntity.FIRST_ELECTRODE_SLOT + i).getDamageValue(), 200,
                        "desgaste do eletrodo " + (i + 1));
            }
        });
    }

    @GameTest(maxTicks = 60)
    public void withoutTheThreeElectrodesNothingMelts(GameTestHelper helper) {
        ArcFurnaceBlockEntity furnace = form(helper, true);
        furnace.inventory().setItem(ArcFurnaceBlockEntity.FIRST_ELECTRODE_SLOT + 1, ItemStack.EMPTY);
        helper.assertValueEqual(1L, insert(helper, ArcFurnaceBlockEntity.INPUT, Direction.UP, Items.IRON_ORE, 1), "minério aceito");
        helper.runAfterDelay(40, () -> {
            helper.assertValueEqual(furnace.queueSize(), 1, "processos na fila");
            helper.assertValueEqual(progress(furnace, 0), 0, "andamento sem o eletrodo do meio");
            helper.assertValueEqual(furnace.storedEnergy(), ArcFurnaceBlockEntity.CAPACITY, "energia sem o eletrodo do meio");
            helper.succeed();
        });
    }

    /** Duas pilhas de três cobres e um estanho só: um processo, quatro bronzes, e os outros três cobres ficam. */
    @GameTest(maxTicks = 200)
    public void additivesAreShared(GameTestHelper helper) {
        ArcFurnaceBlockEntity furnace = form(helper, true);
        keepCharged(helper, furnace);
        ChestBlockEntity front = chest(helper, ArcFurnaceBlockEntity.OUTPUT_TARGET);
        furnace.inventory().setItem(0, new ItemStack(Items.COPPER_INGOT, 3));
        furnace.inventory().setItem(1, new ItemStack(Items.COPPER_INGOT, 3));
        furnace.inventory().setItem(ArcFurnaceBlockEntity.FIRST_ADDITIVE_SLOT, new ItemStack(item("ingot_tin")));
        helper.runAfterDelay(20, () -> helper.assertValueEqual(furnace.queueSize(), 1, "processos com um estanho só"));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(count(front, item("ingot_bronze")), 4, "bronzes no baú da frente");
            int copper = furnace.inventory().getItem(0).getCount() + furnace.inventory().getItem(1).getCount();
            helper.assertValueEqual(copper, 3, "cobres que sobraram");
            helper.assertTrue(furnace.inventory().getItem(ArcFurnaceBlockEntity.FIRST_ADDITIVE_SLOT).isEmpty(), "o estanho devia ter sido gasto");
        });
    }

    @GameTest(maxTicks = 220)
    public void redstoneStopsAndTheScrewdriverInverts(GameTestHelper helper) {
        ArcFurnaceBlockEntity furnace = form(helper, true);
        keepCharged(helper, furnace);
        ChestBlockEntity front = chest(helper, ArcFurnaceBlockEntity.OUTPUT_TARGET);
        helper.setBlock(at(-1, 1, 4), Blocks.REDSTONE_BLOCK);
        furnace.inventory().setItem(0, new ItemStack(item("dust_iron")));
        helper.runAfterDelay(30, () -> {
            helper.assertValueEqual(progress(furnace, 0), -1, "com sinal o forno nem devia pôr o processo");
            furnace.toggleRedstone();
        });
        helper.succeedWhen(() -> helper.assertValueEqual(count(front, Items.IRON_INGOT), 1, "lingotes depois da chave de fenda"));
    }

    /** Uma receita com item que não existe some calada na carga; aqui ela grita. */
    @GameTest(maxTicks = 5)
    public void everyArcFurnaceRecipeLoads(GameTestHelper helper) {
        var recipes = net.industrialnexus.steelworks.recipe.SWRecipes.ARC_FURNACE;
        helper.assertValueEqual(recipes.loaded().size(), 44, "receitas de forno a arco no disco");
        helper.assertValueEqual(recipes.all().size(), recipes.loaded().size(), "receitas de forno a arco que carregaram");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void everythingGoesThroughItsOwnFace(GameTestHelper helper) {
        form(helper, false);
        Direction front = front(helper), back = front.getOpposite();
        var level = helper.getLevel();
        for (BlockPos energy : ArcFurnaceBlockEntity.ENERGY) {
            helper.assertTrue(CraftEnergyApi.NODE.find(level, helper.absolutePos(at(energy)), back) != null, "energia pelas costas de " + energy);
            helper.assertTrue(CraftEnergyApi.NODE.find(level, helper.absolutePos(at(energy)), Direction.UP) == null, "energia por cima de " + energy);
        }
        helper.assertTrue(CraftEnergyApi.NODE.find(level, helper.absolutePos(at(2, 2, 0)), back) == null, "a engenharia de cima não recebe energia");
        helper.assertValueEqual(insert(helper, ArcFurnaceBlockEntity.INPUT, Direction.UP, Items.STICK, 1), 0L, "graveto pela entrada");
        helper.assertValueEqual(insert(helper, ArcFurnaceBlockEntity.INPUT, Direction.NORTH, Items.IRON_ORE, 1), 1L, "minério pela entrada");
        helper.assertValueEqual(insert(helper, ArcFurnaceBlockEntity.ADDITIVES, Direction.UP, item("dust_coke"), 1), 1L, "pó de coque pelos aditivos");
        helper.assertValueEqual(insert(helper, ArcFurnaceBlockEntity.ADDITIVES, Direction.UP, Items.IRON_ORE, 1), 0L, "minério pelos aditivos");
        BlockPos output = helper.absolutePos(at(ArcFurnaceBlockEntity.OUTPUT)), slag = helper.absolutePos(at(ArcFurnaceBlockEntity.SLAG));
        helper.assertTrue(ItemStorage.SIDED.find(level, output, front) != null, "as saídas pela frente do caldeirão");
        helper.assertTrue(ItemStorage.SIDED.find(level, output, Direction.UP) == null, "nada por cima do caldeirão");
        helper.assertTrue(ItemStorage.SIDED.find(level, slag, back) != null, "a escória pelas costas da chapa do meio");
        helper.assertTrue(ItemStorage.SIDED.find(level, slag, front) == null, "nada pela frente da chapa do meio");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void twoComparators(GameTestHelper helper) {
        ArcFurnaceBlockEntity furnace = form(helper, true);
        helper.assertValueEqual(furnace.comparator(ArcFurnaceBlockEntity.ELECTRODE_COMPARATOR), 15, "eletrodos novos");
        furnace.inventory().getItem(ArcFurnaceBlockEntity.FIRST_ELECTRODE_SLOT).setDamageValue(48_000);
        helper.assertValueEqual(furnace.comparator(ArcFurnaceBlockEntity.ELECTRODE_COMPARATOR), 8, "um eletrodo pela metade");
        furnace.inventory().setItem(ArcFurnaceBlockEntity.FIRST_ELECTRODE_SLOT + 2, ItemStack.EMPTY);
        helper.assertValueEqual(furnace.comparator(ArcFurnaceBlockEntity.ELECTRODE_COMPARATOR), 0, "faltando um eletrodo");
        helper.assertValueEqual(furnace.comparator(ArcFurnaceBlockEntity.REDSTONE), 0, "entradas vazias");
        furnace.inventory().setItem(0, new ItemStack(Items.IRON_ORE, 64));
        helper.assertValueEqual(furnace.comparator(ArcFurnaceBlockEntity.REDSTONE), 2, "uma entrada cheia de doze");
        helper.succeed();
    }
}
