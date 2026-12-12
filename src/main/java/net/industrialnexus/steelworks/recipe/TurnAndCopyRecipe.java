package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

/**
 * Receita de bancada que também vale girada um quarto ({@code quarter_turn}, e espelhada, como a normal) ou, nas de 3×3,
 * com o anel de fora girado um oitavo ({@code eighth_turn}); e que copia para o resultado os componentes das casas
 * listadas ({@code TurnAndCopyRecipe} do IE) — o caixote reforçado leva o conteúdo do caixote do meio.
 */
public class TurnAndCopyRecipe extends ShapedRecipe {
    /** {@code eighthTurnMap}: a casa i da bancada lê a casa {@code i + EIGHTH[i]} do molde. */
    private static final int[] EIGHTH = {3, -1, -1, 3, 0, -3, 1, 1, -3};

    /** Quem monta a receita a partir dos campos (a do revólver usa os mesmos). */
    public interface Factory<R extends TurnAndCopyRecipe> {
        R create(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book, ShapedRecipePattern pattern, ItemStackTemplate result,
                 boolean quarterTurn, boolean eighthTurn, List<Integer> copySlots);
    }

    public static <R extends TurnAndCopyRecipe> MapCodec<R> mapCodec(Factory<R> factory) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
                CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
                ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> ((TurnAndCopyRecipe) recipe).pattern),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> ((TurnAndCopyRecipe) recipe).result),
                Codec.BOOL.optionalFieldOf("quarter_turn", false).forGetter(recipe -> ((TurnAndCopyRecipe) recipe).quarterTurn),
                Codec.BOOL.optionalFieldOf("eighth_turn", false).forGetter(recipe -> ((TurnAndCopyRecipe) recipe).eighthTurn),
                Codec.INT.listOf().optionalFieldOf("copy_slots", List.of()).forGetter(recipe -> ((TurnAndCopyRecipe) recipe).copySlots)
        ).apply(instance, factory::create));
    }

    public static <R extends TurnAndCopyRecipe> StreamCodec<RegistryFriendlyByteBuf, R> streamCodec(Factory<R> factory) {
        return StreamCodec.composite(
                Recipe.CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
                CraftingRecipe.CraftingBookInfo.STREAM_CODEC, recipe -> recipe.bookInfo,
                ShapedRecipePattern.STREAM_CODEC, recipe -> ((TurnAndCopyRecipe) recipe).pattern,
                ItemStackTemplate.STREAM_CODEC, recipe -> ((TurnAndCopyRecipe) recipe).result,
                ByteBufCodecs.BOOL, recipe -> ((TurnAndCopyRecipe) recipe).quarterTurn,
                ByteBufCodecs.BOOL, recipe -> ((TurnAndCopyRecipe) recipe).eighthTurn,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), recipe -> ((TurnAndCopyRecipe) recipe).copySlots,
                factory::create);
    }

    public static final MapCodec<TurnAndCopyRecipe> MAP_CODEC = mapCodec(TurnAndCopyRecipe::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, TurnAndCopyRecipe> STREAM_CODEC = streamCodec(TurnAndCopyRecipe::new);
    public static final RecipeSerializer<TurnAndCopyRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final ShapedRecipePattern pattern;
    private final ItemStackTemplate result;
    private final boolean quarterTurn;
    private final boolean eighthTurn;
    private final List<Integer> copySlots;

    public TurnAndCopyRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book, ShapedRecipePattern pattern,
                             ItemStackTemplate result, boolean quarterTurn, boolean eighthTurn, List<Integer> copySlots) {
        super(common, book, pattern, result);
        this.pattern = pattern;
        this.result = result;
        this.quarterTurn = quarterTurn;
        this.eighthTurn = eighthTurn && pattern.width() == 3 && pattern.height() == 3;
        this.copySlots = List.copyOf(copySlots);
    }

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Steelworks.id("turn_and_copy"), SERIALIZER);
    }

    public List<Integer> copySlots() {
        return this.copySlots;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (super.matches(input, level)) return true;
        if (input.ingredientCount() != placementInfo().ingredients().size()) return false;
        int width = this.pattern.width(), height = this.pattern.height();
        for (boolean mirrored : new boolean[]{false, true}) {
            // {@code MatchLocation.getListIndex}: o espelho é pela largura do molde, depois o giro
            if (this.quarterTurn && fits(input, (x, y) -> {
                int column = mirrored ? width - 1 - x : x;
                return column >= 0 && column < height && y >= 0 && y < width ? column * width + (height - 1 - y) : -1;
            })) return true;
            if (this.eighthTurn && fits(input, (x, y) -> {
                int column = mirrored ? 2 - x : x;
                int i = y * 3 + column;
                return i + EIGHTH[i];
            })) return true;
        }
        return false;
    }

    private interface Index {
        /** A casa do molde que a casa (x, y) da bancada lê; fora do molde, -1 (a casa tem de estar vazia). */
        int of(int x, int y);
    }

    private boolean fits(CraftingInput input, Index index) {
        List<Optional<Ingredient>> ingredients = this.pattern.ingredients();
        for (int y = 0; y < input.height(); y++) {
            for (int x = 0; x < input.width(); x++) {
                int i = index.of(x, y);
                Optional<Ingredient> target = i >= 0 && i < ingredients.size() ? ingredients.get(i) : Optional.empty();
                if (!Ingredient.testOptionalIngredient(target, input.getItem(x, y))) return false;
            }
        }
        return true;
    }

    /** O resultado leva o que foi posto à mão nos itens das casas listadas (o conteúdo do caixote, o nome). */
    /** O resultado da receita sem copiar nada. */
    protected ItemStack plainResult(CraftingInput input) {
        return super.assemble(input);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack out = super.assemble(input);
        for (int slot : this.copySlots) {
            if (slot < input.size()) out.applyComponents(input.getItem(slot).getComponentsPatch());
        }
        return out;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return (RecipeSerializer<ShapedRecipe>) (RecipeSerializer<?>) SERIALIZER;
    }
}
