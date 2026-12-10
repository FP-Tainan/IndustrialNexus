package net.industrialnexus.nexus;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O livro-guia e os dois idiomas andam juntos: nada falta, nada sobra, e os nomes originais não aparecem. */
class GuideContentsTest {
    private static final Path LANG = Path.of("src/main/resources/assets/industrialnexus/lang");
    private static final String GUIDE = "guide.industrialnexus.";

    private static JsonObject lang(String name) throws IOException {
        return JsonParser.parseString(Files.readString(LANG.resolve(name + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyChapterHasTitleAndPagesInBothLanguages() throws IOException {
        for (String name : new String[]{"pt_br", "en_us"}) {
            JsonObject lang = lang(name);
            List<String> missing = new ArrayList<>();
            Set<String> used = new HashSet<>();
            for (GuideContents.Part part : GuideContents.PARTS) {
                if (!lang.has("gui.industrialnexus.guide.part." + part.key())) missing.add("aba " + part.key());
                for (String[] chapter : part.chapters()) {
                    String base = GUIDE + part.key() + "." + chapter[0] + ".";
                    if (!lang.has(base + "title")) missing.add(base + "title");
                    if (!lang.has(base + "1")) missing.add(base + "1");
                    used.add(base + "title");
                    for (int i = 1; lang.has(base + i); i++) used.add(base + i);
                }
            }
            assertTrue(missing.isEmpty(), name + ": faltam " + missing);
            List<String> loose = lang.keySet().stream().filter(k -> k.startsWith(GUIDE) && !used.contains(k)).sorted().toList();
            assertTrue(loose.isEmpty(), name + ": textos do guia que nenhum capítulo mostra " + loose);
        }
    }

    @Test
    void bothLanguagesHaveTheSamePages() throws IOException {
        Set<String> pt = new HashSet<>(lang("pt_br").keySet());
        Set<String> en = new HashSet<>(lang("en_us").keySet());
        pt.removeIf(k -> !k.startsWith(GUIDE));
        en.removeIf(k -> !k.startsWith(GUIDE));
        assertEquals(pt, en);
    }

    @Test
    void chapterIconsExist() throws IOException {
        JsonObject en = lang("en_us");
        List<String> missing = new ArrayList<>();
        for (GuideContents.Part part : GuideContents.PARTS) {
            for (String[] chapter : part.chapters()) {
                String[] id = chapter[1].split(":");
                if (!id[0].equals("industrialnexus")) continue;
                if (!en.has("item.industrialnexus." + id[1]) && !en.has("block.industrialnexus." + id[1])) missing.add(chapter[1]);
            }
        }
        assertTrue(missing.isEmpty(), "ícones que não existem: " + missing);
    }

    @Test
    void originalModNamesStayOutOfTheGame() throws IOException {
        for (String name : new String[]{"pt_br", "en_us"}) {
            JsonObject lang = lang(name);
            List<String> found = lang.keySet().stream()
                    .filter(k -> lang.get(k).getAsString().matches("(?s).*(IndustrialCraft|BuildCraft|Industrial Foregoing|Foreworks).*"))
                    .toList();
            assertTrue(found.isEmpty(), name + ": nome original em " + found);
        }
    }
}
