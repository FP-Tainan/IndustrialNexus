package net.industrialnexus.steelworks.recipe;

import java.util.List;

import com.mojang.serialization.MapCodec;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.industrialnexus.steelworks.item.RevolverPerks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/**
 * A montagem do revólver ({@code RevolverAssemblyRecipe}): as qualidades do cão, do tambor e do cano (as casas de
 * {@code copy_slots}) se juntam no revólver — cadência e barulho multiplicando, sorte somando.
 */
public class RevolverAssemblyRecipe extends TurnAndCopyRecipe {
    public static final MapCodec<RevolverAssemblyRecipe> MAP_CODEC = mapCodec(RevolverAssemblyRecipe::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, RevolverAssemblyRecipe> STREAM_CODEC = streamCodec(RevolverAssemblyRecipe::new);
    public static final RecipeSerializer<RevolverAssemblyRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public RevolverAssemblyRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book, ShapedRecipePattern pattern,
                                  ItemStackTemplate result, boolean quarterTurn, boolean eighthTurn, List<Integer> copySlots) {
        super(common, book, pattern, result, quarterTurn, eighthTurn, copySlots);
    }

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Steelworks.id("revolver_assembly"), SERIALIZER);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack out = plainResult(input);
        RevolverPerks merged = RevolverPerks.EMPTY;
        for (int slot : copySlots()) {
            if (slot >= input.size()) continue;
            RevolverPerks perks = input.getItem(slot).get(SWComponents.REVOLVER_PERKS.get());
            if (perks != null) merged = merged.merge(perks);
        }
        if (!merged.isEmpty()) {
            out.set(SWComponents.REVOLVER_PERKS.get(), merged);
            RevolverItem.applyBase(out);
        }
        return out;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return (RecipeSerializer<ShapedRecipe>) (RecipeSerializer<?>) SERIALIZER;
    }
}
