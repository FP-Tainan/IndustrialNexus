package net.industrialnexus.steelworks.test;

import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

/**
 * Fatia 8m do Steelworks, segunda parte: as figuras para estandarte do IE. Cada uma leva as estampas da etiqueta dela
 * ao tear; a planta delas sai da bancada, e na prancheta cada figura pede papel e o que ela mostra.
 */
public class BannerPatternGameTest {
    /** Quantas estampas cada figura traz ({@code IEBannerPatterns}): a ferramenta inteira, a cabeça e o cabo; o lobo e os lados. */
    private static final Map<String, Integer> PATTERNS = Map.of("hammer", 3, "wirecutter", 3, "screwdriver", 3, "bevels", 1, "ornate", 1,
            "treated_wood", 1, "windmill", 1, "warning", 12, "wolf", 3);

    @GameTest(maxTicks = 20)
    public void eachPatternBringsItsDesigns(GameTestHelper helper) {
        helper.assertValueEqual(SWItems.BANNER_PATTERNS.size(), PATTERNS.size(), "nove figuras");
        for (Map.Entry<String, Integer> entry : PATTERNS.entrySet()) {
            ItemStack stack = new ItemStack(SWItems.BANNER_PATTERNS.get(entry.getKey()).get());
            HolderSet<BannerPattern> designs = stack.get(DataComponents.PROVIDES_BANNER_PATTERNS);
            helper.assertTrue(designs != null, entry.getKey() + ": a figura diz as estampas dela");
            helper.assertValueEqual(designs.size(), entry.getValue(), entry.getKey() + ": quantas estampas");
            helper.assertTrue(designs.stream().allMatch(holder -> holder.unwrapKey().orElseThrow().identifier().getNamespace().equals("industrialnexus")),
                    entry.getKey() + ": as estampas são do Nexus");
            helper.assertTrue(stack.is(ItemTags.LOOM_PATTERNS), entry.getKey() + ": entra no tear");
            helper.assertValueEqual(stack.getMaxStackSize(), 64, entry.getKey() + ": empilha até 64");
        }
        helper.succeed();
    }

    /** No tear: estandarte branco, corante preto e a figura do martelo dão o estandarte com o martelo inteiro. */
    @GameTest(maxTicks = 20)
    public void theLoomPaintsTheHammer(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        LoomMenu loom = new LoomMenu(9, player.getInventory());
        loom.getBannerSlot().set(new ItemStack(Items.BANNER.white()));
        loom.getDyeSlot().set(new ItemStack(Items.DYE.black()));
        loom.getPatternSlot().set(new ItemStack(SWItems.BANNER_PATTERNS.get("hammer").get()));
        List<Holder<BannerPattern>> designs = loom.getSelectablePatterns();
        helper.assertValueEqual(designs.size(), 3, "o martelo inteiro, a cabeça e o cabo");
        helper.assertTrue(loom.clickMenuButton(player, 0), "escolhe a primeira estampa");
        ItemStack result = loom.getResultSlot().getItem();
        BannerPatternLayers layers = result.get(DataComponents.BANNER_PATTERNS);
        helper.assertTrue(layers != null && layers.layers().size() == 1, "uma camada no estandarte");
        helper.assertTrue(layers.layers().get(0).pattern().is(Steelworks.id("hammer")), "a camada é o martelo: " + layers.layers().get(0).pattern());
        helper.succeed();
    }

    /** A planta das figuras sai da bancada (estandarte, corante azul, papel) e leva as nove receitas, na ordem dos ids. */
    @GameTest(maxTicks = 20)
    public void theBlueprintMakesThePatterns(GameTestHelper helper) {
        ItemStack banner = new ItemStack(Items.BANNER.red()), dye = new ItemStack(Items.DYE.blue()), paper = new ItemStack(Items.PAPER);
        CraftingInput input = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, banner, ItemStack.EMPTY, dye, dye, dye, paper, paper, paper));
        RecipeHolder<CraftingRecipe> recipe = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElse(null);
        helper.assertTrue(recipe != null, "a planta das figuras sai da bancada");
        ItemStack blueprint = recipe.value().assemble(input);
        helper.assertValueEqual(BlueprintItem.category(blueprint), "bannerpatterns", "a planta das figuras");

        List<SWRecipes.Blueprint> recipes = SWRecipes.blueprints("bannerpatterns");
        List<Item> results = recipes.stream().map(SWRecipes.Blueprint::result).toList();
        List<Item> expected = List.of("bevels", "hammer", "ornate", "screwdriver", "treated_wood", "warning", "windmill", "wirecutter", "wolf")
                .stream().map(name -> (Item) SWItems.BANNER_PATTERNS.get(name).get()).toList();
        helper.assertTrue(results.equals(expected), "as figuras: " + results);
        SWRecipes.Blueprint hammer = recipes.get(1);
        helper.assertTrue(hammer.inputs().get(0).test().test(new ItemStack(Items.PAPER)), "papel");
        helper.assertTrue(hammer.inputs().get(1).test().test(new ItemStack(net.industrialnexus.energy.content.CEItems.HAMMER.get())), "e o martelo");
        SWRecipes.Blueprint warning = recipes.get(5);
        helper.assertTrue(warning.inputs().get(1).test().test(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Steelworks.id("warning_sign_turret")))), "qualquer placa de aviso");
        helper.succeed();
    }
}
