package net.industrialnexus.nexus.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.industrialnexus.ic2.IC2Reborn;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * As receitas que o livro-guia mostra, lidas dos arquivos {@code data/industrialnexus/recipe} do próprio mod.
 *
 * <p>O cliente não recebe as receitas do servidor na 26.4 (só as do livro de receitas, já desmontadas), então o
 * livro lê os mesmos arquivos que o servidor carrega. Os rótulos ({@code #c:ingots/iron}) só se resolvem no
 * mundo, então cada casa guarda o texto e vira itens na hora de abrir o capítulo.
 */
public final class GuideRecipes {
    /**
     * {@code BLUEPRINT}: receita de planta da prancheta do Steelworks, desenhada como sem ordem. A fornalha, o defumador
     * e o cortador de pedras têm uma casa só.
     */
    public enum Kind {
        SHAPED, SHAPELESS, SMELTING, BLUEPRINT, SMOKING, STONECUTTING;

        /** Uma entrada só, desenhada no meio da grade. */
        public boolean single() {
            return this == SMELTING || this == SMOKING || this == STONECUTTING;
        }
    }

    /** Uma receita: o tipo, a largura da forma (3 para sem forma), o que vai em cada casa e o que sai. */
    public record Recipe(Kind kind, int width, List<List<String>> slots, String result, int count, int dyedColor) {
        public Recipe(Kind kind, int width, List<List<String>> slots, String result, int count) {
            this(kind, width, slots, result, count, -1);
        }

        /** As opções de cada casa, já resolvidas em itens (vazia para casa vazia). */
        public List<List<ItemStack>> resolve() {
            List<List<ItemStack>> resolved = new ArrayList<>();
            for (List<String> slot : this.slots) resolved.add(options(slot));
            return resolved;
        }

        public ItemStack output() {
            ItemStack output = stack(this.result, this.count);
            // a cor que a planta dá ao sinalizador
            if (this.dyedColor != -1) {
                output.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(this.dyedColor));
            }
            return output;
        }

        /** Só desfaz a laje do próprio item (duas lajes, um bloco): não é a receita que o livro quer mostrar. */
        public boolean undoesSlab() {
            String slab = this.result + "_slab";
            return this.slots.stream().allMatch(slot -> slot.isEmpty() || slot.equals(List.of(slab)));
        }
    }

    private static Map<String, List<Recipe>> byResult;

    private GuideRecipes() {}

    /** As receitas que fazem o item, na ordem dos arquivos. */
    public static List<Recipe> of(String itemId) {
        if (byResult == null) load();
        return byResult.getOrDefault(itemId, List.of());
    }

    private static void load() {
        byResult = new HashMap<>();
        for (String folder : new String[]{"recipe", "steelworks/blueprint"}) {
            FabricLoader.getInstance().getModContainer(IC2Reborn.MODID)
                    .flatMap(container -> container.findPath("data/" + IC2Reborn.MODID + "/" + folder))
                    .ifPresent(GuideRecipes::readAll);
        }
    }

    private static void readAll(Path folder) {
        try (Stream<Path> files = Files.walk(folder)) {
            files.filter(path -> path.toString().endsWith(".json")).sorted().forEach(GuideRecipes::read);
        } catch (IOException error) {
            IC2Reborn.LOGGER.warn("livro-guia: não deu para ler as receitas em {}", folder, error);
        }
    }

    private static void read(Path file) {
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            Recipe recipe = parse(json);
            if (recipe != null) byResult.computeIfAbsent(recipe.result(), key -> new ArrayList<>()).add(recipe);
        } catch (IOException | RuntimeException error) {
            IC2Reborn.LOGGER.warn("livro-guia: receita que não entendi em {}", file, error);
        }
    }

    /** Lê uma receita de bancada (com ou sem forma), de fornalha, defumador, cortador de pedras ou de planta; as outras o livro não mostra. */
    static Recipe parse(JsonObject json) {
        String type = json.has("type") ? json.get("type").getAsString() : "";
        JsonObject result = json.has("result") && json.get("result").isJsonObject() ? json.getAsJsonObject("result") : null;
        if (result == null || !result.has("id")) return null;
        String id = result.get("id").getAsString();
        int count = result.has("count") ? result.get("count").getAsInt() : 1;
        if (type.isEmpty() && json.has("category") && json.has("inputs")) {
            // planta: cada entrada ocupa uma casa por unidade (duas chapas, duas casas)
            List<List<String>> slots = new ArrayList<>();
            for (JsonElement element : json.getAsJsonArray("inputs")) {
                JsonObject input = element.getAsJsonObject();
                int times = input.has("count") ? input.get("count").getAsInt() : 1;
                for (int i = 0; i < times; i++) slots.add(List.of(input.get("input").getAsString()));
            }
            JsonObject components = result.has("components") ? result.getAsJsonObject("components") : null;
            int dyed = components != null && components.has("minecraft:dyed_color") ? components.get("minecraft:dyed_color").getAsInt() : -1;
            return new Recipe(Kind.BLUEPRINT, 3, slots, id, count, dyed);
        }
        switch (type) {
            case "minecraft:crafting_shaped", "industrialnexus:turn_and_copy", "industrialnexus:revolver_assembly" -> {
                JsonArray pattern = json.getAsJsonArray("pattern");
                JsonObject key = json.getAsJsonObject("key");
                int width = 0;
                for (JsonElement row : pattern) width = Math.max(width, row.getAsString().length());
                List<List<String>> slots = new ArrayList<>();
                for (JsonElement row : pattern) {
                    String line = row.getAsString();
                    for (int i = 0; i < width; i++) {
                        char letter = i < line.length() ? line.charAt(i) : ' ';
                        slots.add(letter == ' ' || !key.has(String.valueOf(letter)) ? List.of() : specs(key.get(String.valueOf(letter))));
                    }
                }
                return new Recipe(Kind.SHAPED, width, slots, id, count);
            }
            case "minecraft:crafting_shapeless" -> {
                List<List<String>> slots = new ArrayList<>();
                for (JsonElement ingredient : json.getAsJsonArray("ingredients")) slots.add(specs(ingredient));
                return new Recipe(Kind.SHAPELESS, 3, slots, id, count);
            }
            case "minecraft:smelting", "minecraft:blasting" -> {
                return new Recipe(Kind.SMELTING, 1, List.of(specs(json.get("ingredient"))), id, count);
            }
            case "minecraft:smoking" -> {
                return new Recipe(Kind.SMOKING, 1, List.of(specs(json.get("ingredient"))), id, count);
            }
            case "minecraft:stonecutting" -> {
                return new Recipe(Kind.STONECUTTING, 1, List.of(specs(json.get("ingredient"))), id, count);
            }
            default -> {
                return null;
            }
        }
    }

    /** Um ingrediente: um id, um rótulo ({@code #...}) ou uma lista deles. */
    private static List<String> specs(JsonElement element) {
        List<String> specs = new ArrayList<>();
        if (element.isJsonArray()) {
            for (JsonElement each : element.getAsJsonArray()) specs.addAll(specs(each));
        } else if (element.isJsonPrimitive()) {
            specs.add(element.getAsString());
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("item")) specs.add(object.get("item").getAsString());
            if (object.has("tag")) specs.add("#" + object.get("tag").getAsString());
            // o fluido como ingrediente do Steelworks: no livro, o balde dele
            if (object.has("fabric:type") && object.get("fabric:type").getAsString().equals("industrialnexus:fluid_stack") && object.has("fluid")) {
                String fluid = object.get("fluid").getAsString();
                specs.add(fluid.equals("minecraft:water") ? "minecraft:water_bucket" : fluid + "_bucket");
            }
        }
        return specs;
    }

    /** Os itens que servem numa casa: os ids diretos e os itens dos rótulos, sem repetir. */
    static List<ItemStack> options(List<String> specs) {
        List<ItemStack> stacks = new ArrayList<>();
        List<Item> seen = new ArrayList<>();
        for (String spec : specs) {
            if (spec.startsWith("#")) {
                Identifier tag = Identifier.tryParse(spec.substring(1));
                if (tag == null) continue;
                for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, tag))) {
                    if (!seen.contains(holder.value())) {
                        seen.add(holder.value());
                        stacks.add(new ItemStack(holder));
                    }
                }
            } else {
                ItemStack stack = stack(spec, 1);
                if (!stack.isEmpty() && !seen.contains(stack.getItem())) {
                    seen.add(stack.getItem());
                    stacks.add(stack);
                }
            }
        }
        return stacks;
    }

    static ItemStack stack(String id, int count) {
        Identifier key = Identifier.tryParse(id);
        if (key == null) return ItemStack.EMPTY;
        return BuiltInRegistries.ITEM.getOptional(key).map(item -> new ItemStack(item, count)).orElse(ItemStack.EMPTY);
    }
}
