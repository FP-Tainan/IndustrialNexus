package net.industrialnexus.nexus.test.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.industrialnexus.nexus.GuideContents;
import net.industrialnexus.nexus.client.GuideBookScreen;
import net.industrialnexus.nexus.client.guide.GuideChapterScreen;

/**
 * Abre o livro-guia e tira retrato de cada mapa e de alguns capítulos (texto, receitas e estruturas em 3D),
 * para se ver a planta do jeito que ela ficou. As fotos vão para {@code build/run/clientGameTest/screenshots}.
 */
public class GuideBookClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            singleplayer.getServer().runCommand("time set noon");
            context.waitTicks(10);

            for (int index = 0; index < GuideContents.PARTS.size(); index++) {
                int part = index;
                context.runOnClient(minecraft -> minecraft.setScreenAndShow(new GuideBookScreen(part)));
                context.waitTicks(5);
                context.takeScreenshot("guia_mapa_" + GuideContents.PARTS.get(index).key());
            }

            chapter(context, "welcome", "start", "guia_inicio");
            chapter(context, "energy", "generators", "guia_geradores");
            chapter(context, "nuclear", "assembly", "guia_reator");
            chapter(context, "nuclear", "fluid", "guia_reator_fluido");
            chapter(context, "following", "world", "guia_laser");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(5);
        }
    }

    /** Abre o capítulo e fotografa cada par de páginas. */
    private static void chapter(ClientGameTestContext context, String partKey, String chapterKey, String name) {
        GuideContents.Part part = GuideContents.PARTS.stream().filter(each -> each.key().equals(partKey)).findFirst().orElseThrow();
        GuideContents.Chapter chapter = part.chapter(chapterKey);
        int[] spreads = new int[1];
        context.runOnClient(minecraft -> {
            GuideChapterScreen screen = new GuideChapterScreen(new GuideBookScreen(GuideContents.PARTS.indexOf(part)), part, chapter);
            minecraft.setScreenAndShow(screen);
            spreads[0] = screen.spreads();
        });
        context.waitTicks(5);
        for (int spread = 0; spread < spreads[0]; spread++) {
            int target = spread;
            context.runOnClient(minecraft -> {
                if (minecraft.gui.screen() instanceof GuideChapterScreen screen) screen.turnTo(target);
            });
            context.waitTicks(3);
            context.takeScreenshot(name + "_" + (spread + 1));
        }
    }
}
