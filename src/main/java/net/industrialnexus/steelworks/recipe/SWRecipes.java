package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * Receitas das máquinas de pedra do Steelworks, lidas dos datapacks em {@code steelworks/<máquina>/}. Os arquivos
 * saem do gerador ({@code docs/ferramentas/steelworks.mjs}), convertidos das receitas do IE.
 */
public final class SWRecipes {
    private SWRecipes() {}

    /** Item e quantidade de uma saída. */
    public record Output(Identifier id, int count) {
        static final Codec<Output> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Output::id),
                Codec.INT.optionalFieldOf("count", 1).forGetter(Output::count)
        ).apply(i, Output::new));
    }

    /**
     * Coqueria ({@code CokeOvenRecipe}): cada item da entrada vira {@code result} e {@code creosote} mB de creosoto.
     * A coqueria assa até {@code batch} itens de uma vez, no mesmo {@code time}.
     */
    public record CokeOvenJson(String input, int batch, Output result, int creosote, int time) {
        static final Codec<CokeOvenJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(CokeOvenJson::input),
                Codec.INT.optionalFieldOf("batch", 1).forGetter(CokeOvenJson::batch),
                Output.CODEC.fieldOf("result").forGetter(CokeOvenJson::result),
                Codec.INT.optionalFieldOf("creosote", 0).forGetter(CokeOvenJson::creosote),
                Codec.INT.fieldOf("time").forGetter(CokeOvenJson::time)
        ).apply(i, CokeOvenJson::new));
    }

    /** Alto-forno ({@code BlastFurnaceRecipe}): gasta {@code count} da entrada e dá o resultado mais a escória. */
    public record BlastFurnaceJson(String input, int count, Output result, Optional<Output> slag, int time) {
        static final Codec<BlastFurnaceJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(BlastFurnaceJson::input),
                Codec.INT.optionalFieldOf("count", 1).forGetter(BlastFurnaceJson::count),
                Output.CODEC.fieldOf("result").forGetter(BlastFurnaceJson::result),
                Output.CODEC.optionalFieldOf("slag").forGetter(BlastFurnaceJson::slag),
                Codec.INT.fieldOf("time").forGetter(BlastFurnaceJson::time)
        ).apply(i, BlastFurnaceJson::new));
    }

    /** Combustível do alto-forno ({@code BlastFurnaceFuel}): quantos ticks de fogo um item dá. */
    public record BlastFuelJson(String input, int time) {
        static final Codec<BlastFuelJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(BlastFuelJson::input),
                Codec.INT.fieldOf("time").forGetter(BlastFuelJson::time)
        ).apply(i, BlastFuelJson::new));
    }

    public record CokeOven(Identifier id, Predicate<ItemStack> input, int batch, Item result, int resultCount, int creosote, int time) {
        public ItemStack output() {
            return new ItemStack(this.result, this.resultCount);
        }
    }

    public record BlastFurnace(Identifier id, Predicate<ItemStack> input, int count, Item result, int resultCount,
                               @Nullable Item slag, int slagCount, int time) {
        public ItemStack output() {
            return new ItemStack(this.result, this.resultCount);
        }

        public ItemStack slagOutput() {
            return this.slag == null ? ItemStack.EMPTY : new ItemStack(this.slag, this.slagCount);
        }
    }

    public record BlastFuel(Identifier id, Predicate<ItemStack> input, int time) {}

    public static final Listener<CokeOvenJson, CokeOven> COKE_OVEN = new Listener<>("coke_oven", CokeOvenJson.CODEC,
            (id, json) -> parse(json.input()).flatMap(input -> item(json.result().id()).map(result ->
                    new CokeOven(id, input, Math.max(1, json.batch()), result, json.result().count(), json.creosote(), json.time()))));

    public static final Listener<BlastFurnaceJson, BlastFurnace> BLAST_FURNACE = new Listener<>("blast_furnace", BlastFurnaceJson.CODEC,
            (id, json) -> {
                Optional<Item> slag = json.slag().flatMap(s -> item(s.id()));
                if (json.slag().isPresent() && slag.isEmpty()) return Optional.empty();
                return parse(json.input()).flatMap(input -> item(json.result().id()).map(result ->
                        new BlastFurnace(id, input, Math.max(1, json.count()), result, json.result().count(),
                                slag.orElse(null), json.slag().map(Output::count).orElse(0), json.time())));
            });

    public static final Listener<BlastFuelJson, BlastFuel> BLAST_FUEL = new Listener<>("blast_furnace_fuel", BlastFuelJson.CODEC,
            (id, json) -> parse(json.input()).map(input -> new BlastFuel(id, input, json.time())));

    public static @Nullable CokeOven cokeOven(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (CokeOven recipe : COKE_OVEN.all()) if (recipe.input().test(stack)) return recipe;
        return null;
    }

    public static @Nullable BlastFurnace blastFurnace(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (BlastFurnace recipe : BLAST_FURNACE.all()) if (recipe.input().test(stack)) return recipe;
        return null;
    }

    /** Ticks de fogo que {@code stack} dá no alto-forno; 0 se não for combustível dele. */
    public static int blastFuelTime(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        for (BlastFuel fuel : BLAST_FUEL.all()) if (fuel.input().test(stack)) return fuel.time();
        return 0;
    }

    /** {@code "#etiqueta"} ou id de item; vazio se o item não existe. */
    static Optional<Predicate<ItemStack>> parse(String input) {
        if (input.startsWith("#")) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(input.substring(1)));
            return Optional.of(stack -> stack.is(tag));
        }
        return item(Identifier.parse(input)).map(item -> stack -> stack.is(item));
    }

    private static Optional<Item> item(Identifier id) {
        return BuiltInRegistries.ITEM.getOptional(id);
    }

    /** Lista de receitas de uma máquina, recarregada com os datapacks; a ordem é a dos ids. */
    public static final class Listener<J, R> extends SimpleJsonResourceReloadListener<J> {
        private final String machine;
        private final BiFunction<Identifier, J, Optional<R>> compile;
        private volatile List<R> recipes = List.of();

        Listener(String machine, Codec<J> codec, BiFunction<Identifier, J, Optional<R>> compile) {
            super(codec, FileToIdConverter.json("steelworks/" + machine));
            this.machine = machine;
            this.compile = compile;
        }

        public Identifier id() {
            return Steelworks.id("steelworks_" + this.machine);
        }

        public List<R> all() {
            return this.recipes;
        }

        /** Sem receitas carregadas: o cliente num servidor de fora não tem os datapacks. */
        public boolean isEmpty() {
            return this.recipes.isEmpty();
        }

        @Override
        protected void apply(Map<Identifier, J> loaded, ResourceManager manager, ProfilerFiller profiler) {
            List<R> compiled = new ArrayList<>();
            for (Map.Entry<Identifier, J> entry : new TreeMap<>(loaded).entrySet()) {
                Optional<R> recipe = this.compile.apply(entry.getKey(), entry.getValue());
                if (recipe.isPresent()) compiled.add(recipe.get());
                else Steelworks.LOGGER.warn("Receita de {} ignorada: {} usa item que não existe", this.machine, entry.getKey());
            }
            this.recipes = List.copyOf(compiled);
        }
    }
}
