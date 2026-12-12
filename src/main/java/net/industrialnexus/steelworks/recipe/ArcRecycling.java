package net.industrialnexus.steelworks.recipe;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Reciclagem no forno a arco ({@code ArcRecyclingCalculator}, {@code ArcRecyclingChecker} e {@code ArcRecyclingRecipe}
 * do IE). Quando o servidor sobe e a cada /reload, as receitas da bancada e da prensa dizem de quanto metal é feita cada
 * ferramenta, arma, armadura e peça de metal; o forno a arco derrete a peça de volta em lingotes e pepitas, tanto menos
 * quanto mais gasta ela estiver.
 *
 * <p>A conta é a do IE: o que tem etiqueta de lingote, pepita, bloco, chapa, fio, engrenagem, vareta, cerca ou bloco
 * cortado vale direto a fração de lingote dela ({@code prefixToIngotMap}); o resto soma as entradas da receita, e uma
 * entrada que também é reciclável sem valor conhecido espera o valor dela chegar, em rodadas.
 */
public final class ArcRecycling {
    /** {@code IEApi.prefixToIngotMap}: lingotes por item ({@code [0] / [1]}) para cada começo de etiqueta. */
    private static final Map<String, int[]> PREFIX_TO_INGOT = new LinkedHashMap<>();

    static {
        PREFIX_TO_INGOT.put("ingots", new int[]{1, 1});
        PREFIX_TO_INGOT.put("nuggets", new int[]{1, 9});
        PREFIX_TO_INGOT.put("storage_blocks", new int[]{9, 1});
        PREFIX_TO_INGOT.put("plates", new int[]{1, 1});
        PREFIX_TO_INGOT.put("wires", new int[]{1, 2});
        PREFIX_TO_INGOT.put("gears", new int[]{4, 1});
        PREFIX_TO_INGOT.put("rods", new int[]{1, 2});
        PREFIX_TO_INGOT.put("fences", new int[]{5, 3});
        PREFIX_TO_INGOT.put("cut_blocks", new int[]{9, 4});
        PREFIX_TO_INGOT.put("cut_stairs", new int[]{9, 4});
        PREFIX_TO_INGOT.put("cut_slabs", new int[]{9, 8});
    }

