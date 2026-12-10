package net.industrialnexus.nexus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * O livro-guia do Industrial Nexus: três abas no alto (IC2, BuildCraft, Industrial Foregoing), capítulos à
 * esquerda e páginas à direita. É a tela que os três mods tinham, cada um com a sua, posta num livro só.
 * O texto vem das traduções {@code guide.industrialnexus.<parte>.<capítulo>.<página>}, contadas a partir de 1
 * enquanto existirem.
 */
public class GuideBookScreen extends Screen {
    /** Uma parte do mod: a chave das traduções, a cor do fundo e os capítulos (nome e item do ícone). */
    private record Part(String key, int background, String[][] chapters) {}

    private static final Part[] PARTS = {
            new Part("ic2", 0xF02B2118, new String[][]{
                    {"intro", "minecraft:book"},
                    {"energy", "industrialnexus:cable_copper_insulated"},
                    {"conversion", "industrialnexus:kinetic_generator"},
                    {"generators", "industrialnexus:generator"},
                    {"machines", "industrialnexus:macerator"},
                    {"advanced_machines", "industrialnexus:rotary_macerator"},
                    {"advanced_solar", "industrialnexus:quantum_solar_panel"},
                    {"metallurgy", "industrialnexus:blast_furnace"},
                    {"upgrades", "industrialnexus:upgrade_overclocker"},
                    {"logistics", "industrialnexus:electric_pump"},
                    {"heat_steam", "industrialnexus:steam_generator"},
                    {"kinetic", "industrialnexus:rotor_iron"},
                    {"reactor", "industrialnexus:nuclear_reactor"},
                    {"uu", "industrialnexus:replicator"},
                    {"crops", "industrialnexus:crop_stick"},
                    {"tools", "industrialnexus:nano_saber"},
                    {"utilities", "industrialnexus:tesla_coil"},
                    {"multimeter", "industrialnexus:multimeter"},
            }),
            new Part("buildcraft", 0xF0262B30, new String[][]{
                    {"intro", "industrialnexus:gear_wood"},
                    {"tools", "industrialnexus:wrench"},
                    {"engines", "industrialnexus:stirling_engine"},
                    {"factory", "industrialnexus:pump"},
                    {"quarry", "industrialnexus:quarry"},
                    {"pipes", "industrialnexus:pipe_items_wood"},
                    {"fluid_pipes", "industrialnexus:pipe_fluids_wood"},
                    {"special_pipes", "industrialnexus:pipe_items_lapis"},
                    {"oil", "industrialnexus:oil_bucket"},
                    {"silicon", "industrialnexus:laser"},
                    {"gates", "industrialnexus:gate"},
                    {"builders", "industrialnexus:architect_table"},
            }),
            new Part("machines", 0xF0202A22, new String[][]{
                    {"intro", "industrialnexus:machine_frame"},
                    {"energy", "industrialnexus:cable_copper_insulated"},
                    {"latex", "industrialnexus:latex_processing_unit"},
                    {"generators", "industrialnexus:biofuel_generator"},
                    {"agriculture", "industrialnexus:crop_recolector"},
                    {"animals", "industrialnexus:animal_resource_harvester"},
                    {"mobs", "industrialnexus:mob_relocator"},
                    {"magic", "industrialnexus:enchantment_aplicator"},
                    {"processing", "industrialnexus:dye_mixer"},
                    {"ore", "industrialnexus:ore_washer"},
                    {"world", "industrialnexus:laser_base"},
                    {"storage", "industrialnexus:black_hole_unit"},
                    {"conveyors", "industrialnexus:conveyor"},
                    {"tools", "industrialnexus:infinity_drill"},
                    {"addons", "industrialnexus:range_addon_0"},
            }),
    };
    private static final int WIDTH = 360;
    private static final int HEIGHT = 232;
    private static final int LIST_WIDTH = 132;
    private static final int TAB_HEIGHT = 14;
    private static final int PAPER = 0xFFEFE6CF;
    private static final int INK = 0xFF3A2E1F;

    /** A parte aberta da última vez fica aberta enquanto o jogo roda. */
    private static int lastPart;

    private int part = lastPart;
    private int chapter;
    private int page;
    private int left;
    private int top;
    private final List<Button> tabs = new ArrayList<>();

    public GuideBookScreen() {
        super(Component.translatableWithFallback("gui.industrialnexus.guide.title", "Industrial Nexus"));
    }

    private Part current() {
        return PARTS[this.part];
    }

    private String key(int chapter, String suffix) {
        return "guide.industrialnexus." + current().key() + "." + current().chapters()[chapter][0] + "." + suffix;
    }

    private int pages(int chapter) {
        int count = 0;
        while (Language.getInstance().has(key(chapter, String.valueOf(count + 1)))) count++;
        return Math.max(1, count);
    }

    private ItemStack icon(int chapter) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse(current().chapters()[chapter][1])).orElse(Items.BOOK));
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        this.tabs.clear();
        int tabWidth = (WIDTH - 12) / PARTS.length;
        for (int i = 0; i < PARTS.length; i++) {
            int index = i;
            Button tab = Button.builder(Component.translatableWithFallback("gui.industrialnexus.guide.part." + PARTS[i].key(), PARTS[i].key()), button -> {
                this.part = index;
                lastPart = index;
                this.chapter = 0;
                this.page = 0;
                rebuildWidgets();
            }).bounds(this.left + 6 + i * tabWidth, this.top - TAB_HEIGHT - 2, tabWidth - 2, TAB_HEIGHT).build();
            tab.active = i != this.part; // a aba aberta fica apagada, como uma aba de verdade
            this.tabs.add(addRenderableWidget(tab));
        }
        String[][] chapters = current().chapters();
        for (int i = 0; i < chapters.length; i++) {
            int index = i;
            addRenderableWidget(Button.builder(Component.translatableWithFallback(key(i, "title"), chapters[i][0]), button -> {
                this.chapter = index;
                this.page = 0;
            }).bounds(this.left + 6, this.top + 20 + i * 11, LIST_WIDTH - 6, 11).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"), button -> this.page = Math.max(0, this.page - 1))
                .bounds(this.left + WIDTH - 62, this.top + HEIGHT - 20, 24, 14).build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> this.page = Math.min(pages(this.chapter) - 1, this.page + 1))
                .bounds(this.left + WIDTH - 32, this.top + HEIGHT - 20, 24, 14).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float partialTick = graphics.partialTicks();
        super.extractBackground(graphics);
        graphics.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, current().background());
        graphics.fill(this.left + LIST_WIDTH + 4, this.top + 18, this.left + WIDTH - 6, this.top + HEIGHT - 24, PAPER);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float partialTick = graphics.partialTicks();
        super.extractRenderState(graphics);
        graphics.text(this.font, this.title, this.left + 8, this.top + 6, 0xFFFFD27A, true);
        int pageLeft = this.left + LIST_WIDTH + 10;
        int pageWidth = WIDTH - LIST_WIDTH - 22;
        graphics.item(icon(this.chapter), pageLeft, this.top + 22);
        graphics.text(this.font, Component.translatableWithFallback(key(this.chapter, "title"), current().chapters()[this.chapter][0]),
                pageLeft + 20, this.top + 26, INK, false);
        graphics.textWithWordWrap(this.font, Component.translatable(key(this.chapter, String.valueOf(this.page + 1))),
                pageLeft, this.top + 44, pageWidth, INK, false);
        graphics.text(this.font, Component.literal((this.page + 1) + " / " + pages(this.chapter)),
                this.left + LIST_WIDTH + 10, this.top + HEIGHT - 17, 0xFFD8C8A8, false);
    }
}
