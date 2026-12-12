package net.industrialnexus.nexus;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.industrialnexus.nexus.GuideContents.Chapter;
import net.industrialnexus.nexus.GuideContents.Part;
import net.industrialnexus.nexus.GuideStructures.Structure;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** O mapa de cada aba do livro-guia, as receitas que os capítulos mostram e as estruturas em 3D. */
class GuideMapTest {
    private static final Path LANG = Path.of("src/main/resources/assets/industrialnexus/lang");
    private static final Path RECIPES = Path.of("src/main/resources/data/industrialnexus/recipe");
    /** Receitas de planta da prancheta do Steelworks: o livro também as mostra. */
    private static final Path BLUEPRINTS = Path.of("src/main/resources/data/industrialnexus/steelworks/blueprint");
    private static final Set<String> SHOWN = Set.of("minecraft:crafting_shaped", "industrialnexus:turn_and_copy", "industrialnexus:revolver_assembly", "minecraft:crafting_shapeless", "minecraft:smelting", "minecraft:blasting",
            "minecraft:smoking", "minecraft:stonecutting");

    private static JsonObject lang(String name) throws IOException {
        return JsonParser.parseString(Files.readString(LANG.resolve(name + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static boolean named(JsonObject lang, String id, String... kinds) {
        String[] parts = id.split(":");
        for (String kind : kinds) if (lang.has(kind + "." + parts[0] + "." + parts[1])) return true;
        return false;
    }

    /** Casas sem repetir, ligações só para capítulos da mesma aba e sempre para a coluna seguinte (duas casas à direita). */
    @Test
    void everyMapIsConsistent() {
        List<String> problems = new ArrayList<>();
        for (Part part : GuideContents.PARTS) {
            Set<String> keys = new HashSet<>();
            Set<String> cells = new HashSet<>();
            for (Chapter chapter : part.chapters()) {
                if (!keys.add(chapter.key())) problems.add(part.key() + ": capítulo repetido " + chapter.key());
                if (!cells.add(chapter.column() + "," + chapter.row())) problems.add(part.key() + ": casa repetida em " + chapter.key());
                for (String after : chapter.after()) {
                    Chapter parent = part.chapter(after);
                    if (parent == null) problems.add(part.key() + "." + chapter.key() + ": liga a " + after + ", que não existe");
                    else if (parent.column() + 2 != chapter.column()) {
                        // a linha dobra no vão entre as duas colunas; pulando colunas, ela passaria por dentro de outras casas
                        problems.add(part.key() + "." + chapter.key() + ": a linha de " + after + " não vai só até a coluna seguinte");
                    }
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    /** Cada item com receita no livro existe e tem uma receita de bancada, de fornalha ou de planta nos dados do mod. */
    @Test
    void everyRecipeIsInTheData() throws IOException {
        Set<String> made = new HashSet<>();
        try (Stream<Path> files = Files.walk(RECIPES)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                if (!json.has("type") || !SHOWN.contains(json.get("type").getAsString())) continue;
                if (json.has("result") && json.get("result").isJsonObject() && json.getAsJsonObject("result").has("id")) {
                    made.add(json.getAsJsonObject("result").get("id").getAsString());
                }
            }
        }
        try (Stream<Path> files = Files.walk(BLUEPRINTS)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                if (json.has("result") && json.get("result").isJsonObject() && json.getAsJsonObject("result").has("id")) {
                    made.add(json.getAsJsonObject("result").get("id").getAsString());
                }
            }
        }
        JsonObject en = lang("en_us");
        List<String> problems = new ArrayList<>();
        for (Part part : GuideContents.PARTS) {
            for (Chapter chapter : part.chapters()) {
                for (String id : chapter.recipes()) {
                    if (!named(en, id, "item", "block")) problems.add(part.key() + "." + chapter.key() + ": item que não existe " + id);
                    else if (!made.contains(id)) problems.add(part.key() + "." + chapter.key() + ": sem receita de bancada, fornalha ou planta " + id);
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    /** As estruturas citadas existem, têm camadas do mesmo tamanho, toda letra na legenda, blocos de verdade e nome. */
    @Test
    void everyStructureIsWellFormed() throws IOException {
        JsonObject pt = lang("pt_br");
        JsonObject en = lang("en_us");
        List<String> problems = new ArrayList<>();
        for (Part part : GuideContents.PARTS) {
            for (Chapter chapter : part.chapters()) {
                for (String key : chapter.structures()) {
                    if (!GuideStructures.ALL.containsKey(key)) problems.add(part.key() + "." + chapter.key() + ": estrutura que não existe " + key);
                }
            }
        }
        for (Structure structure : GuideStructures.ALL.values()) {
            String key = structure.key();
            for (String[] layer : structure.layers()) {
                if (layer.length != structure.sizeZ()) problems.add(key + ": camada com outro número de linhas");
                for (String row : layer) {
                    if (row.length() != structure.sizeX()) problems.add(key + ": linha de outro tamanho: " + row);
                    for (char letter : row.toCharArray()) {
                        if (letter != '.' && letter != ' ' && !structure.legend().containsKey(letter)) problems.add(key + ": letra fora da legenda " + letter);
                    }
                }
            }
            for (String state : structure.legend().values()) {
                String block = GuideStructures.blockId(state);
                if (!block.startsWith("minecraft:") && !named(en, block, "block")) problems.add(key + ": bloco que não existe " + state);
            }
            for (JsonObject lang : List.of(pt, en)) {
                if (!lang.has("gui.industrialnexus.guide.structure." + key)) problems.add(key + ": sem nome traduzido");
            }
            if (structure.materials().isEmpty()) problems.add(key + ": estrutura vazia");
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }
}
