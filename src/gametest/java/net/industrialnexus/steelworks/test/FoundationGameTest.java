package net.industrialnexus.steelworks.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.HempBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootTable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Fatia 1 do Steelworks: blocos, itens, minérios, receitas convertidas do IE e o cânhamo. */
public class FoundationGameTest {

    @GameTest(maxTicks = 20)
    public void everyBlockHasItsLootTable(GameTestHelper helper) {
        var registries = helper.getLevel().getServer().reloadableRegistries();
        List<String> missing = new ArrayList<>();
        for (RegistryObject<Block> entry : SWBlocks.BLOCKS.getEntries()) {
            // a luz falsa do holofote é ar: não se quebra nem dá nada (a tabela do IE dá ar)
            if (entry.get() == SWBlocks.FAKE_LIGHT.get()) continue;
            Optional<ResourceKey<LootTable>> key = entry.get().getLootTable();
            if (key.isEmpty() || registries.getLootTable(key.get()) == LootTable.EMPTY) missing.add(entry.getId().toString());
        }
        if (!missing.isEmpty()) helper.fail(missing.size() + " blocos sem saque: " + missing);
        helper.succeed();
    }

    /** Todo item tem nome em português e em inglês e uma definição de modelo. */
    @GameTest(maxTicks = 20)
    public void everyItemHasNamesAndModel(GameTestHelper helper) {
        JsonObject pt = json("/assets/industrialnexus/lang/pt_br.json");
        JsonObject en = json("/assets/industrialnexus/lang/en_us.json");
        List<String> missing = new ArrayList<>();
        for (RegistryObject<Item> entry : SWItems.ITEMS.getEntries()) {
            String key = entry.get().getDescriptionId();
            if (!pt.has(key)) missing.add("pt:" + key);
            if (!en.has(key)) missing.add("en:" + key);
            if (Steelworks.class.getResource("/assets/industrialnexus/items/" + entry.getId().getPath() + ".json") == null) {
                missing.add("modelo:" + entry.getId().getPath());
            }
        }
        if (!pt.has("itemGroup.industrialnexus.steelworks")) missing.add("aba");
        if (!missing.isEmpty()) helper.fail(missing.size() + " faltando: " + missing);
        helper.succeed();
    }

    /** Minério novo dá o metal bruto com picareta; o chumbo e o urânio continuam os do Core. */
    @GameTest(maxTicks = 20)
    public void oresDropRawMetal(GameTestHelper helper) {
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        expectDrop(helper, SWBlocks.ALUMINUM_ORE.get(), pick, SWItems.RAW_ALUMINUM.get());
        expectDrop(helper, SWBlocks.DEEPSLATE_SILVER_ORE.get(), pick, SWItems.RAW_SILVER.get());
        expectDrop(helper, SWBlocks.NICKEL_ORE.get(), pick, SWItems.RAW_NICKEL.get());
        expectDrop(helper, SWBlocks.RAW_ALUMINUM_BLOCK.get(), pick, SWBlocks.RAW_ALUMINUM_BLOCK.get().asItem());
        var placed = helper.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        for (String vein : List.of("bauxite", "silver", "nickel", "deep_nickel")) {
            if (placed.get(ResourceKey.create(Registries.PLACED_FEATURE, Steelworks.id("steelworks/" + vein))).isEmpty()) {
                helper.fail("veio sem feição colocada: " + vein);
            }
        }
        helper.succeed();
    }

