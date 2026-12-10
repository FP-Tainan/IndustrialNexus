package net.industrialnexus.nexus;

/**
 * O que o livro-guia mostra: as seis abas e, em cada uma, os capítulos (chave e item do ícone).
 * O texto vem das traduções {@code guide.industrialnexus.<aba>.<capítulo>.title} e
 * {@code guide.industrialnexus.<aba>.<capítulo>.<página>}, contadas a partir de 1 enquanto existirem;
 * o nome da aba é {@code gui.industrialnexus.guide.part.<aba>}.
 *
 * <p>Fica fora do pacote de cliente para a prova dos idiomas ler sem abrir o jogo.
 */
public final class GuideContents {
    /** Uma aba: a chave das traduções, a cor do fundo e os capítulos ({chave, item do ícone}). */
    public record Part(String key, int background, String[][] chapters) {}

    public static final Part[] PARTS = {
            new Part("welcome", 0xF0262626, new String[][]{
                    {"intro", "industrialnexus:guide_book"},
                    {"core", "industrialnexus:macerator"},
                    {"build", "industrialnexus:gear_wood"},
                    {"following", "industrialnexus:machine_frame"},
                    {"start", "minecraft:crafting_table"},
            }),
            new Part("energy", 0xF0302814, new String[][]{
                    {"units", "industrialnexus:cable_copper_insulated"},
                    {"conversion", "industrialnexus:kinetic_generator"},
                    {"old_units", "industrialnexus:batbox"},
                    {"generators", "industrialnexus:generator"},
                    {"solar", "industrialnexus:quantum_solar_panel"},
                    {"engines", "industrialnexus:stirling_engine"},
                    {"more_generators", "industrialnexus:biofuel_generator"},
                    {"heat_steam", "industrialnexus:steam_generator"},
                    {"kinetic", "industrialnexus:rotor_iron"},
                    {"machines", "industrialnexus:lv_transformer"},
                    {"multimeter", "industrialnexus:multimeter"},
            }),
            new Part("nuclear", 0xF01C2A1C, new String[][]{
                    {"reactor", "industrialnexus:nuclear_reactor"},
                    {"assembly", "industrialnexus:reactor_chamber"},
                    {"fuel", "industrialnexus:uranium_fuel_rod"},
                    {"power", "industrialnexus:quad_uranium_fuel_rod"},
                    {"heat", "minecraft:fire_charge"},
                    {"vents", "industrialnexus:heat_vent"},
                    {"exchangers", "industrialnexus:basic_heat_exchanger"},
                    {"storage", "industrialnexus:heat_storage"},
                    {"reflectors", "industrialnexus:neutron_reflector"},
                    {"plating", "industrialnexus:plating"},
                    {"first", "industrialnexus:dual_uranium_fuel_rod"},
                    {"fluid", "industrialnexus:reactor_vessel"},
                    {"safety", "industrialnexus:hazmat_helmet"},
                    {"depleted", "industrialnexus:depleted_uranium_fuel_rod"},
            }),
            new Part("core", 0xF02B2118, new String[][]{
                    {"intro", "minecraft:book"},
                    {"machines", "industrialnexus:macerator"},
                    {"advanced_machines", "industrialnexus:rotary_macerator"},
                    {"metallurgy", "industrialnexus:blast_furnace"},
                    {"upgrades", "industrialnexus:upgrade_overclocker"},
                    {"logistics", "industrialnexus:electric_pump"},
                    {"uu", "industrialnexus:replicator"},
                    {"crops", "industrialnexus:crop_stick"},
                    {"tools", "industrialnexus:nano_saber"},
                    {"utilities", "industrialnexus:tesla_coil"},
            }),
            new Part("build", 0xF0262B30, new String[][]{
                    {"intro", "industrialnexus:gear_wood"},
                    {"tools", "industrialnexus:wrench"},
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
            new Part("following", 0xF0202A22, new String[][]{
                    {"intro", "industrialnexus:machine_frame"},
                    {"latex", "industrialnexus:latex_processing_unit"},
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

    private GuideContents() {}
}