    /** {@code IETags.recyclingIgnoredComponents}: o que não sai da reciclagem (tijolos e as ferramentas do engenheiro). */
    public static final TagKey<Item> IGNORED_COMPONENTS = TagKey.create(Registries.ITEM, Steelworks.id("recycling/ignored_components"));
    /** {@code IETags.recyclingWhitelist}: o que um datapack quer reciclável além dos de sempre. */
    public static final TagKey<Item> WHITELIST = TagKey.create(Registries.ITEM, Steelworks.id("recycling/whitelist"));
    /** {@code IETags.recyclingBlacklist}: o que um datapack não quer reciclável. */
    public static final TagKey<Item> BLACKLIST = TagKey.create(Registries.ITEM, Steelworks.id("recycling/blacklist"));
    /** {@code IETags.plates}. */
    private static final TagKey<Item> PLATES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "plates"));
    /** {@code IETags.sheetmetalSlabs}. */
    private static final TagKey<Item> SHEETMETAL_SLABS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "sheetmetal_slabs"));
    /** A ordem de preferência dos mods para escolher o lingote de uma etiqueta ({@code preferredOres}). */
    private static final List<String> MOD_PREFERENCE = List.of("minecraft", "industrialnexus");
    /** {@code allowPrefixedTagForRecycling}: as etiquetas cujos itens se reciclam. */
    private static final List<String> ALLOWED_TAG_PREFIXES = List.of("rods/", "wires/", "gears/", "scaffoldings/", "scaffolding_stairs/",
            "scaffolding_slabs/", "fences/", "cut_blocks/", "cut_stairs/", "cut_slabs/");
    /** {@code allowEnumeratedItemsForRecycling}: as peças de revólver, a decoração de metal e os aparelhos do IE, pelo id do Nexus. */
    private static final List<String> ALLOWED_ITEMS = List.of(
            "gunpart_barrel", "gunpart_drum", "gunpart_hammer",
            "aluminum_wallmount", "steel_wallmount", "steel_slope", "aluminum_slope", "aluminum_post", "steel_post", "steel_trapdoor",
            "steel_door", "aluminum_catwalk", "aluminum_catwalk_stairs", "steel_catwalk", "steel_catwalk_stairs",
            "razor_wire", "metal_barrel", "fluid_pipe", "pipe_valve", "fluid_placer", "connector_structural",
            "chute_iron", "chute_steel", "chute_aluminum", "chute_copper");
    /** {@code allowEnumeratedItemsForRecycling}: os do jogo (a corrente agora é a de ferro). */
    private static final List<Item> ALLOWED_VANILLA = List.of(Items.HEAVY_WEIGHTED_PRESSURE_PLATE, Items.LIGHT_WEIGHTED_PRESSURE_PLATE,
            Items.HOPPER, Items.IRON_TRAPDOOR, Items.IRON_DOOR, Items.IRON_BARS, Items.CAULDRON, Items.IRON_CHAIN, Items.MINECART,
            Items.ANVIL, Items.CHIPPED_ANVIL, Items.DAMAGED_ANVIL, Items.LIGHTNING_ROD.weathering().unaffected());
    /** {@code HammerItem}, {@code WirecutterItem}, {@code ScrewdriverItem}, {@code DrillheadItem} e {@code JerrycanItem}. */
    private static final List<String> ALLOWED_TOOLS = List.of("hammer", "cutter", "screwdriver", "drillhead_iron", "drillhead_steel", "jerrycan");
    /**
     * {@code DiggerItem}, {@code SwordItem}, {@code ArmorItem} e {@code AnimalArmorItem}, que o jogo não tem mais: as
     * etiquetas de ferramenta e arma do jogo (a lança é nova e vai junto da espada) e o que se veste como armadura e dá
     * pontos de armadura.
     */
    private static final List<TagKey<Item>> TOOL_TAGS = List.of(ItemTags.PICKAXES, ItemTags.AXES, ItemTags.SHOVELS, ItemTags.HOES,
            ItemTags.SWORDS, ItemTags.SPEARS);
    private static final Set<EquipmentSlot> ARMOR_SLOTS = Set.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.BODY);
    /** {@code makeRecipe}: cem tiques e 51.200 Flux ao todo. */
    public static final int TIME = 100;
    public static final int ENERGY = 51200;

    /** Uma saída da reciclagem: o item, quantos dele (com fração), e a pepita que leva a fração, se tiver. */
    public record Part(Item item, double amount, @Nullable Item nugget) {
    }

    private static volatile List<SWRecipes.ArcFurnace> recipes = List.of();
    private static volatile Map<Item, SWRecipes.ArcFurnace> byItem = Map.of();

    private ArcRecycling() {
    }

    /** {@code makeFuture}: o IE faz a conta na subida do servidor e na sincronização dos datapacks. */
    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(ArcRecycling::refresh);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, manager, success) -> {
            if (success) refresh(server);
        });
    }

    public static void refresh(MinecraftServer server) {
        List<SWRecipes.ArcFurnace> made = new Calculator(server).run();
        Map<Item, SWRecipes.ArcFurnace> map = new HashMap<>();
        for (SWRecipes.ArcFurnace recipe : made) map.putIfAbsent(BuiltInRegistries.ITEM.getValue(Identifier.parse(recipe.input().source())), recipe);
        recipes = List.copyOf(made);
        byItem = Map.copyOf(map);
    }

    /** As receitas de reciclagem da última conta, na ordem em que saíram. */
    public static List<SWRecipes.ArcFurnace> all() {
        return recipes;
    }

    /** A receita que recicla o item, se houver. */
    public static @Nullable SWRecipes.ArcFurnace forItem(Item item) {
        return byItem.get(item);
    }

    /**
     * {@code ArcRecyclingRecipe.generateActualOutput}: cada saída vezes o quanto resta da durabilidade; a parte inteira
     * em lingotes e o resto, em nonos, em pepitas.
     */
    public static List<ItemStack> actualOutputs(List<Part> parts, ItemStack input) {
        float mod = !input.isDamageableItem() ? 1.0F : (float) (input.getMaxDamage() - input.getDamageValue()) / (float) input.getMaxDamage();
        List<ItemStack> outs = new ArrayList<>();
        for (Part part : parts) {
            double scaledOut = (double) mod * part.amount();
            if (scaledOut >= 1.0) outs.add(new ItemStack(part.item(), (int) scaledOut));
            int nuggetOut = (int) ((scaledOut - (double) (int) scaledOut) * 9.0);
            if (nuggetOut > 0 && part.nugget() != null) outs.add(new ItemStack(part.nugget(), nuggetOut));
        }
        return outs;
    }

    /** {@code buildOutputList}: o que se mostra, de uma peça inteira (pepitas só com mais de um nono e pouco de sobra). */
    static List<SWRecipes.Produce> baseOutputs(List<Part> parts) {
        List<SWRecipes.Produce> list = new ArrayList<>();
        for (Part part : parts) {
            if (part.amount() >= 1.0) list.add(new SWRecipes.Produce(part.item(), (int) part.amount()));
            if (part.nugget() != null && part.amount() % 1.0 > 0.11) list.add(new SWRecipes.Produce(part.nugget(), (int) (9.0 * (part.amount() % 1.0))));
        }
        return list;
    }

    /** Uma receita de bancada ou da prensa, como a conta a vê: o que sai e uma pilha por entrada. */
    private record Source(Identifier id, ItemStack result, List<Ingredient> ingredients) {
    }

    /** {@code RecyclingCalculation}: o item, o metal já sabido e as peças que ainda faltam saber. */
    private static final class Calculation {
        final Item item;
        final Map<Item, Double> outputs;
        final Map<Item, Double> queried = new LinkedHashMap<>();

        Calculation(Item item, Map<Item, Double> outputs) {
            this.item = item;
            this.outputs = outputs;
        }

        boolean isValid() {
            return !this.outputs.isEmpty() && this.queried.isEmpty();
        }

        /** {@code validateSubcomponent}: com o valor de uma peça que faltava, soma o metal dela pela quantidade pedida. */
        boolean validateSubcomponent(Calculation calc) {
            if (isValid()) return true;
            if (!calc.isValid()) return false;
            Double queriedAmount = this.queried.remove(calc.item);
            if (queriedAmount != null) {
                for (Map.Entry<Item, Double> e : calc.outputs.entrySet()) {
                    this.outputs.merge(e.getKey(), e.getValue() * queriedAmount, Double::sum);
                }
            }
            return isValid();
        }
    }

    private static final class Calculator {
        private final MinecraftServer server;
        private final long startTime = System.currentTimeMillis();
        /** {@code knownItemValidity}: os enumerados já entram como recicláveis. */
        private final Map<Item, Boolean> knownItemValidity = new HashMap<>();
        private final Map<TagKey<Item>, ItemStack> preferred = new HashMap<>();
        private final List<Calculation> validated = new ArrayList<>();
        /** {@code ArrayListMultimap}: cada conta incompleta sob cada peça que ela espera. */
        private final Map<Item, List<Calculation>> nonValidated = new LinkedHashMap<>();
        private int invalidCount;

        Calculator(MinecraftServer server) {
            this.server = server;
            enumerated().filter(item -> !item.builtInRegistryHolder().is(BLACKLIST)).forEach(item -> this.knownItemValidity.put(item, true));
        }

        private static Stream<Item> enumerated() {
            Stream.Builder<Item> items = Stream.builder();
            for (String id : ALLOWED_ITEMS) BuiltInRegistries.ITEM.getOptional(Steelworks.id(id)).ifPresent(items::add);
            ALLOWED_VANILLA.forEach(items::add);
            tagItems(PLATES).forEach(items::add);
            tagItems(SHEETMETAL_SLABS).forEach(items::add);
            tagItems(WHITELIST).forEach(items::add);
            BuiltInRegistries.ITEM.getTags().forEach(named -> {
                Identifier location = named.key().location();
                boolean sheetmetal = location.getNamespace().equals("c") && location.getPath().startsWith("sheetmetals/");
                if (sheetmetal || ALLOWED_TAG_PREFIXES.stream().anyMatch(location.getPath()::startsWith)) {
                    named.stream().map(Holder::value).forEach(items::add);
                }
            });
            return items.build();
        }

        private static Stream<Item> tagItems(TagKey<Item> tag) {
            List<Item> list = new ArrayList<>();
            BuiltInRegistries.ITEM.getTagOrEmpty(tag).forEach(holder -> list.add(holder.value()));
            return list.stream();
        }

        /** {@code RECYCLING_ALLOWED}: as ferramentas, armas, armaduras, tesouras e baldes, e as ferramentas do engenheiro. */
        private static boolean simpleAllowed(Item item) {
            if (item == Items.AIR) return false;
            Holder<Item> holder = item.builtInRegistryHolder();
            for (TagKey<Item> tag : TOOL_TAGS) if (holder.is(tag)) return true;
            if (item instanceof ShearsItem || item instanceof BucketItem) return true;
            // armadura é o que se veste e dá pontos de armadura: o caixote nas costas e o planador não são
            Equippable equippable = item.components().get(DataComponents.EQUIPPABLE);
            if (equippable != null && ARMOR_SLOTS.contains(equippable.slot())) {
                ItemAttributeModifiers modifiers = item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
                for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) if (entry.attribute().value() == Attributes.ARMOR.value()) return true;
            }
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            return id.getNamespace().equals(Steelworks.MODID) && ALLOWED_TOOLS.contains(id.getPath());
        }

        /** {@code ArcRecyclingChecker.isAllowed}. */
        boolean isAllowed(ItemStack stack) {
            if (stack.is(BLACKLIST)) return false;
            return this.knownItemValidity.computeIfAbsent(stack.getItem(), Calculator::simpleAllowed);
        }

        /** {@code isValidRecyclingOutput}: não vazio e fora da etiqueta dos ignorados. */
        static boolean isValidRecyclingOutput(ItemStack stack) {
            return !stack.isEmpty() && !stack.is(IGNORED_COMPONENTS);
        }

        /** {@code getPreferredTagStack}: do mod preferido, e entre iguais pelo id. */
        ItemStack preferredTagStack(TagKey<Item> tag) {
            return this.preferred.computeIfAbsent(tag, key -> {
                List<Item> items = tagItems(key).toList();
                return preferredItem(items.stream()).map(Item::getDefaultInstance).orElse(ItemStack.EMPTY);
            }).copy();
        }

        /** {@code getPreferredElementbyMod}. */
        static Optional<Item> preferredItem(Stream<Item> items) {
            return items.min(Comparator.<Item>comparingInt(item -> {
                int index = MOD_PREFERENCE.indexOf(BuiltInRegistries.ITEM.getKey(item).getNamespace());
                return index < 0 ? MOD_PREFERENCE.size() : index;
            }).thenComparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
        }

        /** {@code getMatchingTagNames}: as etiquetas do item e as do bloco dele, em ordem de nome. */
        private static Set<String> tagNames(Item item) {
            Set<String> names = new TreeSet<>();
            item.builtInRegistryHolder().tags().forEach(tag -> names.add(tag.location().toString()));
            Block block = Block.byItem(item);
            if (block != Blocks.AIR) block.builtInRegistryHolder().tags().forEach(tag -> names.add(tag.location().toString()));
            return names;
        }

        /**
         * {@code getMatchingPrefixAndRemaining}: o começo e o material da primeira etiqueta que serve. O IE pega a primeira
         * de um conjunto sem ordem; aqui, em ordem de nome, a primeira cujo material tem lingote, e só sem nenhuma assim
         * a primeira que serve (a vareta de ferro também é de "todo metal", que não tem lingote).
         */
        String @Nullable [] matchingPrefixAndRemaining(Item item, Iterable<String> componentTypes) {
            String[] first = null;
            for (String name : tagNames(item)) {
                String path = Identifier.parse(name).getPath();
                for (String componentType : componentTypes) {
                    if (!path.startsWith(componentType)) continue;
                    String material = path.substring(componentType.length());
                    if (material.startsWith("/")) material = material.substring(1);
                    if (material.isEmpty()) continue;
                    String[] found = {componentType, material};
                    if (!preferredTagStack(ingotTag(material)).isEmpty()) return found;
                    if (first == null) first = found;
                }
            }
            return first;
        }

        /** {@code breakStackIntoPreciseIngots}: o lingote e quantos dele o item vale, ou nulo sem etiqueta conhecida. */
        @Nullable BrokenDown breakIntoIngots(ItemStack stack) {
            String[] type = matchingPrefixAndRemaining(stack.getItem(), PREFIX_TO_INGOT.keySet());
            if (type == null) return null;
            int[] relation = PREFIX_TO_INGOT.get(type[0]);
            return new BrokenDown(preferredTagStack(ingotTag(type[1])), (double) relation[0] / (double) relation[1]);
        }

        record BrokenDown(ItemStack ingot, double amount) {
        }

        private List<Source> sources() {
            ContextMap context = SlotDisplayContext.fromLevel(this.server.overworld());
            List<Source> crafting = new ArrayList<>();
            for (RecipeHolder<?> holder : this.server.getRecipeManager().getRecipes()) {
                Recipe<?> recipe = holder.value();
                if (recipe.getType() != RecipeType.CRAFTING) continue;
                ItemStack result = ItemStack.EMPTY;
                for (RecipeDisplay display : recipe.display()) {
                    result = display.result().resolveForFirstStack(context);
                    if (!result.isEmpty()) break;
                }
                // assembleRecyclingFilter: o tipo de receita e o que ela faz
                if (!isAllowed(result)) continue;
                crafting.add(new Source(holder.id().identifier(), result, recipe.placementInfo().ingredients()));
            }
            crafting.sort(Comparator.comparing(source -> source.id().toString()));
            // a prensa: o IE não dá as entradas dela à conta, só o que sai
            List<Source> list = new ArrayList<>(crafting);
            int index = 0;
            for (SWRecipes.MetalPress press : SWRecipes.METAL_PRESS.all()) {
                ItemStack result = new ItemStack(press.result(), press.resultCount());
                if (isAllowed(result)) list.add(new Source(Steelworks.id("metal_press/" + index), result, List.of()));
                index++;
            }
            return list;
        }

        List<SWRecipes.ArcFurnace> run() {
            for (Source source : sources()) {
                Calculation calc = recycleCalculation(source);
                if (calc == null) continue;
                if (calc.isValid()) {
                    this.validated.add(calc);
                } else {
                    for (Item item : calc.queried.keySet()) this.nonValidated.computeIfAbsent(item, i -> new ArrayList<>()).add(calc);
                    this.invalidCount++;
                }
            }
            int timeout = 0;
            while (!this.nonValidated.isEmpty() && timeout++ < this.invalidCount * 10) {
                List<Calculation> newlyValid = new ArrayList<>();
                for (Calculation valid : this.validated) {
                    List<Calculation> waiting = this.nonValidated.get(valid.item);
                    if (waiting == null) continue;
                    for (Calculation nonValid : waiting) if (nonValid.validateSubcomponent(valid)) newlyValid.add(nonValid);
                }
                if (newlyValid.isEmpty()) break;
                Set<Calculation> done = new HashSet<>(newlyValid);
                for (List<Calculation> waiting : this.nonValidated.values()) waiting.removeIf(done::contains);
                this.nonValidated.values().removeIf(List::isEmpty);
                this.validated.addAll(newlyValid);
            }

            List<SWRecipes.ArcFurnace> generated = new ArrayList<>();
            Set<Item> finished = new HashSet<>();
            for (Calculation valid : this.validated) {
                if (finished.add(valid.item) && !valid.outputs.isEmpty()) generated.add(makeRecipe(valid));
            }
            Set<Calculation> invalid = new LinkedHashSet<>();
            this.nonValidated.values().forEach(invalid::addAll);
            for (Calculation calc : invalid) {
                if (finished.add(calc.item) && !calc.outputs.isEmpty()) {
                    Steelworks.LOGGER.info("Reciclagem: {} ficou sem conta completa, falta saber de {}", BuiltInRegistries.ITEM.getKey(calc.item),
                            calc.queried.keySet().stream().map(BuiltInRegistries.ITEM::getKey).toList());
                    generated.add(makeRecipe(calc));
                }
            }
            Steelworks.LOGGER.info("Reciclagem do forno a arco: {} receitas em {} ms", generated.size(), System.currentTimeMillis() - this.startTime);
            return generated;
        }

        /** {@code getRecycleCalculation}. */
        private @Nullable Calculation recycleCalculation(Source source) {
            ItemStack stack = source.result();
            BrokenDown brokenDown = breakIntoIngots(stack);
            if (brokenDown != null && isValidRecyclingOutput(brokenDown.ingot()) && brokenDown.amount() > 0) {
                Map<Item, Double> outputs = new LinkedHashMap<>();
                outputs.put(brokenDown.ingot().getItem(), brokenDown.amount());
                return new Calculation(stack.getItem(), outputs);
            }
            List<Ingredient> inputs = source.ingredients();
            if (inputs.isEmpty()) return null;
            int resultCount = stack.getCount();
            Map<Item, Integer> missingSub = new LinkedHashMap<>();
            Map<Item, Double> outputs = new LinkedHashMap<>();
            for (Ingredient in : inputs) {
                ItemStack inputStack = preferredItem(in.items().map(Holder::value)).map(Item::getDefaultInstance).orElse(ItemStack.EMPTY);
                if (inputStack.isEmpty()) {
                    Steelworks.LOGGER.warn("Reciclagem: a receita {} tem entrada vazia e fica de fora", source.id());
                    return null;
                }
                brokenDown = breakIntoIngots(inputStack);
                if (brokenDown == null) {
                    if (isAllowed(inputStack) && isValidRecyclingOutput(inputStack)) missingSub.merge(inputStack.getItem(), inputStack.getCount(), Integer::sum);
                } else if (!brokenDown.ingot().isEmpty() && brokenDown.amount() > 0 && isValidRecyclingOutput(brokenDown.ingot())) {
                    outputs.merge(brokenDown.ingot().getItem(), brokenDown.amount(), Double::sum);
                }
            }
            if (outputs.isEmpty() && missingSub.isEmpty()) return null;
            Map<Item, Double> outputScaled = new LinkedHashMap<>();
            for (Map.Entry<Item, Double> e : outputs.entrySet()) outputScaled.put(e.getKey(), e.getValue() / (double) resultCount);
            Calculation calc = new Calculation(stack.getItem(), outputScaled);
            for (Map.Entry<Item, Integer> e : missingSub.entrySet()) calc.queried.put(e.getKey(), (double) e.getValue() / (double) resultCount);
            return calc;
        }

        /** {@code makeRecipe}: a peça na entrada, sem aditivo nem escória, 100 tiques e 51.200 Flux. */
        private SWRecipes.ArcFurnace makeRecipe(Calculation calc) {
            List<Part> parts = new ArrayList<>();
            for (Map.Entry<Item, Double> e : calc.outputs.entrySet()) {
                String[] type = matchingPrefixAndRemaining(e.getKey(), List.of("ingots"));
                ItemStack nugget = type == null ? ItemStack.EMPTY : preferredTagStack(nuggetTag(type[1]));
                parts.add(new Part(e.getKey(), e.getValue(), nugget.isEmpty() ? null : nugget.getItem()));
            }
            Identifier item = BuiltInRegistries.ITEM.getKey(calc.item);
            Predicate<ItemStack> test = stack -> stack.is(calc.item);
            return new SWRecipes.ArcFurnace(Steelworks.id("recycling/" + item.getNamespace() + "/" + item.getPath()),
                    new SWRecipes.SizedInput(test, 1, item.toString()), List.of(), baseOutputs(parts), List.of(), null, TIME, ENERGY,
                    List.copyOf(parts));
        }
    }

    private static TagKey<Item> ingotTag(String material) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/" + material));
    }

    private static TagKey<Item> nuggetTag(String material) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "nuggets/" + material));
    }
}