    /** As receitas de bancada do IE, já com os itens do Nexus. */
    @GameTest(maxTicks = 20)
    public void craftingFromIE(GameTestHelper helper) {
        Item hammer = item("hammer"), cutter = item("cutter");
        expectCraft(helper, List.of(stack(SWItems.INGOT_ALUMINUM.get()), stack(hammer)), 2, 1, SWItems.PLATES.get("aluminum").get(), 1);
        expectCraft(helper, List.of(stack(SWItems.RAW_ALUMINUM.get()), stack(hammer)), 2, 1, SWItems.DUSTS.get("aluminum").get(), 1);
        expectCraft(helper, Collections.nCopies(9, stack(SWItems.NUGGETS.get("aluminum").get())), 3, 3, SWItems.INGOT_ALUMINUM.get(), 1);
        expectCraft(helper, List.of(stack(item("ingot_lead"))), 1, 1, SWItems.NUGGETS.get("lead").get(), 9);
        // o fio de cobre sai do cabo desencapado; placa + cortador continua dando cabo
        expectCraft(helper, List.of(stack(item("cable_copper")), stack(cutter)), 2, 1, SWItems.WIRES.get("copper").get(), 1);
        expectCraft(helper, List.of(stack(item("plate_copper")), stack(cutter)), 2, 1, item("cable_copper"), 2);
        expectCraft(helper, List.of(stack(SWItems.PLATES.get("electrum").get()), stack(cutter)), 2, 1, SWItems.WIRES.get("electrum").get(), 1);

        // madeira tratada: oito tábuas em volta de um balde de creosoto, e o balde volta vazio
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        for (int i = 0; i < 9; i++) grid.set(i, i == 4 ? stack(item("creosote_bucket")) : stack(Items.OAK_PLANKS));
        CraftingInput input = CraftingInput.of(3, 3, grid);
        RecipeHolder<CraftingRecipe> treated = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow(() -> helper.assertionException("madeira tratada sem receita"));
        ItemStack planks = treated.value().assemble(input);
        helper.assertTrue(planks.is(SWBlocks.TREATED_WOOD.get("horizontal").get().asItem()) && planks.getCount() == 8,
                "madeira tratada deveria dar 8 tábuas, deu " + planks);
        helper.assertTrue(treated.value().getRemainingItems(input).stream().anyMatch(s -> s.is(Items.BUCKET)), "o balde deveria voltar");

        // tijolo de coqueria: argila, tijolos e arenito
        List<ItemStack> coke = List.of(stack(Items.CLAY_BALL), stack(Items.BRICK), stack(Items.CLAY_BALL),
                stack(Items.BRICK), stack(Items.SANDSTONE), stack(Items.BRICK),
                stack(Items.CLAY_BALL), stack(Items.BRICK), stack(Items.CLAY_BALL));
        expectCraft(helper, coke, 3, 3, SWBlocks.COKE_BRICK.get().asItem(), 3);

        // fornalha
        ServerLevel level = helper.getLevel();
        ItemStack ingot = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack(SWItems.RAW_ALUMINUM.get())), level)
                .map(r -> r.value().assemble(new SingleRecipeInput(stack(SWItems.RAW_ALUMINUM.get())))).orElse(ItemStack.EMPTY);
        helper.assertTrue(ingot.is(SWItems.INGOT_ALUMINUM.get()), "bauxita bruta deveria virar lingote de alumínio, deu " + ingot);
        helper.succeed();
    }

    /**
     * Fatia 4: componente mecânico (quatro placas e um cobre), bloco de engenharia leve (chapas, componentes e cobre, dá
     * quatro) e o vidro isolante do forno de liga (dois vidros e um pó de ferro dão dois).
     */
    @GameTest(maxTicks = 20)
    public void componentsAndEngineeringBlocks(GameTestHelper helper) {
        ItemStack plate = stack(item("plate_iron")), copper = stack(Items.COPPER_INGOT), none = ItemStack.EMPTY;
        expectCraft(helper, List.of(plate, none, plate, none, copper, none, plate, none, plate), 3, 3, SWItems.COMPONENT_IRON.get(), 1);
        ItemStack sheet = stack(SWBlocks.SHEETMETAL.get("sheetmetal_iron").get().asItem()), component = stack(SWItems.COMPONENT_IRON.get());
        expectCraft(helper, List.of(sheet, component, sheet, component, copper, component, sheet, component, sheet), 3, 3,
                SWBlocks.LIGHT_ENGINEERING.get().asItem(), 4);
        ItemStack redstone = stack(Items.REDSTONE);
        expectCraft(helper, List.of(sheet, redstone, sheet, redstone, copper, redstone, sheet, redstone, sheet), 3, 3,
                SWBlocks.RS_ENGINEERING.get().asItem(), 4);

        var glass = net.industrialnexus.steelworks.recipe.SWRecipes.alloy(new ItemStack(Items.GLASS, 2), stack(item("dust_iron")));
        helper.assertTrue(glass != null && glass.result() == SWBlocks.INSULATING_GLASS.get().asItem() && glass.resultCount() == 2,
                "dois vidros e um pó de ferro deveriam dar dois vidros isolantes no forno de liga");
        helper.succeed();
    }

    /** O cânhamo cresce até a idade 4 e então ganha a metade de cima, que dá fibra. */
    @GameTest(maxTicks = 20)
    public void hempGrowsItsTopHalf(GameTestHelper helper) {
        BlockPos soil = new BlockPos(1, 1, 1), plant = soil.above(), top = plant.above();
        helper.setBlock(soil, Blocks.FARMLAND);
        helper.setBlock(plant, SWBlocks.HEMP.get().getStateForAge(4));
        helper.setBlock(top, Blocks.AIR);
        HempBlock hemp = SWBlocks.HEMP.get();
        hemp.growCrops(helper.getLevel(), helper.absolutePos(plant), helper.getBlockState(plant));
        BlockState upper = helper.getBlockState(top);
        helper.assertTrue(upper.is(hemp) && upper.getValue(HempBlock.HALF) == DoubleBlockHalf.UPPER, "faltou a metade de cima: " + upper);
        List<ItemStack> drops = Block.getDrops(upper, helper.getLevel(), helper.absolutePos(top), null, null, ItemStack.EMPTY);
        helper.assertTrue(drops.stream().anyMatch(s -> s.is(SWItems.HEMP_FIBER.get())), "a metade de cima deveria dar fibra: " + drops);
        helper.succeed();
    }

    private static void expectDrop(GameTestHelper helper, Block block, ItemStack tool, Item expected) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, block);
        List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(pos), null, null, tool);
        helper.assertTrue(drops.stream().anyMatch(s -> s.is(expected)), block + " deveria dar " + expected + ", deu " + drops);
    }

    private static void expectCraft(GameTestHelper helper, List<ItemStack> grid, int width, int height, Item expected, int count) {
        CraftingInput input = CraftingInput.of(width, height, grid);
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(expected) && result.getCount() == count,
                grid + " deveria dar " + count + "× " + expected + ", deu " + result);
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", path));
    }

    private static ItemStack stack(Item item) {
        return new ItemStack(item);
    }

    private static JsonObject json(String resource) {
        try (InputStream in = Steelworks.class.getResourceAsStream(resource)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("não li " + resource, e);
        }
    }
}
