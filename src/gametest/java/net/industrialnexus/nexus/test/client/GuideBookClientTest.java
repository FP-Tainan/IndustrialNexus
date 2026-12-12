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
            // em português, como no jogo do Tainan: a quebra das linhas (e com ela a paginação) muda com o idioma
            context.runOnClient(minecraft -> {
                minecraft.getLanguageManager().setSelected("pt_br");
                minecraft.getLanguageManager().onResourceManagerReload(minecraft.getResourceManager());
            });
            context.waitTicks(10);

            for (int index = 0; index < GuideContents.PARTS.size(); index++) {
                int part = index;
                context.runOnClient(minecraft -> minecraft.setScreenAndShow(new GuideBookScreen(part)));
                context.waitTicks(5);
                context.takeScreenshot("guia_mapa_" + GuideContents.PARTS.get(index).key());
            }

            // a aba Steel não cabe na folha: rolada até o fim para a direita (os capítulos de armas, em cima) e até o
            // fim para baixo (os de logística, à esquerda), com as barras de rolagem no fim do trilho
            int steel = GuideContents.PARTS.indexOf(GuideContents.PARTS.stream().filter(each -> each.key().equals("steel")).findFirst().orElseThrow());
            scrolled(context, steel, -100, 0, "guia_mapa_steel_direita");
            scrolled(context, steel, 0, -100, "guia_mapa_steel_baixo");

            // todos os capítulos abrem e se desenham (sem foto): pega receita ou estrutura que quebre a página
            for (GuideContents.Part part : GuideContents.PARTS) {
                for (GuideContents.Chapter chapter : part.chapters()) {
                    context.runOnClient(minecraft -> minecraft.setScreenAndShow(
                            new GuideChapterScreen(new GuideBookScreen(GuideContents.PARTS.indexOf(part)), part, chapter)));
                    context.waitTick();
                }
            }

            chapter(context, "welcome", "start", "guia_inicio");
            chapter(context, "energy", "units", "guia_unidades");
            chapter(context, "energy", "kinetic", "guia_torque");
            chapter(context, "energy", "multimeter", "guia_multimetro");
            chapter(context, "nuclear", "assembly", "guia_reator");
            chapter(context, "nuclear", "fluid", "guia_reator_fluido");
            chapter(context, "following", "latex", "guia_latex");
            chapter(context, "following", "world", "guia_laser");
            chapter(context, "steel", "coke_oven", "guia_coqueria");
            chapter(context, "steel", "intro", "guia_steel");
            chapter(context, "steel", "metals", "guia_metais_novos");
            chapter(context, "steel", "hemp", "guia_canhamo");
            chapter(context, "steel", "signs", "guia_placas");
            chapter(context, "steel", "gunpowder_barrels", "guia_barril_de_polvora");
            chapter(context, "steel", "alloy_kiln", "guia_forno_liga");
            chapter(context, "steel", "improved_blast_furnace", "guia_alto_forno_aprimorado");
            chapter(context, "steel", "components", "guia_componentes");
            chapter(context, "steel", "workbench", "guia_prancheta");
            chapter(context, "steel", "connectors", "guia_fios");
            chapter(context, "steel", "transformers", "guia_transformadores");
            chapter(context, "steel", "breakers", "guia_disjuntores");
            chapter(context, "steel", "capacitors", "guia_capacitores");
            chapter(context, "steel", "kinetic", "guia_cinetica");
            chapter(context, "steel", "heat", "guia_calor");
            chapter(context, "steel", "decoration", "guia_decoracao");
            chapter(context, "steel", "crusher", "guia_britador");
            chapter(context, "steel", "storage", "guia_tanque_silo");
            chapter(context, "steel", "conveyors", "guia_esteiras");
            chapter(context, "steel", "clinker_brick", "guia_clinquer");
            chapter(context, "steel", "hempcrete", "guia_concreto_de_canhamo");
            chapter(context, "steel", "concrete", "guia_concreto");
            chapter(context, "steel", "metal_press", "guia_prensa");
            chapter(context, "steel", "sawmill", "guia_serraria");
            chapter(context, "steel", "treated_wood", "guia_madeira_tratada");
            chapter(context, "steel", "wallmounts", "guia_postes_e_suportes");
            chapter(context, "steel", "lightning_rod", "guia_para_raios");
            chapter(context, "steel", "automated_workbench", "guia_prancheta_automatica");
            chapter(context, "steel", "assembler", "guia_montadora");
            chapter(context, "steel", "mineral_deposits", "guia_veios_minerais");
            chapter(context, "steel", "excavator", "guia_escavadeira");
            chapter(context, "steel", "resonanz_observer", "guia_observador_ressonante");
            chapter(context, "steel", "garden_cloche", "guia_redoma_de_cultivo");
            chapter(context, "steel", "redstone_wiring", "guia_fiacao_de_redstone");
            chapter(context, "steel", "redstone_logic", "guia_logica_de_redstone");
            chapter(context, "steel", "logic_circuits", "guia_circuitos_logicos");
            chapter(context, "steel", "machine_interface", "guia_interface_de_maquina");
            chapter(context, "steel", "radio_tower", "guia_torre_de_radio");
            chapter(context, "steel", "storage_crates", "guia_caixotes");
            chapter(context, "steel", "catwalks", "guia_passarelas");
            chapter(context, "steel", "storage_shelf", "guia_estante");
            chapter(context, "steel", "feedthrough", "guia_isoladores");
            chapter(context, "steel", "storage_minecarts", "guia_carrinhos");
            chapter(context, "steel", "turntable", "guia_mesa_giratoria");
            chapter(context, "steel", "sorter", "guia_roteador");
            chapter(context, "steel", "fluid_sorter", "guia_roteador_fluidos");
            chapter(context, "steel", "item_batcher", "guia_loteador");
            chapter(context, "steel", "chutes", "guia_calhas");
            chapter(context, "steel", "item_hatch", "guia_escotilha");
            chapter(context, "steel", "pipe_valve", "guia_valvula");
            chapter(context, "steel", "strip_curtain", "guia_cortina");
            chapter(context, "steel", "charging_station", "guia_estacao_de_carga");
            chapter(context, "steel", "electromagnet", "guia_eletroima");
            chapter(context, "steel", "siren", "guia_sirene");
            chapter(context, "steel", "engineered_lighting", "guia_iluminacao");
            chapter(context, "steel", "razor_wire", "guia_arame_farpado");
            chapter(context, "steel", "tesla_coil", "guia_bobina_de_tesla");
            chapter(context, "steel", "fluid_pipes", "guia_barris_canos");
            chapter(context, "steel", "squeezer", "guia_espremedora");
            chapter(context, "steel", "ethanol_fermenter", "guia_fermentador");
            chapter(context, "steel", "refinery", "guia_refinaria");
            chapter(context, "steel", "diesel_generator", "guia_gerador_diesel");
            chapter(context, "steel", "mixer", "guia_misturador");
            chapter(context, "steel", "pressure_pump", "guia_bomba_de_pressao");
            chapter(context, "steel", "bottling_machine", "guia_envasadora");
            chapter(context, "steel", "arc_furnace", "guia_forno_a_arco");
            chapter(context, "steel", "raiders", "guia_novos_invasores");
            aim(context);
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(5);
        }
    }

    /**
     * A mira do mouse na vista em 3D: a primeira instalação parada no ângulo de saída (rumo 225, inclinação 30) na
     * página 4 de Unidades, e o mouse em cima do triturador (ponta leste, em cima à direita) e do gerador (ponta
     * oeste, embaixo à esquerda). A foto mostra o balão com o nome de cada um. As contas, numa janela de 854×480 com
     * escala 2: a vista tem o meio em (288, 127) e 22,95 por bloco, e as pontas ficam a (±32,4, ∓16,2) do meio.
     */
    private static void aim(ClientGameTestContext context) {
        GuideContents.Part part = GuideContents.PARTS.stream().filter(each -> each.key().equals("energy")).findFirst().orElseThrow();
        context.runOnClient(minecraft -> {
            GuideChapterScreen screen = new GuideChapterScreen(new GuideBookScreen(GuideContents.PARTS.indexOf(part)), part, part.chapter("units"));
            minecraft.setScreenAndShow(screen);
            screen.turnTo(1);
            screen.holdViews(225.0F, 30.0F);
        });
        context.waitTicks(3);
        context.getInput().setCursorPos(2 * (288 + 32.4), 2 * (127 - 16.2));
        context.waitTicks(3);
        context.takeScreenshot("guia_mira_triturador");
        context.getInput().setCursorPos(2 * (288 - 32.4), 2 * (127 + 16.2));
        context.waitTicks(3);
        context.takeScreenshot("guia_mira_gerador");
        context.getInput().setCursorPos(0, 0);
    }

    /** Abre o mapa de uma aba, gira a roda do mouse no meio da folha e fotografa. */
    private static void scrolled(ClientGameTestContext context, int part, double scrollX, double scrollY, String name) {
        context.runOnClient(minecraft -> {
            GuideBookScreen screen = new GuideBookScreen(part);
            minecraft.setScreenAndShow(screen);
            screen.mouseScrolled(screen.width / 2.0, screen.height / 2.0, scrollX, scrollY);
        });
        context.waitTicks(5);
        context.takeScreenshot(name);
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
