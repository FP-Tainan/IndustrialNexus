package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.industrialnexus.steelworks.Steelworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStackTemplate;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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
        static final StreamCodec<ByteBuf, Output> STREAM_CODEC = StreamCodec.composite(
                Identifier.STREAM_CODEC, Output::id, ByteBufCodecs.VAR_INT, Output::count, Output::new);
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

    /** Entrada com quantidade ({@code IngredientWithSize}): {@code "#etiqueta"} ou id, e quantos itens gasta. */
    public record SizedJson(String input, int count) {
        static final Codec<SizedJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(SizedJson::input),
                Codec.INT.optionalFieldOf("count", 1).forGetter(SizedJson::count)
        ).apply(i, SizedJson::new));
        static final StreamCodec<ByteBuf, SizedJson> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, SizedJson::input, ByteBufCodecs.VAR_INT, SizedJson::count, SizedJson::new);
    }

    /**
     * Receita de planta ({@code BlueprintCraftingRecipe}): a categoria da planta (a do componente do item), as entradas
     * com quantidade e o resultado. O cliente recebe estas receitas do servidor para mostrar a prancheta.
     */
    public record BlueprintJson(String category, List<SizedJson> inputs, BlueprintOutput result) {
        static final Codec<BlueprintJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("category").forGetter(BlueprintJson::category),
                SizedJson.CODEC.listOf().fieldOf("inputs").forGetter(BlueprintJson::inputs),
                BlueprintOutput.CODEC.fieldOf("result").forGetter(BlueprintJson::result)
        ).apply(i, BlueprintJson::new));
        public static final StreamCodec<ByteBuf, BlueprintJson> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, BlueprintJson::category,
                SizedJson.STREAM_CODEC.apply(ByteBufCodecs.list()), BlueprintJson::inputs,
                BlueprintOutput.STREAM_CODEC, BlueprintJson::result, BlueprintJson::new);
    }

    /** O resultado de planta, que pode levar componentes: a cor dos sinalizadores verde e amarelo (fatia 8g). */
    public record BlueprintOutput(Identifier id, int count, net.minecraft.core.component.DataComponentPatch components) {
        static final Codec<BlueprintOutput> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(BlueprintOutput::id),
                Codec.INT.optionalFieldOf("count", 1).forGetter(BlueprintOutput::count),
                net.minecraft.core.component.DataComponentPatch.CODEC.optionalFieldOf("components",
                        net.minecraft.core.component.DataComponentPatch.EMPTY).forGetter(BlueprintOutput::components)
        ).apply(i, BlueprintOutput::new));
        static final StreamCodec<ByteBuf, BlueprintOutput> STREAM_CODEC = StreamCodec.composite(
                Identifier.STREAM_CODEC, BlueprintOutput::id, ByteBufCodecs.VAR_INT, BlueprintOutput::count,
                ByteBufCodecs.fromCodecTrusted(net.minecraft.core.component.DataComponentPatch.CODEC), BlueprintOutput::components, BlueprintOutput::new);
    }

    /** Forno de liga ({@code AlloyRecipe}): duas entradas, em qualquer ordem, viram um resultado. */
    public record AlloyJson(SizedJson input0, SizedJson input1, Output result, int time) {
        static final Codec<AlloyJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                SizedJson.CODEC.fieldOf("input0").forGetter(AlloyJson::input0),
                SizedJson.CODEC.fieldOf("input1").forGetter(AlloyJson::input1),
                Output.CODEC.fieldOf("result").forGetter(AlloyJson::result),
                Codec.INT.optionalFieldOf("time", 200).forGetter(AlloyJson::time)
        ).apply(i, AlloyJson::new));
    }

    /** Saída secundária com chance ({@code StackWithChance}). */
    public record ChanceJson(Output output, float chance) {
        static final Codec<ChanceJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Output.CODEC.fieldOf("output").forGetter(ChanceJson::output),
                Codec.FLOAT.fieldOf("chance").forGetter(ChanceJson::chance)
        ).apply(i, ChanceJson::new));
    }

    /** Britador ({@code CrusherRecipe}): uma entrada, a saída, as secundárias com chance e a energia em Flux. */
    public record CrusherJson(String input, Output result, List<ChanceJson> secondaries, int energy) {
        static final Codec<CrusherJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(CrusherJson::input),
                Output.CODEC.fieldOf("result").forGetter(CrusherJson::result),
                ChanceJson.CODEC.listOf().optionalFieldOf("secondaries", List.of()).forGetter(CrusherJson::secondaries),
                Codec.INT.fieldOf("energy").forGetter(CrusherJson::energy)
        ).apply(i, CrusherJson::new));
    }

    /** Prensa de metal ({@code MetalPressRecipe}): a entrada com quantidade, o molde, a saída e a energia em Flux. */
    public record MetalPressJson(String input, int count, Identifier mold, Output result, int energy) {
        static final Codec<MetalPressJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(MetalPressJson::input),
                Codec.INT.optionalFieldOf("count", 1).forGetter(MetalPressJson::count),
                Identifier.CODEC.fieldOf("mold").forGetter(MetalPressJson::mold),
                Output.CODEC.fieldOf("result").forGetter(MetalPressJson::result),
                Codec.INT.fieldOf("energy").forGetter(MetalPressJson::energy)
        ).apply(i, MetalPressJson::new));
    }

    /**
     * Serraria ({@code SawmillRecipe}): a entrada (um id, uma etiqueta ou uma lista deles), a tábua, o descascado
     * opcional, as sobras ao descascar e ao serrar e a energia em Flux.
     */
    public record SawmillJson(List<String> input, Output result, Optional<Output> stripped, List<Output> strippingSecondaries,
                              List<Output> secondaryOutputs, int energy) {
        private static final Codec<List<String>> INPUTS = Codec.withAlternative(Codec.STRING.listOf(), Codec.STRING.xmap(List::of, List::getFirst));
        static final Codec<SawmillJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                INPUTS.fieldOf("input").forGetter(SawmillJson::input),
                Output.CODEC.fieldOf("result").forGetter(SawmillJson::result),
                Output.CODEC.optionalFieldOf("stripped").forGetter(SawmillJson::stripped),
                Output.CODEC.listOf().optionalFieldOf("strippingSecondaries", List.of()).forGetter(SawmillJson::strippingSecondaries),
                Output.CODEC.listOf().optionalFieldOf("secondaryOutputs", List.of()).forGetter(SawmillJson::secondaryOutputs),
                Codec.INT.fieldOf("energy").forGetter(SawmillJson::energy)
        ).apply(i, SawmillJson::new));
    }

    /** Fluido de saída: o id e a quantidade em mB. */
    public record FluidJson(Identifier id, int amount, net.minecraft.core.component.DataComponentPatch components) {
        static final Codec<FluidJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(FluidJson::id),
                Codec.INT.fieldOf("amount").forGetter(FluidJson::amount),
                // fatia 8w: os componentes que o fluido tem de ter (a poção do biodiesel forte)
                net.minecraft.core.component.DataComponentPatch.CODEC.optionalFieldOf("components", net.minecraft.core.component.DataComponentPatch.EMPTY)
                        .forGetter(FluidJson::components)
        ).apply(i, FluidJson::new));
    }

    /** Espremedora ({@code SqueezerRecipe}): a entrada com quantidade, a saída de item e/ou de fluido e a energia em Flux. */
    public record RefineryJson(FluidJson input0, Optional<FluidJson> input1, Optional<String> catalyst, FluidJson result, int energy) {
        static final Codec<RefineryJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                FluidJson.CODEC.fieldOf("input0").forGetter(RefineryJson::input0),
                FluidJson.CODEC.optionalFieldOf("input1").forGetter(RefineryJson::input1),
                Codec.STRING.optionalFieldOf("catalyst").forGetter(RefineryJson::catalyst),
                FluidJson.CODEC.fieldOf("result").forGetter(RefineryJson::result),
                Codec.INT.fieldOf("energy").forGetter(RefineryJson::energy)
        ).apply(i, RefineryJson::new));
    }

    /** Misturador ({@code MixerRecipe}): o fluido que entra, os itens que se dissolvem nele, o fluido que sai e a energia em Flux. */
    public record MixerJson(FluidJson fluid, List<SizedJson> inputs, FluidJson result, int energy) {
        static final Codec<MixerJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                FluidJson.CODEC.fieldOf("fluid").forGetter(MixerJson::fluid),
                SizedJson.CODEC.listOf().fieldOf("inputs").forGetter(MixerJson::inputs),
                FluidJson.CODEC.fieldOf("result").forGetter(MixerJson::result),
                Codec.INT.fieldOf("energy").forGetter(MixerJson::energy)
        ).apply(i, MixerJson::new));
    }

    /** Envasadora ({@code BottlingMachineRecipe}): o fluido com a quantidade, os itens (o molde inclusive) e as saídas. */
    public record BottlingJson(FluidJson fluid, List<SizedJson> inputs, List<Output> results) {
        static final Codec<BottlingJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                FluidJson.CODEC.fieldOf("fluid").forGetter(BottlingJson::fluid),
                SizedJson.CODEC.listOf().fieldOf("inputs").forGetter(BottlingJson::inputs),
                Output.CODEC.listOf().fieldOf("results").forGetter(BottlingJson::results)
        ).apply(i, BottlingJson::new));
    }

    /**
     * Forno a arco ({@code ArcFurnaceRecipe}): a entrada com quantidade, os aditivos, as saídas, as secundárias com chance,
     * a escória e o tempo e a energia totais.
     */
    public record ArcFurnaceJson(SizedJson input, List<SizedJson> additives, List<Output> results, List<ChanceJson> secondaries,
                                 Optional<Output> slag, int time, int energy) {
        static final Codec<ArcFurnaceJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                SizedJson.CODEC.fieldOf("input").forGetter(ArcFurnaceJson::input),
                SizedJson.CODEC.listOf().optionalFieldOf("additives", List.of()).forGetter(ArcFurnaceJson::additives),
                Output.CODEC.listOf().fieldOf("results").forGetter(ArcFurnaceJson::results),
                ChanceJson.CODEC.listOf().optionalFieldOf("secondaries", List.of()).forGetter(ArcFurnaceJson::secondaries),
                Output.CODEC.optionalFieldOf("slag").forGetter(ArcFurnaceJson::slag),
                Codec.INT.fieldOf("time").forGetter(ArcFurnaceJson::time),
                Codec.INT.fieldOf("energy").forGetter(ArcFurnaceJson::energy)
        ).apply(i, ArcFurnaceJson::new));
    }

    public record GeneratorFuelJson(Identifier fluid, int burnTime) {
        static final Codec<GeneratorFuelJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("fluid").forGetter(GeneratorFuelJson::fluid),
                Codec.INT.fieldOf("burnTime").forGetter(GeneratorFuelJson::burnTime)
        ).apply(i, GeneratorFuelJson::new));
    }

    public record SqueezerJson(String input, int count, Optional<Output> result, Optional<FluidJson> fluid, int energy) {
        static final Codec<SqueezerJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(SqueezerJson::input),
                Codec.INT.optionalFieldOf("count", 1).forGetter(SqueezerJson::count),
                Output.CODEC.optionalFieldOf("result").forGetter(SqueezerJson::result),
                FluidJson.CODEC.optionalFieldOf("fluid").forGetter(SqueezerJson::fluid),
                Codec.INT.fieldOf("energy").forGetter(SqueezerJson::energy)
        ).apply(i, SqueezerJson::new));
    }

    /** Combustível do alto-forno ({@code BlastFurnaceFuel}): quantos ticks de fogo um item dá. */
    public record BlastFuelJson(String input, int time) {
        static final Codec<BlastFuelJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(BlastFuelJson::input),
                Codec.INT.fieldOf("time").forGetter(BlastFuelJson::time)
        ).apply(i, BlastFuelJson::new));
    }

    /** Item que serve e quantos dele a receita gasta; {@code source} é o "#etiqueta" ou id da receita. */
    public record SizedInput(Predicate<ItemStack> test, int count, String source) {
        public SizedInput(Predicate<ItemStack> test, int count) {
            this(test, count, "");
        }

        /** Os itens que servem, para mostrar ({@code getMatchingStacks}). */
        public List<ItemStack> examples() {
            if (this.source.startsWith("#")) {
                TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(this.source.substring(1)));
                List<ItemStack> stacks = new ArrayList<>();
                BuiltInRegistries.ITEM.getTagOrEmpty(tag).forEach(holder -> stacks.add(new ItemStack(holder, this.count)));
                return stacks;
            }
            return item(Identifier.tryParse(this.source)).map(item -> List.of(new ItemStack(item, this.count))).orElse(List.of());
        }

        /** O item serve e há o bastante dele. */
        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && this.test.test(stack) && stack.getCount() >= this.count;
        }
    }

    /** Receita de forno a combustível ({@code FurnaceHandler}): entradas, uma saída por espaço de saída e o tempo. */
    public interface FurnaceRecipe {
        List<SizedInput> inputs();

        /** As saídas, na ordem dos espaços de saída; vazia quando a receita não usa aquele espaço. */
        List<ItemStack> outputs();

        int time();
    }

    public record CokeOven(Identifier id, Predicate<ItemStack> input, int batch, Item result, int resultCount, int creosote, int time) {
        public ItemStack output() {
            return new ItemStack(this.result, this.resultCount);
        }
    }

    public record BlastFurnace(Identifier id, Predicate<ItemStack> input, int count, Item result, int resultCount,
                               @Nullable Item slag, int slagCount, int time) implements FurnaceRecipe {
        @Override
        public List<SizedInput> inputs() {
            return List.of(new SizedInput(this.input, this.count));
        }

        @Override
        public List<ItemStack> outputs() {
            return List.of(output(), slagOutput());
        }

        public ItemStack output() {
            return new ItemStack(this.result, this.resultCount);
        }

        public ItemStack slagOutput() {
            return this.slag == null ? ItemStack.EMPTY : new ItemStack(this.slag, this.slagCount);
        }
    }

    public record BlastFuel(Identifier id, Predicate<ItemStack> input, int time) {}

    public record Secondary(Item item, int count, float chance) {}

    /**
     * Receita do britador. Todas levam os 50 ticks do IE ({@code MultiblockRecipe} com tempo base 50); a energia é o
     * total em Flux, gasta por igual a cada tick.
     */
    public record Crusher(Identifier id, Predicate<ItemStack> input, String source, Item result, int resultCount,
                          List<Secondary> secondaries, int energy) {
        public static final int TIME = 50;

        public ItemStack output() {
            return new ItemStack(this.result, this.resultCount);
        }

        /** A saída e as secundárias que a sorte deu ({@code getActualItemOutputs}). */
        public List<ItemStack> roll(RandomSource random) {
            List<ItemStack> outputs = new ArrayList<>();
            outputs.add(output());
            for (Secondary secondary : this.secondaries) {
                if (random.nextFloat() < secondary.chance()) outputs.add(new ItemStack(secondary.item(), secondary.count()));
            }
            return outputs;
        }

        /** Os itens que servem de entrada, para o livro e as provas. */
        public List<ItemStack> examples() {
            return new SizedInput(this.input, 1, this.source).examples();
        }
    }

    /**
     * Receita da prensa: todas levam os 60 ticks do IE ({@code MetalPressRecipe}); a energia é o total em Flux, gasta por
     * igual a cada tick. As de compactar e descompactar não têm arquivo: saem das receitas de bancada ({@link #packing}).
     * A saída fica como item e quantidade: pilha feita no carregamento rebenta.
     */
    public record MetalPress(SizedInput input, Item mold, Item result, int resultCount, int energy) {
        public static final int TIME = 60;
        /** Energia das receitas de compactar ({@code MetalPressContainerRecipe}). */
        public static final int PACKING_ENERGY = 3200;

        public List<ItemStack> examples() {
            return this.input.examples();
        }

        public ItemStack output() {
            return new ItemStack(this.result, this.resultCount);
        }
    }

    /** Uma saída guardada como item e quantidade (a pilha só nasce na hora). */
    public record Produce(Item item, int count) {
        public ItemStack stack() {
            return new ItemStack(this.item, this.count);
        }
    }

    /**
     * Receita da serraria: todas levam os 80 ticks do IE; a energia é o total em Flux, gasta por igual a cada tick. Sem
     * {@code stripped}, o item segue inteiro até a lâmina. {@code sources} são os ids e etiquetas da entrada, para mostrar.
     */
    public record Sawmill(Identifier id, Predicate<ItemStack> input, List<String> sources, Produce result, @Nullable Produce stripped,
                          List<Produce> strippingSecondaries, List<Produce> secondaryOutputs, int energy) {
        public static final int TIME = 80;
    }

    public record Alloy(Identifier id, SizedInput input0, SizedInput input1, Item result, int resultCount, int time) implements FurnaceRecipe {
        /** As duas entradas servem, em qualquer ordem. */
        public boolean matches(ItemStack a, ItemStack b) {
            return this.input0.matches(a) && this.input1.matches(b) || this.input0.matches(b) && this.input1.matches(a);
        }

        public ItemStack output() {
            return new ItemStack(this.result, this.resultCount);
        }

        @Override
        public List<SizedInput> inputs() {
            return List.of(this.input0, this.input1);
        }

        @Override
        public List<ItemStack> outputs() {
            return List.of(output());
        }
    }

    /** Receita de planta compilada; a ordem das entradas é a da receita. */
    public record Blueprint(Identifier id, String category, List<SizedInput> inputs, Item result, int resultCount,
            net.minecraft.core.component.DataComponentPatch components) {
        public ItemStack output() {
            ItemStack output = new ItemStack(this.result, this.resultCount);
            output.applyComponents(this.components);
            return output;
        }

        /**
         * Quantas vezes dá para fazer com as pilhas de {@code query} ({@code getMaxCrafted}): junta as pilhas iguais e
         * deixa cada entrada levar o que lhe serve, na ordem da receita; o que uma levou a outra não usa.
         */
        public int maxCrafted(List<ItemStack> query) {
            Map<ItemStack, Integer> amounts = new LinkedHashMap<>();
            for (ItemStack stack : query) {
                if (stack.isEmpty()) continue;
                ItemStack key = null;
                for (ItemStack known : amounts.keySet()) if (ItemStack.isSameItemSameComponents(stack, known)) key = known;
                if (key == null) amounts.put(stack, stack.getCount());
                else amounts.put(key, amounts.get(key) + stack.getCount());
            }
            int max = -1;
            for (SizedInput input : this.inputs) {
                int crafted = 0;
                var it = amounts.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<ItemStack, Integer> entry = it.next();
                    if (!input.test().test(entry.getKey())) continue;
                    int taken = entry.getValue() / input.count();
                    if (taken <= 0) continue;
                    entry.setValue(entry.getValue() - taken * input.count());
                    if (entry.getValue() <= 0) it.remove();
                    crafted += taken;
                }
                if (crafted <= 0) return 0;
                max = max < 0 ? crafted : Math.min(max, crafted);
            }
            return Math.max(max, 0);
        }

        /**
         * Gasta as entradas de {@code crafted} vezes direto nas pilhas de {@code query} ({@code consumeInputs}) e devolve
         * cópias do que foi gasto, uma por pilha mexida (o que a prancheta automática leva na esteira).
         */
        public List<ItemStack> consume(List<ItemStack> query, int crafted) {
            List<ItemStack> consumed = new ArrayList<>();
            for (SizedInput input : this.inputs) {
                int left = input.count() * crafted;
                for (int i = 0; i < query.size() && left > 0; i++) {
                    ItemStack stack = query.get(i);
                    if (stack.isEmpty() || !input.test().test(stack)) continue;
                    int taken = Math.min(stack.getCount(), left);
                    consumed.add(stack.copyWithCount(taken));
                    ItemStackTemplate remainder = stack.getCraftingRemainder();
                    if (taken >= stack.getCount() && remainder != null) query.set(i, remainder.create());
                    else stack.shrink(taken);
                    left -= taken;
                }
            }
            return consumed;
        }

        /** As receitas da planta {@code blueprint}, na ordem da categoria ({@code EngineersBlueprintItem.getRecipes}). */
        public static List<Blueprint> of(ItemStack blueprint) {
            if (!(blueprint.getItem() instanceof net.industrialnexus.steelworks.item.BlueprintItem)) return List.of();
            return blueprints(net.industrialnexus.steelworks.item.BlueprintItem.category(blueprint));
        }
    }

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

    public static final Listener<AlloyJson, Alloy> ALLOY = new Listener<>("alloy_kiln", AlloyJson.CODEC,
            (id, json) -> sized(json.input0()).flatMap(input0 -> sized(json.input1()).flatMap(input1 -> item(json.result().id()).map(result ->
                    new Alloy(id, input0, input1, result, json.result().count(), json.time())))));

    public static final Listener<CrusherJson, Crusher> CRUSHER = new Listener<>("crusher", CrusherJson.CODEC,
            (id, json) -> parse(json.input()).flatMap(input -> item(json.result().id()).map(result -> {
                List<Secondary> secondaries = new ArrayList<>();
                for (ChanceJson chance : json.secondaries()) {
                    item(chance.output().id()).ifPresent(item -> secondaries.add(new Secondary(item, chance.output().count(), chance.chance())));
                }
                return new Crusher(id, input, json.input(), result, json.result().count(), List.copyOf(secondaries), Math.max(1, json.energy()));
            })));

    /** A receita do britador para o item ({@code CrusherRecipe.findRecipe}). */
    public static @Nullable Crusher crusher(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Crusher recipe : CRUSHER.all()) if (recipe.input().test(stack)) return recipe;
        return null;
    }

    public static @Nullable Crusher crusher(Identifier id) {
        for (Crusher recipe : CRUSHER.all()) if (recipe.id().equals(id)) return recipe;
        return null;
    }

    public static final Listener<SawmillJson, Sawmill> SAWMILL = new Listener<>("sawmill", SawmillJson.CODEC, (id, json) -> {
        Predicate<ItemStack> input = stack -> false;
        for (String source : json.input()) {
            Optional<Predicate<ItemStack>> parsed = parse(source);
            if (parsed.isPresent()) input = input.or(parsed.get());
        }
        Optional<Produce> result = produce(json.result());
        if (result.isEmpty()) return Optional.empty();
        Produce stripped = json.stripped().flatMap(SWRecipes::produce).orElse(null);
        List<Produce> strippingSecondaries = new ArrayList<>(), secondaryOutputs = new ArrayList<>();
        json.strippingSecondaries().forEach(output -> produce(output).ifPresent(strippingSecondaries::add));
        json.secondaryOutputs().forEach(output -> produce(output).ifPresent(secondaryOutputs::add));
        return Optional.of(new Sawmill(id, input, List.copyOf(json.input()), result.get(), stripped, List.copyOf(strippingSecondaries),
                List.copyOf(secondaryOutputs), Math.max(1, json.energy())));
    });

    private static Optional<Produce> produce(Output output) {
        return item(output.id()).map(item -> new Produce(item, output.count()));
    }

    /** A receita da serraria para o item ({@code SawmillRecipe.findRecipe}); null se ele só passa pela esteira. */
    public static @Nullable Sawmill sawmill(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Sawmill recipe : SAWMILL.all()) if (recipe.input().test(stack)) return recipe;
        return null;
    }

    /**
     * Receita da espremedora: todas levam os 80 ticks do IE; a energia é o total em Flux, gasta por igual a cada tick.
     * O fluido sai em mB ({@code fluidAmount}); sem item, {@code result} é nulo.
     */
    public record Squeezer(Identifier id, SizedInput input, @Nullable Produce result,
                           net.minecraft.world.level.material.@Nullable Fluid fluid, int fluidAmount, int energy) {
        public static final int TIME = 80;

        /** O fluido em gotas do Fabric. */
        public long droplets() {
            return (long) this.fluidAmount * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET / 1000;
        }
    }

    private static final java.util.function.BiFunction<Identifier, SqueezerJson, Optional<Squeezer>> SQUEEZER_PARSER = (id, json) -> {
        Optional<SizedInput> input = sized(new SizedJson(json.input(), json.count()));
        if (input.isEmpty()) return Optional.empty();
        Produce result = null;
        if (json.result().isPresent()) {
            Optional<Produce> produced = produce(json.result().get());
            if (produced.isEmpty()) return Optional.empty();
            result = produced.get();
        }
        net.minecraft.world.level.material.Fluid fluid = null;
        int amount = 0;
        if (json.fluid().isPresent()) {
            Optional<net.minecraft.world.level.material.Fluid> found = BuiltInRegistries.FLUID.getOptional(json.fluid().get().id());
            if (found.isEmpty()) return Optional.empty();
            fluid = found.get();
            amount = json.fluid().get().amount();
        }
        if (result == null && fluid == null) return Optional.empty();
        return Optional.of(new Squeezer(id, input.get(), result, fluid, amount, Math.max(1, json.energy())));
    };
    public static final Listener<SqueezerJson, Squeezer> SQUEEZER = new Listener<>("squeezer", SqueezerJson.CODEC, SQUEEZER_PARSER);

    /** A receita da espremedora para o item ({@code SqueezerRecipe.findRecipe}); a quantidade não conta aqui. */
    public static @Nullable Squeezer squeezer(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Squeezer recipe : SQUEEZER.all()) if (recipe.input().test().test(stack)) return recipe;
        return null;
    }

    /**
     * Refinaria ({@code RefineryRecipe} do IE): um ou dois fluidos e um catalisador que não se gasta viram outro fluido,
     * num tique só, com a energia da receita.
     */
    public record Refinery(Identifier id, FluidVariant input0, int amount0, @Nullable FluidVariant input1, int amount1,
                           @Nullable Predicate<ItemStack> catalyst, FluidVariant result, int resultAmount, int energy) {
        /** mB em gotas do Fabric. */
        public static long droplets(int millibuckets) {
            return (long) millibuckets * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET / 1000;
        }

        public boolean catalystMatches(ItemStack stack) {
            return this.catalyst == null || (!stack.isEmpty() && this.catalyst.test(stack));
        }
    }

    private static Optional<net.minecraft.world.level.material.Fluid> fluid(FluidJson json) {
        return BuiltInRegistries.FLUID.getOptional(json.id());
    }

    /** O fluido da receita com os componentes pedidos. */
    private static Optional<FluidVariant> variant(FluidJson json) {
        return fluid(json).filter(f -> f != net.minecraft.world.level.material.Fluids.EMPTY).map(f -> FluidVariant.of(f, json.components()));
    }

    /**
     * {@code SizedFluidIngredient} das receitas: o mesmo fluido, com pelo menos os componentes da receita (outros podem
     * sobrar, como no {@code DataComponentFluidIngredient} não estrito do IE). Sem componentes, basta o fluido.
     */
    public static boolean fluidMatches(FluidVariant expected, @Nullable FluidVariant actual) {
        if (actual == null || actual.isBlank() || actual.getFluid() != expected.getFluid()) return false;
        return !expected.hasComponents() || net.minecraft.core.component.DataComponentExactPredicate.allOf(expected.getComponents()).test(actual.getComponents());
    }

    public static final Listener<RefineryJson, Refinery> REFINERY = new Listener<>("refinery", RefineryJson.CODEC, (id, json) -> {
        Optional<FluidVariant> input0 = variant(json.input0()), result = variant(json.result());
        if (input0.isEmpty() || result.isEmpty()) return Optional.empty();
        FluidVariant input1 = null;
        if (json.input1().isPresent()) {
            Optional<FluidVariant> found = variant(json.input1().get());
            if (found.isEmpty()) return Optional.empty();
            input1 = found.get();
        }
        Predicate<ItemStack> catalyst = null;
        if (json.catalyst().isPresent()) {
            Optional<SizedInput> sized = sized(new SizedJson(json.catalyst().get(), 1));
            if (sized.isEmpty()) return Optional.empty();
            catalyst = sized.get().test();
        }
        return Optional.of(new Refinery(id, input0.get(), json.input0().amount(), input1, json.input1().map(FluidJson::amount).orElse(0),
                catalyst, result.get(), json.result().amount(), Math.max(1, json.energy())));
    });

    /**
     * {@code RefineryRecipe.findRecipe}: com os dois tanques cheios, os dois fluidos da receita em qualquer ordem; com um
     * só, uma receita de um fluido só. O catalisador tem de servir.
     */
    public static @Nullable Refinery refinery(@Nullable FluidVariant left, @Nullable FluidVariant right, ItemStack catalyst) {
        for (Refinery recipe : REFINERY.all()) {
            if (!recipe.catalystMatches(catalyst)) continue;
            if (left != null) {
                if (fluidMatches(recipe.input0(), left) && (recipe.input1() == null ? right == null : fluidMatches(recipe.input1(), right))) return recipe;
                if (recipe.input1() != null && fluidMatches(recipe.input1(), left) && fluidMatches(recipe.input0(), right)) return recipe;
            } else if (right != null && fluidMatches(recipe.input0(), right) && recipe.input1() == null) {
                return recipe;
            }
        }
        return null;
    }

    /** Combustível do gerador a diesel ({@code GeneratorFuel} do IE): quantos tiques um balde dura. */
    public record GeneratorFuel(Identifier id, net.minecraft.world.level.material.Fluid fluid, int burnTime) {
    }

    public static final Listener<GeneratorFuelJson, GeneratorFuel> GENERATOR_FUEL = new Listener<>("generator_fuel", GeneratorFuelJson.CODEC,
            (id, json) -> BuiltInRegistries.FLUID.getOptional(json.fluid())
                    .map(fluid -> new GeneratorFuel(id, fluid, Math.max(1, json.burnTime()))));

    public static @Nullable GeneratorFuel generatorFuel(net.minecraft.world.level.material.@Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (GeneratorFuel fuel : GENERATOR_FUEL.all()) if (fuel.fluid() == fluid) return fuel;
        return null;
    }

    /**
     * Misturador ({@code MixerRecipe} do IE): com pelo menos {@code fluidAmount} mB do fluido no tanque e os itens nas
     * casas, um processo de {@code resultAmount} tiques troca, a cada tique, 1 mB do fluido por 1 mB do resultado, e no
     * fim gasta os itens. A energia é a da receita dividida pelos tiques.
     */
    public record Mixer(Identifier id, FluidVariant fluid, int fluidAmount, List<SizedInput> inputs, FluidVariant result, int resultAmount,
                        int energy) {
        /** {@code getTotalProcessTime}: o tempo base é a quantidade de fluido que sai. */
        public int time() {
            return Math.max(1, this.resultAmount);
        }

        /** {@code getTotalProcessEnergy / maxTicks}, em Flux por tique. */
        public int energyPerTick() {
            return this.energy / time();
        }

        /** {@code compareToInputs}: o fluido com a quantidade, e cada entrada coberta pelos itens, somando as casas. */
        public boolean matches(FluidVariant fluid, long droplets, List<ItemStack> components) {
            if (!fluidMatches(this.fluid, fluid) || droplets < Refinery.droplets(this.fluidAmount)) return false;
            List<ItemStack> query = new ArrayList<>();
            for (ItemStack stack : components) if (!stack.isEmpty()) query.add(stack.copy());
            for (SizedInput input : this.inputs) {
                int needed = input.count();
                for (var it = query.iterator(); it.hasNext() && needed > 0; ) {
                    ItemStack stack = it.next();
                    if (!input.test().test(stack)) continue;
                    int taken = Math.min(needed, stack.getCount());
                    stack.shrink(taken);
                    needed -= taken;
                    if (stack.isEmpty()) it.remove();
                }
                if (needed > 0) return false;
            }
            return true;
        }

        /** {@code getUsedSlots}: para cada entrada, a primeira casa ainda não usada que serve. */
        public int[] usedSlots(List<ItemStack> components) {
            java.util.Set<Integer> used = new java.util.LinkedHashSet<>();
            for (SizedInput input : this.inputs) {
                for (int slot = 0; slot < components.size(); slot++) {
                    ItemStack stack = components.get(slot);
                    if (!used.contains(slot) && !stack.isEmpty() && input.test().test(stack)) {
                        used.add(slot);
                        break;
                    }
                }
            }
            return used.stream().mapToInt(Integer::intValue).toArray();
        }
    }

    /**
     * Receita da envasadora: todas levam os 60 tiques e os 480 Flux do IE ({@code BottlingMachineRecipe}); o fluido sai
     * do tanque de uma vez, no ponto de troca, e as saídas (o molde volta junto) caem no fim.
     */
    public record Bottling(Identifier id, FluidVariant fluid, int fluidAmount, List<SizedInput> inputs, List<ItemStackTemplate> results) {
        public static final int TIME = 60;
        public static final int ENERGY = 480;

        /** {@code matches}: o fluido com a quantidade, e cada entrada coberta pelas pilhas, somando as que servem. */
        public boolean matches(FluidVariant fluid, long droplets, List<ItemStack> stacks) {
            if (!fluidMatches(this.fluid, fluid) || droplets < Refinery.droplets(this.fluidAmount)) return false;
            List<ItemStack> query = new ArrayList<>();
            for (ItemStack stack : stacks) if (!stack.isEmpty()) query.add(stack.copy());
            for (SizedInput input : this.inputs) {
                int needed = input.count();
                for (var it = query.iterator(); it.hasNext() && needed > 0; ) {
                    ItemStack stack = it.next();
                    if (!input.test().test(stack)) continue;
                    int taken = Math.min(needed, stack.getCount());
                    stack.shrink(taken);
                    needed -= taken;
                    if (stack.isEmpty()) it.remove();
                }
                if (needed > 0) return false;
            }
            return true;
        }

        /** {@code getDisplayStacks}: para cada entrada, a primeira pilha que serve, com a quantidade da receita. */
        public List<ItemStack> displayStacks(List<ItemStack> stacks) {
            List<ItemStack> list = new ArrayList<>();
            for (SizedInput input : this.inputs) {
                for (ItemStack stack : stacks) {
                    if (!stack.isEmpty() && input.test().test(stack)) {
                        list.add(stack.copyWithCount(input.count()));
                        break;
                    }
                }
            }
            return list;
        }

        public List<ItemStack> outputs() {
            List<ItemStack> list = new ArrayList<>();
            for (ItemStackTemplate result : this.results) list.add(result.create());
            return list;
        }
    }

    public static final Listener<BottlingJson, Bottling> BOTTLING = new Listener<>("bottling", BottlingJson.CODEC, (id, json) -> {
        Optional<FluidVariant> fluid = variant(json.fluid());
        if (fluid.isEmpty()) return Optional.empty();
        List<SizedInput> inputs = new ArrayList<>();
        for (SizedJson sized : json.inputs()) {
            Optional<SizedInput> input = sized(sized);
            if (input.isEmpty()) return Optional.empty();
            inputs.add(input.get());
        }
        // as saídas como molde: na carga, os itens ainda não têm os componentes para virar pilha
        List<ItemStackTemplate> results = new ArrayList<>();
        for (Output output : json.results()) {
            Optional<Produce> result = produce(output);
            if (result.isEmpty()) return Optional.empty();
            results.add(new ItemStackTemplate(result.get().item(), result.get().count()));
        }
        return Optional.of(new Bottling(id, fluid.get(), json.fluid().amount(), List.copyOf(inputs), List.copyOf(results)));
    });

    /** {@code BottlingMachineRecipe.findRecipe}: a primeira receita que o fluido do tanque e as pilhas fazem. */
    public static @Nullable Bottling bottling(FluidVariant fluid, long droplets, List<ItemStack> stacks) {
        if (droplets <= 0) return null;
        for (Bottling recipe : BOTTLING.all()) if (recipe.matches(fluid, droplets, stacks)) return recipe;
        // fatia 8w: depois das do disco, as de poção ({@code potion_bottling_list})
        for (Bottling recipe : PotionRecipes.bottling()) if (recipe.matches(fluid, droplets, stacks)) return recipe;
        return null;
    }

    /**
     * Receita do forno a arco: a energia é o total em Flux, gasta por igual a cada tique do {@code time}. As secundárias
     * saem pela sorte da semente do processo ({@code generateActualOutput}), a mesma na conta do lugar e na saída.
     */
    public record ArcFurnace(Identifier id, SizedInput input, List<SizedInput> additives, List<Produce> results,
                             List<Secondary> secondaries, @Nullable Produce slag, int time, int energy, List<ArcRecycling.Part> recycled) {
        public ArcFurnace(Identifier id, SizedInput input, List<SizedInput> additives, List<Produce> results, List<Secondary> secondaries,
                          @Nullable Produce slag, int time, int energy) {
            this(id, input, additives, results, secondaries, slag, time, energy, List.of());
        }

        /** Receita de reciclagem ({@code ArcRecyclingRecipe}): as saídas dependem do quanto a peça está gasta. */
        public boolean recycling() {
            return !this.recycled.isEmpty();
        }

        /** Flux por tique ({@code energyPerTick}, arredondado para baixo como no IE). */
        public int perTick() {
            return this.energy / Math.max(1, this.time);
        }

        /**
         * {@code generateActualOutput}: as saídas e as secundárias que a semente deu, juntando as do mesmo item; na
         * reciclagem, o metal da peça na entrada, tanto menos quanto mais gasta.
         */
        public List<ItemStack> outputs(ItemStack input, long seed) {
            if (recycling()) return ArcRecycling.actualOutputs(this.recycled, input);
            java.util.Random random = new java.util.Random(seed);
            List<ItemStack> outputs = new ArrayList<>();
            for (Produce result : this.results) outputs.add(result.stack());
            for (Secondary secondary : this.secondaries) {
                if (secondary.chance() < random.nextFloat()) continue;
                ItemStack extra = new ItemStack(secondary.item(), secondary.count());
                boolean merged = false;
                for (ItemStack existing : outputs) {
                    if (ItemStack.isSameItemSameComponents(existing, extra)) {
                        existing.grow(extra.getCount());
                        merged = true;
                        break;
                    }
                }
                if (!merged) outputs.add(extra);
            }
            return outputs;
        }

        /**
         * {@code getConsumedAdditives}: quanto de cada uma das quatro casas de aditivo a receita gasta, ou nulo se não
         * há o bastante. As pilhas não mudam.
         */
        public int @Nullable [] consumedAdditives(List<ItemStack> additives) {
            int[] left = new int[additives.size()];
            for (int i = 0; i < left.length; i++) left[i] = additives.get(i).getCount();
            int[] consumed = new int[additives.size()];
            for (SizedInput additive : this.additives) {
                int needed = additive.count();
                for (int i = 0; i < additives.size() && needed > 0; i++) {
                    ItemStack stack = additives.get(i);
                    if (left[i] <= 0 || stack.isEmpty() || !additive.test().test(stack)) continue;
                    int taken = Math.min(needed, left[i]);
                    left[i] -= taken;
                    consumed[i] += taken;
                    needed -= taken;
                }
                if (needed > 0) return null;
            }
            return consumed;
        }

        /** {@code matches}: a entrada serve (com quantidade) e os aditivos bastam. */
        public boolean matches(ItemStack input, List<ItemStack> additives) {
            return this.input.matches(input) && consumedAdditives(additives) != null;
        }
    }

    public static final Listener<ArcFurnaceJson, ArcFurnace> ARC_FURNACE = new Listener<>("arc_furnace", ArcFurnaceJson.CODEC, (id, json) -> {
        Optional<SizedInput> input = sized(json.input());
        if (input.isEmpty()) return Optional.empty();
        List<SizedInput> additives = new ArrayList<>();
        for (SizedJson sized : json.additives()) {
            Optional<SizedInput> additive = sized(sized);
            if (additive.isEmpty()) return Optional.empty();
            additives.add(additive.get());
        }
        List<Produce> results = new ArrayList<>();
        for (Output output : json.results()) {
            Optional<Produce> result = produce(output);
            if (result.isEmpty()) return Optional.empty();
            results.add(result.get());
        }
        List<Secondary> secondaries = new ArrayList<>();
        for (ChanceJson chance : json.secondaries()) {
            Optional<Produce> result = produce(chance.output());
            if (result.isEmpty()) return Optional.empty();
            secondaries.add(new Secondary(result.get().item(), result.get().count(), chance.chance()));
        }
        Produce slag = null;
        if (json.slag().isPresent()) {
            Optional<Produce> made = produce(json.slag().get());
            if (made.isEmpty()) return Optional.empty();
            slag = made.get();
        }
        return Optional.of(new ArcFurnace(id, input.get(), List.copyOf(additives), List.copyOf(results), List.copyOf(secondaries), slag,
                json.time(), json.energy()));
    });

    /**
     * {@code ArcFurnaceRecipe.findRecipe}: a primeira receita que a pilha e os aditivos fazem; as de reciclagem
     * ({@link ArcRecycling}) vêm depois das dos arquivos.
     */
    public static @Nullable ArcFurnace arcFurnace(ItemStack input, List<ItemStack> additives) {
        if (input.isEmpty()) return null;
        for (ArcFurnace recipe : ARC_FURNACE.all()) if (recipe.matches(input, additives)) return recipe;
        ArcFurnace recycling = ArcRecycling.forItem(input.getItem());
        return recycling != null && recycling.matches(input, additives) ? recycling : null;
    }

    public static @Nullable ArcFurnace arcFurnace(Identifier id) {
        for (ArcFurnace recipe : ARC_FURNACE.all()) if (recipe.id().equals(id)) return recipe;
        for (ArcFurnace recipe : ArcRecycling.all()) if (recipe.id().equals(id)) return recipe;
        return null;
    }

    /** {@code isValidInput}: a pilha é entrada de alguma receita (a casa de entrada só aceita essas). */
    public static boolean arcFurnaceInput(ItemStack stack) {
        for (ArcFurnace recipe : ARC_FURNACE.all()) if (recipe.input().test().test(stack)) return true;
        return !stack.isEmpty() && ArcRecycling.forItem(stack.getItem()) != null;
    }

    /** {@code isValidAdditive}: a pilha é aditivo de alguma receita. */
    public static boolean arcFurnaceAdditive(ItemStack stack) {
        for (ArcFurnace recipe : ARC_FURNACE.all()) {
            for (SizedInput additive : recipe.additives()) if (additive.test().test(stack)) return true;
        }
        return false;
    }

    public static final Listener<MixerJson, Mixer> MIXER = new Listener<>("mixer", MixerJson.CODEC, (id, json) -> {
        Optional<FluidVariant> fluid = variant(json.fluid()), result = variant(json.result());
        if (fluid.isEmpty() || result.isEmpty()) return Optional.empty();
        List<SizedInput> inputs = new ArrayList<>();
        for (SizedJson sized : json.inputs()) {
            Optional<SizedInput> input = sized(sized);
            if (input.isEmpty()) return Optional.empty();
            inputs.add(input.get());
        }
        return Optional.of(new Mixer(id, fluid.get(), json.fluid().amount(), List.copyOf(inputs), result.get(), json.result().amount(),
                Math.max(1, json.energy())));
    });

    /** {@code MixerRecipe.findRecipe}: a primeira receita que o fluido e os itens fazem. */
    public static @Nullable Mixer mixer(FluidVariant fluid, long droplets, List<ItemStack> components) {
        for (Mixer recipe : MIXER.all()) if (recipe.matches(fluid, droplets, components)) return recipe;
        // fatia 8w: depois das do disco, as de poção ({@code mixer_potion_list}), tiradas das do suporte de poções
        for (Mixer recipe : PotionRecipes.mixer()) if (recipe.matches(fluid, droplets, components)) return recipe;
        return null;
    }

    public static @Nullable Mixer mixer(Identifier id) {
        for (Mixer recipe : MIXER.all()) if (recipe.id().equals(id)) return recipe;
        for (Mixer recipe : PotionRecipes.mixer()) if (recipe.id().equals(id)) return recipe;
        return null;
    }

    /** O fermentador ({@code FermenterRecipe} do IE) tem a mesma forma de receita da espremedora. */
    public static final Listener<SqueezerJson, Squeezer> FERMENTER = new Listener<>("fermenter", SqueezerJson.CODEC, SQUEEZER_PARSER);

    public static @Nullable Squeezer fermenter(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Squeezer recipe : FERMENTER.all()) if (recipe.input().test().test(stack)) return recipe;
        return null;
    }

    public static @Nullable Squeezer fermenter(Identifier id) {
        for (Squeezer recipe : FERMENTER.all()) if (recipe.id().equals(id)) return recipe;
        return null;
    }

    public static @Nullable Squeezer squeezer(Identifier id) {
        for (Squeezer recipe : SQUEEZER.all()) if (recipe.id().equals(id)) return recipe;
        return null;
    }

    public static final Listener<MetalPressJson, MetalPress> METAL_PRESS = new Listener<>("metal_press", MetalPressJson.CODEC,
            (id, json) -> sized(new SizedJson(json.input(), json.count())).flatMap(input -> item(json.mold()).flatMap(mold ->
                    item(json.result().id()).map(result -> new MetalPress(input, mold, result, json.result().count(),
                            Math.max(1, json.energy()))))));

    /**
     * A receita da prensa para o molde e o item ({@code MetalPressRecipe.findRecipe}): primeiro as dos arquivos; com os
     * moldes de compactar, a que a bancada faria ({@link #packing}). {@code input} precisa ter a quantidade da receita.
     */
    public static @Nullable MetalPress metalPress(ItemStack mold, ItemStack input, net.minecraft.world.level.Level level) {
        if (mold.isEmpty() || input.isEmpty()) return null;
        for (MetalPress recipe : METAL_PRESS.all()) {
            if (mold.is(recipe.mold()) && recipe.input().test().test(input) && input.getCount() >= recipe.input().count()) return recipe;
        }
        return packing(mold, input, level);
    }

    /** Se o item serve de molde na prensa ({@code isValidMold}). */
    public static boolean isMold(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(MOLD_PACKING_4.get()) || stack.is(MOLD_PACKING_9.get()) || stack.is(MOLD_UNPACKING.get())) return true;
        for (MetalPress recipe : METAL_PRESS.all()) if (stack.is(recipe.mold())) return true;
        return false;
    }

    private static final java.util.function.Supplier<Item> MOLD_PACKING_4 = () -> net.industrialnexus.steelworks.registry.SWItems.MOLDS.get("packing_4").get();
    private static final java.util.function.Supplier<Item> MOLD_PACKING_9 = () -> net.industrialnexus.steelworks.registry.SWItems.MOLDS.get("packing_9").get();
    private static final java.util.function.Supplier<Item> MOLD_UNPACKING = () -> net.industrialnexus.steelworks.registry.SWItems.MOLDS.get("unpacking").get();

    /**
     * {@code MetalPressPackingRecipes}: compactar põe 4 ou 9 do item na grade de 2×2 ou 3×3 da bancada e fica com o que
     * ela faria; descompactar põe um só e aceita se der 4 ou 9 e se esses, compactados, voltam ao item.
     */
    private static @Nullable MetalPress packing(ItemStack mold, ItemStack input, net.minecraft.world.level.Level level) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return null;
        int size = mold.is(MOLD_PACKING_4.get()) ? 2 : mold.is(MOLD_PACKING_9.get()) ? 3 : mold.is(MOLD_UNPACKING.get()) ? 1 : 0;
        if (size == 0) return null;
        ItemStack single = input.copyWithCount(1);
        if (size > 1) {
            if (input.getCount() < size * size) return null;
            ItemStack packed = craft(server, size, single);
            if (packed.isEmpty()) return null;
            return new MetalPress(new SizedInput(stack -> ItemStack.isSameItemSameComponents(stack, single), size * size,
                    BuiltInRegistries.ITEM.getKey(single.getItem()).toString()), mold.getItem(), packed.getItem(), packed.getCount(), MetalPress.PACKING_ENERGY);
        }
        ItemStack unpacked = craft(server, 1, single);
        if (unpacked.getCount() != 4 && unpacked.getCount() != 9) return null;
        ItemStack repacked = craft(server, unpacked.getCount() == 4 ? 2 : 3, unpacked.copyWithCount(1));
        if (!ItemStack.isSameItemSameComponents(repacked, single) || repacked.getCount() != 1) return null;
        return new MetalPress(new SizedInput(stack -> ItemStack.isSameItemSameComponents(stack, single), 1,
                BuiltInRegistries.ITEM.getKey(single.getItem()).toString()), mold.getItem(), unpacked.getItem(), unpacked.getCount(), MetalPress.PACKING_ENERGY);
    }

    /** O que a bancada faz com a grade {@code size}×{@code size} cheia de {@code stack}. */
    private static ItemStack craft(net.minecraft.server.level.ServerLevel level, int size, ItemStack stack) {
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < size * size; i++) grid.add(stack.copyWithCount(1));
        net.minecraft.world.item.crafting.CraftingInput input = net.minecraft.world.item.crafting.CraftingInput.of(size, size, grid);
        return level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    public static final Listener<BlueprintJson, Blueprint> BLUEPRINT = new Listener<>("blueprint", BlueprintJson.CODEC,
            (id, json) -> {
                List<SizedInput> inputs = new ArrayList<>();
                for (SizedJson input : json.inputs()) {
                    Optional<SizedInput> sized = sized(input);
                    if (sized.isEmpty()) return Optional.empty();
                    inputs.add(sized.get());
                }
                return item(json.result().id()).map(result -> new Blueprint(id, json.category(), List.copyOf(inputs), result, json.result().count(),
                        json.result().components()));
            });

    /** As receitas de uma planta, na ordem dos ids ({@code BlueprintCraftingRecipe.findRecipes}). */
    public static List<Blueprint> blueprints(String category) {
        List<Blueprint> found = new ArrayList<>();
        for (Blueprint recipe : BLUEPRINT.all()) if (recipe.category().equals(category)) found.add(recipe);
        return found;
    }

    private static Optional<SizedInput> sized(SizedJson json) {
        return parse(json.input()).map(test -> new SizedInput(test, Math.max(1, json.count()), json.input()));
    }

    /** A liga das duas entradas ({@code AlloyRecipe.findRecipe}): as duas têm de ter algo. */
    public static @Nullable Alloy alloy(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty()) return null;
        for (Alloy recipe : ALLOY.all()) if (recipe.matches(a, b)) return recipe;
        return null;
    }

    /** Serve como uma das entradas de alguma liga. */
    public static boolean isAlloyInput(ItemStack stack) {
        for (Alloy recipe : ALLOY.all()) if (recipe.input0().test().test(stack) || recipe.input1().test().test(stack)) return true;
        return false;
    }

    public static @Nullable CokeOven cokeOven(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (CokeOven recipe : COKE_OVEN.all()) if (recipe.input().test(stack)) return recipe;
        return null;
    }

    public static @Nullable BlastFurnace blastFurnace(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (BlastFurnace recipe : BLAST_FURNACE.all()) if (recipe.input().test(stack) && stack.getCount() >= recipe.count()) return recipe;
        return null;
    }

    /** Serve de entrada de alguma receita do alto-forno (sem olhar a quantidade). */
    public static boolean isBlastFurnaceInput(ItemStack stack) {
        for (BlastFurnace recipe : BLAST_FURNACE.all()) if (recipe.input().test(stack)) return true;
        return false;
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

    private static Optional<Item> item(@Nullable Identifier id) {
        return id == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(id);
    }

    /** Lista de receitas de uma máquina, recarregada com os datapacks; a ordem é a dos ids. */
    /**
     * Minério ou rejeito de mistura mineral, com a chance (os do IE não somam 1: a mistura divide pela soma). Sem
     * {@code output}, a etiqueta do IE que nada no Nexus tem: sorteada, não dá nada.
     */
    public record MineralEntryJson(Optional<Identifier> output, float chance) {
        static final Codec<MineralEntryJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.optionalFieldOf("output").forGetter(MineralEntryJson::output),
                Codec.FLOAT.fieldOf("chance").forGetter(MineralEntryJson::chance)
        ).apply(i, MineralEntryJson::new));
        static final StreamCodec<ByteBuf, MineralEntryJson> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.optional(Identifier.STREAM_CODEC), MineralEntryJson::output, ByteBufCodecs.FLOAT, MineralEntryJson::chance,
                MineralEntryJson::new);
    }

    /**
     * Mistura mineral ({@code MineralMix}): o peso no sorteio dos veios, a chance de a caçamba voltar com rejeito e os
     * rótulos de bioma (o bioma tem de estar em pelo menos um rótulo de cada grupo).
     */
    public record MineralJson(List<MineralEntryJson> ores, List<MineralEntryJson> spoils, int weight, float failChance,
                              List<List<Identifier>> biomes, Optional<Identifier> background) {
        public static final Codec<MineralJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                MineralEntryJson.CODEC.listOf().fieldOf("ores").forGetter(MineralJson::ores),
                MineralEntryJson.CODEC.listOf().fieldOf("spoils").forGetter(MineralJson::spoils),
                Codec.INT.fieldOf("weight").forGetter(MineralJson::weight),
                Codec.FLOAT.optionalFieldOf("fail_chance", 0F).forGetter(MineralJson::failChance),
                Identifier.CODEC.listOf().listOf().fieldOf("biomes").forGetter(MineralJson::biomes),
                Identifier.CODEC.optionalFieldOf("background").forGetter(MineralJson::background)
        ).apply(i, MineralJson::new));
        public static final StreamCodec<ByteBuf, MineralJson> STREAM_CODEC = StreamCodec.composite(
                MineralEntryJson.STREAM_CODEC.apply(ByteBufCodecs.list()), MineralJson::ores,
                MineralEntryJson.STREAM_CODEC.apply(ByteBufCodecs.list()), MineralJson::spoils,
                ByteBufCodecs.VAR_INT, MineralJson::weight,
                ByteBufCodecs.FLOAT, MineralJson::failChance,
                Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), MineralJson::biomes,
                ByteBufCodecs.optional(Identifier.STREAM_CODEC), MineralJson::background,
                MineralJson::new);
    }

    /**
     * Mistura mineral pronta: as chances já divididas pela soma ({@code StackWithChance.recalculate}); o item nulo é o
     * da etiqueta vazia. {@code background} é a pedra do testemunho.
     */
    public record MineralMix(Identifier id, List<MineralChance> ores, List<MineralChance> spoils, int weight, float failChance,
                             List<List<net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome>>> biomes,
                             net.minecraft.world.level.block.Block background) {
        /** {@code getRandomOre}. */
        public ItemStack randomOre(RandomSource random) {
            return pick(this.ores, random);
        }

        /** {@code getRandomSpoil}. */
        public ItemStack randomSpoil(RandomSource random) {
            return pick(this.spoils, random);
        }

        private static ItemStack pick(List<MineralChance> list, RandomSource random) {
            float left = random.nextFloat();
            for (MineralChance chance : list) {
                if (chance.chance() < 0) continue;
                left -= chance.chance();
                if (left < 0) return chance.stack();
            }
            return ItemStack.EMPTY;
        }

        /** {@code validBiome}: sem rótulos vale qualquer bioma; senão, um de cada grupo. */
        public boolean validBiome(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
            for (List<net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome>> group : this.biomes) {
                boolean any = false;
                for (var tag : group) if (biome.is(tag)) any = true;
                if (!any) return false;
            }
            return true;
        }

        /** O nome do veio: {@code mineral.industrialnexus.<nome>}. */
        public String translationKey() {
            return translationKey(this.id);
        }

        public static String translationKey(Identifier id) {
            String path = id.getPath();
            return "mineral." + Steelworks.MODID + "." + path.substring(path.lastIndexOf('/') + 1);
        }
    }

    public record MineralChance(@Nullable Item item, float chance) {
        public ItemStack stack() {
            return this.item == null ? ItemStack.EMPTY : new ItemStack(this.item);
        }
    }

    private static Optional<List<MineralChance>> mineralChances(List<MineralEntryJson> entries) {
        double total = 0;
        for (MineralEntryJson entry : entries) total += entry.chance();
        List<MineralChance> out = new ArrayList<>();
        for (MineralEntryJson entry : entries) {
            Item item = null;
            if (entry.output().isPresent()) {
                Optional<Item> found = item(entry.output().get());
                if (found.isEmpty()) return Optional.empty();
                item = found.get();
            }
            out.add(new MineralChance(item, (float) (entry.chance() / total)));
        }
        return Optional.of(List.copyOf(out));
    }

    public static final Listener<MineralJson, MineralMix> MINERAL = new Listener<>("mineral", MineralJson.CODEC, (id, json) -> {
        Optional<List<MineralChance>> ores = mineralChances(json.ores()), spoils = mineralChances(json.spoils());
        if (ores.isEmpty() || spoils.isEmpty()) return Optional.empty();
        List<List<net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome>>> biomes = new ArrayList<>();
        for (List<Identifier> group : json.biomes()) {
            biomes.add(group.stream().map(tag -> net.minecraft.tags.TagKey.create(Registries.BIOME, tag)).toList());
        }
        net.minecraft.world.level.block.Block background = json.background()
                .flatMap(BuiltInRegistries.BLOCK::getOptional).orElse(net.minecraft.world.level.block.Blocks.STONE);
        return Optional.of(new MineralMix(id, ores.get(), spoils.get(), json.weight(), json.failChance(), List.copyOf(biomes), background));
    });

    /** A mistura pelo id; nula se não existe (mais) — um veio salvo de uma mistura que saiu dos datapacks. */
    public static @Nullable MineralMix mineral(Identifier id) {
        for (MineralMix mix : MINERAL.all()) if (mix.id().equals(id)) return mix;
        return null;
    }

    // ── redoma de cultivo ─────────────────────────────────────────────────────────────────────

    /**
     * Como a planta se desenha na redoma ({@code ClocheRenderFunction}): o tipo e os blocos que ele pede — {@code block}
     * para quase todos, {@code crop}/{@code stem}/{@code attached_stem} para abóbora e melancia, {@code doubling_age}
     * para as que ganham o andar de cima (cânhamo, planta-jarro).
     */
    public record ClocheRenderJson(String type, Optional<Identifier> block, Optional<Identifier> crop, Optional<Identifier> stem,
                                   Optional<Identifier> attachedStem, int doublingAge) {
        static final Codec<ClocheRenderJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("type").forGetter(ClocheRenderJson::type),
                Identifier.CODEC.optionalFieldOf("block").forGetter(ClocheRenderJson::block),
                Identifier.CODEC.optionalFieldOf("crop").forGetter(ClocheRenderJson::crop),
                Identifier.CODEC.optionalFieldOf("stem").forGetter(ClocheRenderJson::stem),
                Identifier.CODEC.optionalFieldOf("attached_stem").forGetter(ClocheRenderJson::attachedStem),
                Codec.INT.optionalFieldOf("doubling_age", 0).forGetter(ClocheRenderJson::doublingAge)
        ).apply(i, ClocheRenderJson::new));
    }

    /**
     * Redoma ({@code ClocheRecipe}): semente, solo, os ticks até a colheita, o fluido do tanque (água, se a receita não
     * diz; lava para os fungos do Nether), as saídas com chance e o desenho.
     */
    public record ClocheJson(String input, String soil, int time, Identifier fluid, List<ChanceJson> results, ClocheRenderJson render) {
        public static final Codec<ClocheJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(ClocheJson::input),
                Codec.STRING.fieldOf("soil").forGetter(ClocheJson::soil),
                Codec.INT.fieldOf("time").forGetter(ClocheJson::time),
                Identifier.CODEC.optionalFieldOf("fluid", Identifier.withDefaultNamespace("water")).forGetter(ClocheJson::fluid),
                ChanceJson.CODEC.listOf().fieldOf("results").forGetter(ClocheJson::results),
                ClocheRenderJson.CODEC.fieldOf("render").forGetter(ClocheJson::render)
        ).apply(i, ClocheJson::new));
        public static final StreamCodec<ByteBuf, ClocheJson> STREAM_CODEC = ByteBufCodecs.fromCodecTrusted(CODEC);
    }

    /** Fertilizante da redoma ({@code ClocheFertilizer}): o item e o quanto ele multiplica o crescimento. */
    public record FertilizerJson(String input, float growthModifier) {
        public static final Codec<FertilizerJson> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("input").forGetter(FertilizerJson::input),
                Codec.FLOAT.fieldOf("growth_modifier").forGetter(FertilizerJson::growthModifier)
        ).apply(i, FertilizerJson::new));
        public static final StreamCodec<ByteBuf, FertilizerJson> STREAM_CODEC = ByteBufCodecs.fromCodecTrusted(CODEC);
    }

    public record Cloche(Identifier id, SizedInput seed, SizedInput soil, net.minecraft.world.level.material.Fluid fluid, int time,
                         List<Secondary> results, ClocheRenderJson render) {
        /** Semente, solo e fluido batem ({@code matches}): o fluido é aquele, sem etiqueta. */
        public boolean matches(ItemStack seed, ItemStack soil, net.minecraft.world.level.material.Fluid fluid) {
            return this.seed.test().test(seed) && this.soil.test().test(soil) && this.fluid == fluid;
        }

        /** A colheita: cada saída sai se o sorteio dela passa ({@code getOutputs}). */
        public List<ItemStack> roll(RandomSource random) {
            List<ItemStack> out = new ArrayList<>();
            for (Secondary result : this.results) {
                if (random.nextFloat() < result.chance()) out.add(new ItemStack(result.item(), result.count()));
            }
            return out;
        }

        /** Todas as saídas possíveis, para mostrar ({@code getTotalOutputs}). */
        public List<ItemStack> outputs() {
            return this.results.stream().map(result -> new ItemStack(result.item(), result.count())).toList();
        }
    }

    public record Fertilizer(Identifier id, Predicate<ItemStack> input, String source, float growthModifier) {}

    public static final Listener<ClocheJson, Cloche> CLOCHE = new Listener<>("cloche", ClocheJson.CODEC, (id, json) -> {
        Optional<Predicate<ItemStack>> seed = parse(json.input()), soil = parse(json.soil());
        Optional<net.minecraft.world.level.material.Fluid> fluid = BuiltInRegistries.FLUID.getOptional(json.fluid());
        if (seed.isEmpty() || soil.isEmpty() || fluid.isEmpty()) return Optional.empty();
        List<Secondary> results = new ArrayList<>();
        for (ChanceJson result : json.results()) {
            Optional<Item> item = item(result.output().id());
            if (item.isEmpty()) return Optional.empty();
            results.add(new Secondary(item.get(), result.output().count(), result.chance()));
        }
        return Optional.of(new Cloche(id, new SizedInput(seed.get(), 1, json.input()), new SizedInput(soil.get(), 1, json.soil()),
                fluid.get(), json.time(), List.copyOf(results), json.render()));
    });

    public static final Listener<FertilizerJson, Fertilizer> FERTILIZER = new Listener<>("fertilizer", FertilizerJson.CODEC,
            (id, json) -> parse(json.input()).map(input -> new Fertilizer(id, input, json.input(), json.growthModifier())));

    /** A receita da semente, do solo e do fluido do tanque ({@code findRecipe}); nula se nenhuma bate. */
    public static @Nullable Cloche cloche(ItemStack seed, ItemStack soil, net.minecraft.world.level.material.Fluid fluid) {
        if (seed.isEmpty() || soil.isEmpty()) return null;
        for (Cloche recipe : CLOCHE.all()) if (recipe.matches(seed, soil, fluid)) return recipe;
        return null;
    }

    /**
     * Semente e solo formam par em alguma receita, sem olhar o fluido; casa vazia vale qualquer coisa
     * ({@code isValidCombinationInMenu}).
     */
    public static boolean clocheCombination(ItemStack seed, ItemStack soil) {
        for (Cloche recipe : CLOCHE.all()) {
            if ((seed.isEmpty() || recipe.seed().test().test(seed)) && (soil.isEmpty() || recipe.soil().test().test(soil))) return true;
        }
        return false;
    }

    /** O tanque da redoma só aceita fluido que alguma receita pede ({@code getValidFluids}). */
    public static boolean clocheFluid(net.minecraft.world.level.material.Fluid fluid) {
        for (Cloche recipe : CLOCHE.all()) if (recipe.fluid() == fluid) return true;
        return false;
    }

    /** O quanto o item multiplica o crescimento; 0 se não é fertilizante ({@code getFertilizerGrowthModifier}). */
    public static float fertilizer(ItemStack stack) {
        if (stack.isEmpty()) return 0.0F;
        for (Fertilizer fertilizer : FERTILIZER.all()) if (fertilizer.input().test(stack)) return fertilizer.growthModifier();
        return 0.0F;
    }

    public static final class Listener<J, R> extends SimpleJsonResourceReloadListener<J> {
        private final String machine;
        private final BiFunction<Identifier, J, Optional<R>> compile;
        private volatile List<R> recipes = List.of();
        private volatile Map<Identifier, J> loaded = Map.of();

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

        /** As receitas como vieram dos arquivos (o servidor manda as das plantas ao cliente). */
        public Map<Identifier, J> loaded() {
            return this.loaded;
        }

        @Override
        protected void apply(Map<Identifier, J> loaded, ResourceManager manager, ProfilerFiller profiler) {
            accept(loaded);
        }

        /** Troca as receitas: as dos datapacks, ou as que o servidor mandou ao cliente. */
        public void accept(Map<Identifier, J> loaded) {
            this.loaded = Map.copyOf(loaded);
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
