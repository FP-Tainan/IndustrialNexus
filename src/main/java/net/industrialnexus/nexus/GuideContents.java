package net.industrialnexus.nexus;

import java.util.Arrays;
import java.util.List;

/**
 * O que o livro-guia mostra: as oito abas e, em cada uma, o mapa de capítulos.
 *
 * <p>Cada capítulo tem a casa no mapa (coluna e linha), os capítulos de que ele sai (as linhas do mapa), os
 * itens cujas receitas aparecem nas páginas e as estruturas desenhadas em 3D ({@link GuideStructures}).
 * O texto vem das traduções {@code guide.industrialnexus.<aba>.<capítulo>.title} e
 * {@code guide.industrialnexus.<aba>.<capítulo>.<página>}, contadas a partir de 1 enquanto existirem;
 * o nome da aba é {@code gui.industrialnexus.guide.part.<aba>}.
 *
 * <p>Fica fora do pacote de cliente para as provas lerem sem abrir o jogo.
 */
public final class GuideContents {
    /** Uma aba: a chave das traduções e os capítulos. */
    public record Part(String key, List<Chapter> chapters) {
        public Chapter chapter(String key) {
            for (Chapter chapter : this.chapters) if (chapter.key().equals(key)) return chapter;
            return null;
        }
    }

    /**
     * Um capítulo: chave, item do ícone, casa no mapa, capítulos de que sai, itens com receita e estruturas.
     * Ids sem domínio são do Industrial Nexus.
     */
    public record Chapter(String key, String icon, int column, int row, List<String> after, List<String> recipes, List<String> structures) {
        Chapter after(String... keys) {
            return new Chapter(this.key, this.icon, this.column, this.row, List.of(keys), this.recipes, this.structures);
        }

        Chapter recipes(String... ids) {
            return new Chapter(this.key, this.icon, this.column, this.row, this.after, Arrays.stream(ids).map(GuideContents::id).toList(), this.structures);
        }

        Chapter structures(String... keys) {
            return new Chapter(this.key, this.icon, this.column, this.row, this.after, this.recipes, List.of(keys));
        }
    }

    static String id(String id) {
        return id.contains(":") ? id : "industrialnexus:" + id;
    }

    private static Chapter c(String key, String icon, int column, int row) {
        return new Chapter(key, id(icon), column, row, List.of(), List.of(), List.of());
    }

    private static Part part(String key, Chapter... chapters) {
        return new Part(key, List.of(chapters));
    }

    public static final List<Part> PARTS = List.of(
            part("welcome",
                    c("intro", "guide_book", 0, 1).recipes("guide_book"),
                    c("core", "macerator", 2, 0).after("intro").recipes("macerator", "electric_furnace", "compressor", "extractor"),
                    c("build", "gear_wood", 2, 1).after("intro").recipes("gear_wood", "pump", "quarry"),
                    c("following", "machine_frame", 2, 2).after("intro").recipes("machine_frame"),
                    c("steel", "coke_brick", 2, 3).after("intro").recipes("coke_brick"),
                    c("start", "minecraft:crafting_table", 4, 1).after("core", "build", "following", "steel")
                            .recipes("generator", "batbox", "macerator", "cable_copper_insulated", "multimeter").structures("first_setup")),
            part("energy",
                    c("units", "cable_copper_insulated", 0, 1).recipes("cable_copper_insulated").structures("first_setup"),
                    c("generators", "generator", 2, 0).after("units").recipes("generator", "geo_generator", "batbox", "cesu", "mfe", "mfsu"),
                    c("conversion", "kinetic_generator", 2, 1).after("units")
                            .recipes("lv_transformer", "mv_transformer", "hv_transformer", "ev_transformer", "electric_heat_generator", "liquid_heat_exchanger"),
                    c("old_units", "batbox", 2, 2).after("units"),
                    c("solar", "quantum_solar_panel", 4, 0).after("generators")
                            .recipes("advanced_solar_panel", "hybrid_solar_panel", "ultimate_solar_panel", "quantum_solar_panel", "molecular_transformer"),
                    c("more_generators", "biofuel_generator", 4, 1).after("generators")
                            .recipes("pitiful_fuel_generator", "biofuel_generator", "bioreactor", "protein_generator"),
                    c("engines", "stirling_engine", 4, 2).after("old_units").recipes("redstone_engine", "stirling_engine", "combustion_engine"),
                    c("machines", "lv_transformer", 6, 0).after("solar").recipes("energy_field_provider", "energy_field_addon"),
                    c("heat_steam", "steam_generator", 6, 1).after("more_generators")
                            .recipes("steam_generator", "steam_turbine", "stirling_generator"),
                    c("kinetic", "rotor_iron", 6, 2).after("engines")
                            .recipes("wind_generator", "water_generator", "rotor_iron", "kinetic_generator", "manual_kinetic_generator", "electric_kinetic_generator", "stirling_kinetic_generator"),
                    c("multimeter", "multimeter", 8, 1).after("machines", "heat_steam", "kinetic").recipes("multimeter")),
            part("nuclear",
                    c("reactor", "nuclear_reactor", 0, 1).recipes("nuclear_reactor"),
                    c("assembly", "reactor_chamber", 2, 0).after("reactor").recipes("reactor_chamber", "nuclear_reactor").structures("reactor"),
                    c("fuel", "uranium_fuel_rod", 2, 1).after("reactor").recipes("solid_canner", "dual_uranium_fuel_rod", "quad_uranium_fuel_rod"),
                    c("safety", "hazmat_helmet", 2, 2).after("reactor").recipes("hazmat_helmet", "hazmat_chestplate", "hazmat_leggings", "rubber_boots", "iodine_tablet",
                            "reinforced_stone", "reinforced_glass", "reinforced_door"),
                    c("heat", "minecraft:fire_charge", 4, 0).after("assembly", "fuel"),
                    c("power", "quad_uranium_fuel_rod", 4, 1).after("fuel"),
                    c("reflectors", "neutron_reflector", 4, 2).after("fuel").recipes("neutron_reflector", "thick_neutron_reflector", "iridium_reflector"),
                    c("depleted", "depleted_uranium_fuel_rod", 4, 3).after("fuel"),
                    c("vents", "heat_vent", 6, 0).after("heat")
                            .recipes("heat_vent", "advanced_heat_vent", "reactor_heat_vent", "component_heat_vent", "overclocked_heat_vent"),
                    c("exchangers", "basic_heat_exchanger", 6, 1).after("heat")
                            .recipes("basic_heat_exchanger", "advanced_heat_exchanger", "component_heat_exchanger", "reactor_heat_exchanger"),
                    c("storage", "heat_storage", 6, 2).after("heat")
                            .recipes("heat_storage", "tri_heat_storage", "hex_heat_storage", "rsh_condensator", "lzh_condensator", "rci_rsh", "rci_lzh"),
                    c("plating", "plating", 8, 2).after("storage").recipes("plating", "heat_plating", "containment_plating"),
                    c("first", "dual_uranium_fuel_rod", 8, 0).after("vents").recipes("dual_uranium_fuel_rod", "heat_vent"),
                    c("fluid", "reactor_vessel", 10, 0).after("first")
                            .recipes("reactor_vessel", "reactor_access_hatch", "reactor_fluid_port", "reactor_redstone_port", "liquid_heat_exchanger")
                            .structures("fluid_reactor")),
            part("core",
                    c("intro", "minecraft:book", 0, 1),
                    c("tools", "nano_saber", 2, 0).after("intro").recipes("chainsaw", "nano_saber", "jetpack"),
                    c("machines", "macerator", 2, 1).after("intro")
                            .recipes("macerator", "electric_furnace", "compressor", "extractor", "recycler", "ore_washing_plant", "centrifuge", "metal_former",
                                    "canner", "block_cutter"),
                    c("crops", "crop_stick", 2, 2).after("intro").recipes("crop_stick", "cropnalyzer", "crop_harvester", "cropmatron"),
                    c("advanced_machines", "rotary_macerator", 4, 0).after("machines")
                            .recipes("rotary_macerator", "compacting_recycler", "vacuum_canner", "water_jet_cutter", "thermal_washer"),
                    c("metallurgy", "blast_furnace", 4, 1).after("machines").recipes("iron_furnace", "blast_furnace", "coke_kiln", "refractory_bricks"),
                    c("upgrades", "upgrade_overclocker", 4, 2).after("machines")
                            .recipes("upgrade_overclocker", "upgrade_transformer", "upgrade_energy_storage", "upgrade_ejector", "upgrade_pulling", "upgrade_redstone_inverter"),
                    c("uu", "replicator", 6, 0).after("advanced_machines").recipes("matter_generator", "scanner", "pattern_storage", "replicator", "crystal_memory"),
                    c("utilities", "tesla_coil", 6, 1).after("metallurgy").recipes("tesla_coil", "magnetizer", "terraformer", "chunk_loader", "advanced_miner", "batch_crafter", "personal_chest"),
                    c("logistics", "electric_pump", 6, 2).after("upgrades").recipes("electric_pump", "sorting_machine", "condenser", "solar_distiller", "electrolyzer")),
            part("build",
                    c("intro", "gear_wood", 0, 1).recipes("gear_wood", "gear_stone", "gear_iron", "gear_gold", "gear_diamond"),
                    c("tools", "wrench", 2, 0).after("intro").recipes("wrench", "marker_volume", "marker_path", "paintbrush", "list"),
                    c("factory", "pump", 2, 1).after("intro").recipes("pump", "mining_well", "flood_gate", "auto_workbench", "tank"),
                    c("quarry", "quarry", 4, 0).after("factory", "tools").recipes("quarry", "filler"),
                    c("pipes", "pipe_items_wood", 4, 1).after("factory")
                            .recipes("pipe_items_wood", "pipe_items_cobblestone", "pipe_items_stone", "pipe_items_gold"),
                    c("silicon", "laser", 6, 0).after("quarry").recipes("laser", "assembly_table", "advanced_crafting_table"),
                    c("fluid_pipes", "pipe_fluids_wood", 6, 1).after("pipes").recipes("pipe_sealant", "pipe_fluids_wood", "pipe_fluids_cobblestone", "pipe_fluids_stone"),
                    c("special_pipes", "pipe_items_lapis", 6, 2).after("pipes").recipes("pipe_items_lapis", "pipe_items_diamond", "filtered_buffer"),
                    c("builders", "architect_table", 8, 0).after("silicon").recipes("architect_table", "builder", "library", "replacer"),
                    c("oil", "oil_bucket", 8, 1).after("fluid_pipes").recipes("combustion_engine", "distiller", "heat_exchanger", "water_gelifier"),
                    c("gates", "gate", 8, 2).after("special_pipes", "silicon").recipes("gate")),
            part("following",
                    c("intro", "machine_frame", 0, 2).recipes("machine_frame"),
                    c("addons", "range_addon_0", 2, 0).after("intro").recipes("range_addon_0", "energy_field_addon", "adult_filter", "fortune_addon"),
                    c("latex", "latex_processing_unit", 2, 2).after("intro").recipes("tree_fluid_extractor", "latex_processing_unit", "plastic"),
                    c("tools", "infinity_drill", 2, 4).after("intro").recipes("infinity_drill", "meat_feeder", "straw"),
                    c("agriculture", "crop_recolector", 4, 0).after("latex")
                            .recipes("crop_sower", "crop_recolector", "crop_enrich_material_injector", "hydrator", "spores_recreator"),
                    c("animals", "animal_resource_harvester", 4, 1).after("latex")
                            .recipes("animal_resource_harvester", "animal_byproduct_recolector", "animal_independence_selector", "mob_slaughter_factory"),
                    c("mobs", "mob_relocator", 4, 2).after("latex")
                            .recipes("mob_relocator", "mob_duplicator", "mob_imprisonment_tool", "wither_builder", "villager_trade_exchanger"),
                    c("processing", "dye_mixer", 4, 3).after("latex")
                            .recipes("dye_mixer", "froster", "water_condensator", "material_stonework_factory", "oredictionary_converter", "fluid_crafter"),
                    c("storage", "black_hole_unit", 4, 4).after("latex").recipes("black_hole_unit", "black_hole_tank", "black_hole_controller", "item_splitter"),
                    c("magic", "enchantment_aplicator", 6, 2).after("mobs")
                            .recipes("enchantment_aplicator", "enchantment_extractor", "potion_enervator", "resourceful_furnace"),
                    c("ore", "ore_washer", 6, 3).after("processing").recipes("ore_washer", "ore_fermenter", "ore_sieve", "ore_processor"),
                    c("conveyors", "conveyor", 6, 4).after("storage").recipes("conveyor", "conveyor_extraction_upgrade", "conveyor_insertion_upgrade"),
                    c("world", "laser_base", 8, 3).after("ore").recipes("laser_base", "laser_drill", "block_destroyer", "fluid_pump")
                            .structures("laser_drill")),
            part("steel",
                    c("intro", "hammer", 0, 1).recipes("hammer"),
                    c("metals", "ingot_aluminum", 2, 0).after("intro")
                            .recipes("ingot_aluminum", "ingot_silver", "ingot_nickel", "dust_constantan", "ingot_constantan", "dust_electrum", "ingot_electrum",
                                    "aluminum_block_slab", "steel_block_slab"),
                    c("coke_oven", "coke_brick", 2, 1).after("intro").recipes("coke_brick").structures("coke_oven"),
                    c("hemp", "hemp_fiber", 2, 2).after("intro").recipes("hemp_fabric", "cushion"),
                    c("garden_cloche", "garden_cloche", 4, 3).after("hemp").recipes("garden_cloche", "light_bulb", "industrial_fertilizer"),
                    c("alloy_kiln", "kiln_brick", 4, 0).after("metals").recipes("kiln_brick").structures("alloy_kiln"),
                    c("blast_furnace", "blast_brick", 4, 1).after("coke_oven").recipes("blast_brick").structures("crude_blast_furnace"),
                    c("treated_wood", "treated_wood_horizontal", 4, 2).after("coke_oven")
                            .recipes("treated_wood_horizontal", "treated_wood_vertical", "treated_wood_packaged", "stick_treated", "treated_fence",
                                    "treated_fence_gate", "treated_scaffold", "treated_window", "treated_door", "treated_door_framed",
                                    "treated_trapdoor", "treated_trapdoor_framed"),
                    c("wires", "wire_copper", 6, 0).after("alloy_kiln")
                            .recipes("wire_copper", "wire_electrum", "wire_aluminum", "wire_steel", "wire_lead", "stick_iron", "stick_steel", "stick_aluminum"),
                    c("connectors", "wire_coil_copper", 8, 0).after("wires")
                            .recipes("wire_coil_copper", "wire_coil_copper_insulated", "wire_coil_electrum", "wire_coil_electrum_insulated",
                                    "wire_coil_steel", "wire_coil_rope", "wire_coil_structural_steel", "connector_lv", "relay_lv",
                                    "connector_mv", "relay_mv", "connector_hv", "relay_hv", "connector_structural"),
                    c("transformers", "transformer", 10, 0).after("connectors")
                            .recipes("transformer", "transformer_hv", "coil_lv", "coil_mv", "coil_hv", "current_transformer"),
                    c("turntable", "turntable", 14, 5).after("conveyors").recipes("turntable"),
                    c("sorter", "sorter", 14, 6).after("conveyors").recipes("sorter"),
                    c("fluid_sorter", "fluid_sorter", 16, 6).after("sorter").recipes("fluid_sorter"),
                    c("item_batcher", "item_batcher", 14, 7).after("conveyors").recipes("item_batcher"),
                    c("item_hatch", "item_hatch", 8, 7).after("storage_crates").recipes("item_hatch"),
                    c("charging_station", "charging_station", 10, 7).after("connectors").recipes("charging_station"),
                    c("electromagnet", "electromagnet", 12, 7).after("charging_station").recipes("electromagnet"),
                    c("siren", "siren", 14, 10).after("redstone_wiring").recipes("siren"),
                    c("engineered_lighting", "electric_lantern", 10, 8).after("connectors").recipes("lantern", "cagelamp", "electric_lantern", "floodlight"),
                    c("razor_wire", "razor_wire", 10, 9).after("connectors").recipes("razor_wire"),
                    c("tesla_coil", "large_tesla_coil", 12, 9).after("razor_wire").recipes("large_tesla_coil",
                            "armor_faraday_helmet", "armor_faraday_chestplate", "armor_faraday_leggings", "armor_faraday_boots", "fluorescent_tube"),
                    c("strip_curtain", "strip_curtain", 14, 9).after("conveyors").recipes("strip_curtain"),
                    c("chutes", "chute_iron", 14, 8).after("conveyors").recipes("chute_iron", "chute_steel", "chute_aluminum", "chute_copper", "chute_white"),
                    c("feedthrough", "connector_lv", 12, 6).after("transformers").structures("feedthrough"),
                    c("breakers", "breaker_switch", 10, 1).after("connectors").recipes("breaker_switch", "redstone_breaker"),
                    c("redstone_wiring", "connector_redstone", 12, 1).after("breakers")
                            .recipes("wire_coil_redstone", "connector_redstone", "connector_probe"),
                    c("redstone_logic", "redstone_timer", 14, 1).after("redstone_wiring").recipes("redstone_state_cell", "redstone_timer", "redstone_switchboard"),
                    c("logic_circuits", "logic_unit", 16, 4).after("redstone_logic").recipes("connector_bundled", "logic_unit", "circuit_table"),
                    c("machine_interface", "machine_interface", 18, 4).after("logic_circuits").recipes("machine_interface"),
                    c("radio_tower", "minecraft:lightning_rod", 20, 4).after("machine_interface").structures("radio_tower"),
                    c("storage_crates", "crate", 6, 4).after("treated_wood").recipes("crate", "reinforced_crate"),
                    c("catwalks", "steel_catwalk", 6, 5).after("treated_wood")
                            .recipes("treated_catwalk", "treated_catwalk_stairs", "steel_catwalk", "steel_catwalk_stairs", "aluminum_catwalk",
                                    "aluminum_catwalk_stairs"),
                    c("storage_shelf", "crate", 8, 5).after("catwalks").structures("shelf"),
                    c("toolbox", "toolbox", 8, 10).after("storage_crates").recipes("toolbox"),
                    c("storage_minecarts", "minecart_wooden_crate", 8, 6).after("storage_crates")
                            .recipes("minecart_wooden_crate", "minecart_reinforced_crate", "minecart_wooden_barrel", "minecart_metal_barrel"),
                    c("capacitors", "capacitor_lv", 12, 0).after("transformers").recipes("capacitor_lv", "capacitor_mv", "capacitor_hv"),
                    c("kinetic", "windmill", 10, 2).after("components")
                            .recipes("dynamo", "waterwheel_segment", "watermill", "windmill_blade", "windmill_sail", "windmill"),
                    c("heat", "thermoelectric_generator", 12, 2).after("kinetic").recipes("thermoelectric_generator", "furnace_heater"),
                    c("signs", "steel_sign", 10, 10).after("decoration").recipes("treated_wood_sign", "treated_wood_hanging_sign",
                            "steel_sign", "steel_hanging_sign", "aluminum_sign", "aluminum_hanging_sign"),
                    c("decoration", "steel_scaffolding", 8, 3).after("workbench")
                            .recipes("steel_fence", "steel_fence_gate", "aluminum_fence", "aluminum_fence_gate", "steel_scaffolding",
                                    "steel_scaffolding_grate", "steel_scaffolding_treated", "steel_scaffolding_slab", "steel_scaffolding_stairs",
                                    "metal_ladder", "metal_ladder_steel", "steel_window", "aluminum_window", "steel_door", "steel_trapdoor",
                                    "generator_block", "radiator_block", "resonanz_engineering", "warning_sign_attention",
                                    "warning_sign_electric", "screwdriver", "lantern", "cagelamp", "steel_slope", "aluminum_slope", "balloon"),
                    c("wallmounts", "steel_post", 12, 8).after("engineered_lighting")
                            .recipes("treated_post", "steel_post", "aluminum_post", "treated_wallmount", "steel_wallmount", "aluminum_wallmount"),
                    c("crusher", "dust_iron", 10, 3).after("decoration")
                            .recipes("steel_scaffolding", "light_engineering", "rs_engineering", "steel_fence").structures("crusher"),
                    c("storage", "sheetmetal_iron", 12, 3).after("crusher")
                            .recipes("sheetmetal_iron", "treated_fence").structures("sheetmetal_tank", "silo"),
                    c("conveyors", "conveyor_basic", 12, 4).after("crusher")
                            .recipes("conveyor_basic", "conveyor_redstone", "conveyor_dropper", "conveyor_vertical", "conveyor_splitter", "conveyor_extract").structures("conveyor_line"),
                    c("metal_press", "mold_plate", 14, 4).after("conveyors")
                            .recipes("mold_plate", "mold_gear", "mold_rod", "mold_wire", "mold_packing_4", "mold_packing_9", "mold_unpacking")
                            .structures("metal_press"),
                    c("sawmill", "sawblade", 14, 3).after("conveyors").recipes("sawblade", "sawdust", "fiberboard").structures("sawmill"),
                    c("lightning_rod", "coil_hv", 14, 0).after("capacitors").structures("lightning_rod"),
                    c("fluid_pipes", "fluid_pipe", 14, 2).after("storage").recipes("wooden_barrel", "metal_barrel", "fluid_pipe"),
                    c("gunpowder_barrels", "gunpowder_barrel", 16, 7).after("fluid_pipes").recipes("gunpowder_barrel"),
                    c("pipe_valve", "pipe_valve", 16, 5).after("fluid_pipes").recipes("pipe_valve"),
                    c("pressure_pump", "pressure_pump", 16, 0).after("fluid_pipes").recipes("pressure_pump", "fluid_placer"),
                    c("bottling_machine", "graphite_electrode", 18, 0).after("pressure_pump").recipes("ersatz_leather", "capacitor_hv")
                            .structures("bottling_machine"),
                    c("arc_furnace", "slag", 20, 0).after("bottling_machine").structures("arc_furnace"),
                    c("squeezer", "plant_oil_bucket", 16, 2).after("fluid_pipes").structures("squeezer"),
                    c("ethanol_fermenter", "ethanol_bucket", 16, 3).after("fluid_pipes").structures("ethanol_fermenter"),
                    c("refinery", "biodiesel_bucket", 18, 3).after("ethanol_fermenter").structures("refinery"),
                    c("mixer", "liquid_concrete_bucket", 16, 1).after("fluid_pipes").recipes("concrete", "concrete_slab").structures("mixer"),
                    c("clinker_brick", "clinker_brick", 2, 3).after("intro")
                            .recipes("clinker_brick", "clinker_brick_quoin", "clinker_brick_sill", "clinker_brick_stairs", "clinker_brick_wall"),
                    c("hempcrete", "hempcrete", 4, 4).after("hemp")
                            .recipes("hempcrete", "hempcrete_brick", "hempcrete_pillar", "hempcrete_chiseled", "hempcrete_brick_cracked",
                                    "hempcrete_stairs", "hempcrete_wall"),
                    c("concrete", "concrete_tile", 6, 6).after("blast_furnace")
                            .recipes("concrete", "concrete_tile", "concrete_brick", "concrete_pillar", "concrete_chiseled", "concrete_brick_cracked",
                                    "concrete_sheet", "concrete_quarter", "concrete_three_quarter", "concrete_leaded", "stick_netherite",
                                    "concrete_reinforced", "concrete_reinforced_tile", "slag_brick", "slag_glass", "grit_sand"),
                    c("diesel_generator", "generator_block", 20, 3).after("refinery").structures("diesel_generator"),
                    c("mining_drill", "mining_drill", 20, 2).after("refinery").recipes("mining_drill", "wooden_grip", "drillhead_iron", "drillhead_steel",
                            "toolupgrade_drill_waterproof", "toolupgrade_drill_lube", "toolupgrade_drill_damage", "toolupgrade_drill_fortune", "toolupgrade_drill_capacity"),
                    c("buzzsaw", "buzzsaw", 22, 2).after("mining_drill").recipes("buzzsaw", "sawblade", "rockcutter", "toolupgrade_buzzsaw_spareblades",
                            "toolupgrade_drill_lube", "toolupgrade_drill_capacity"),
                    c("revolver", "revolver", 22, 1).after("mining_drill").recipes("revolver", "gunpart_barrel", "gunpart_drum", "gunpart_hammer",
                            "speedloader", "toolupgrade_railgun_scope", "toolupgrade_revolver_bayonet", "toolupgrade_revolver_magazine",
                            "toolupgrade_revolver_electro"),
                    c("revolver_cartridges", "bullet_casull", 24, 1).after("revolver").recipes("empty_casing", "mold_bullet_casing", "empty_shell",
                            "bullet_casull", "bullet_armor_piercing", "bullet_buckshot", "bullet_silver", "bullet_he", "bullet_dragons_breath",
                            "bullet_potion", "bullet_flare", "bullet_firework", "bullet_homing", "bullet_wolfpack"),
                    c("turrets", "turret_gun", 26, 1).after("revolver_cartridges").recipes("turret_chem", "turret_gun"),
                    c("other_engineers", "minecraft:emerald", 16, 8).after("turntable"),
                    c("automaton_wolves", "robot_wolf", 12, 10).after("resonanz_observer").recipes("robot_wolf"),
                    c("railgun", "railgun", 24, 2).after("revolver").recipes("railgun", "wooden_grip", "toolupgrade_railgun_capacitors",
                            "toolupgrade_railgun_scope"),
                    c("chemthrower", "chemthrower", 26, 2).after("railgun").recipes("chemthrower", "toolupgrade_drill_capacity",
                            "toolupgrade_chemthrower_focus", "toolupgrade_chemthrower_multitank"),
                    c("skyhook", "skyhook", 28, 2).after("chemthrower").recipes("skyhook", "wooden_grip", "toolupgrade_skyhook_slope",
                            "toolupgrade_skyhook_insulation", "toolupgrade_skyhook_mace"),
                    c("shield", "shield", 30, 2).after("skyhook").recipes("shield", "toolupgrade_shield_flash", "toolupgrade_shield_shock",
                            "toolupgrade_shield_magnet"),
                    c("powerpack", "powerpack", 32, 2).after("shield").recipes("powerpack", "toolupgrade_powerpack_antenna",
                            "toolupgrade_powerpack_induction", "toolupgrade_powerpack_magnet", "toolupgrade_powerpack_tesla"),
                    c("jerrycan", "jerrycan", 22, 3).after("mining_drill").recipes("jerrycan"),
                    c("earmuffs", "earmuffs", 22, 4).after("diesel_generator").recipes("earmuffs"),
                    c("glider", "glider", 30, 3).after("skyhook").recipes("glider"),
                    c("raiders", "fusilier_spawn_egg", 28, 3).after("chemthrower"),
                    c("maintenance_kit", "maintenance_kit", 8, 8).after("workbench").recipes("maintenance_kit"),
                    c("banner_patterns", "bannerpattern_hammer", 8, 9).after("workbench").recipes("bannerpattern_hammer",
                            "bannerpattern_wirecutter", "bannerpattern_screwdriver", "bannerpattern_bevels", "bannerpattern_ornate",
                            "bannerpattern_treated_wood", "bannerpattern_windmill", "bannerpattern_warning", "bannerpattern_wolf"),
                    c("automated_workbench", "engineers_blueprint", 8, 4).after("workbench").structures("automated_workbench"),
                    c("assembler", "minecraft:crafter", 10, 4).after("automated_workbench").structures("assembler"),
                    c("mineral_deposits", "survey_tools", 10, 5).after("components").recipes("survey_tools", "sample_drill"),
                    c("resonanz_observer", "minecraft:calibrated_sculk_sensor", 10, 6).after("components").recipes("resonanz_engineering")
                            .structures("resonanz_observer"),
                    c("excavator", "minecraft:iron_pickaxe", 12, 5).after("mineral_deposits").structures("excavator_demo", "bucket_wheel", "excavator"),
                    c("steel", "ingot_steel", 6, 1).after("blast_furnace").recipes("plate_steel", "ingot_steel", "steel_block"),
                    c("improved_blast_furnace", "reinforced_blast_brick", 8, 1).after("steel").recipes("reinforced_blast_brick")
                            .structures("improved_blast_furnace"),
                    c("components", "component_iron", 8, 2).after("sheetmetal")
                            .recipes("component_iron", "component_steel", "light_engineering", "heavy_engineering", "rs_engineering",
                                    "basic_engineering", "insulating_glass_slab"),
                    c("workbench", "engineers_workbench", 6, 3).after("treated_wood")
                            .recipes("engineers_crafting_table", "engineers_workbench", "engineers_blueprint", "electron_tube", "circuit_board",
                                    "component_electronic", "component_electronic_adv", "blueprint_shelf"),
                    c("sheetmetal", "sheetmetal_steel", 6, 2).after("blast_furnace")
                            .recipes("sheetmetal_iron", "sheetmetal_steel", "sheetmetal_aluminum", "sheetmetal_iron_slab", "sheetmetal_white")),
            part("storage",
                    c("intro", "storage_terminal", 0, 1).recipes("disk_housing"),
                    c("materials", "signal_crystal", 2, 1).after("intro").recipes("quartz_charger", "crank", "circuit_press", "signal_crystal"),
                    c("controller", "network_controller", 2, 0).after("intro").recipes("network_controller", "data_cable"),
                    c("disks", "storage_disk_1k", 2, 2).after("intro")
                            .recipes("disk_bay", "storage_disk_1k", "storage_disk_4k", "storage_disk_16k", "storage_disk_64k", "storage_disk_256k"),
                    c("fluids", "fluid_disk_1k", 4, 3).after("disks")
                            .recipes("fluid_disk_1k", "fluid_disk_4k", "fluid_disk_16k", "fluid_disk_64k", "fluid_import_bus", "fluid_export_bus"),
                    c("terminal", "crafting_terminal", 4, 0).after("controller").recipes("storage_terminal", "crafting_terminal", "storage_monitor", "conversion_monitor"),
                    c("automation", "import_bus", 4, 2).after("disks").recipes("import_bus", "export_bus", "network_port"),
                    c("storage_bus", "storage_bus", 6, 2).after("automation").recipes("storage_bus"),
                    c("world", "placement_plane", 6, 3).after("automation").recipes("placement_plane", "breaking_plane", "level_emitter"),
                    c("processing", "pattern_provider", 8, 1).after("autocraft").recipes("pattern_provider", "network_interface"),
                    c("extras", "long_range_bridge", 8, 2).after("storage_bus").recipes("disk_io_port", "long_range_bridge", "linked_crystal"),
                    c("portable", "portable_disk_1k", 8, 0).after("wireless")
                            .recipes("disk_chest", "portable_disk_1k", "portable_disk_4k", "portable_disk_16k", "portable_disk_64k", "portable_disk_256k", "portable_fluid_disk_1k"),
                    c("view", "view_disk", 10, 0).after("portable").recipes("view_disk", "disk_workbench"),
                    c("channels", "dense_data_cable", 10, 1).after("processing").recipes("covered_data_cable", "dense_data_cable", "smart_data_cable", "dense_smart_data_cable"),
                    c("tunnels", "p2p_tunnel", 10, 2).after("extras").recipes("p2p_tunnel", "memory_card"),
                    c("spatial", "spatial_io_port", 10, 3).after("cards").recipes("spatial_io_port", "spatial_disk_2", "spatial_disk_8", "spatial_disk_16", "spatial_anchor"),
                    c("generation", "vibration_chamber", 12, 1).after("channels").recipes("vibration_chamber", "dense_energy_cell", "energy_acceptor", "matter_condenser", "toggle_link", "inverted_toggle_link"),
                    c("growth", "quartz_cluster", 14, 1).after("generation").recipes("budding_resonant_quartz", "growth_accelerator", "meteorite_compass"),
                    c("decor", "resonant_quartz_bricks", 12, 3).after("spatial").recipes("resonant_quartz_block", "signal_crystal_block", "meteoric_stone", "quartz_glass", "vibrant_quartz_glass", "quartz_fixture", "light_detector", "tiny_tnt", "meteoric_chest", "smooth_meteoric_chest", "meteoric_tank"),
                    c("cards", "capacity_card", 8, 3).after("world").recipes("redstone_card", "capacity_card", "inverter_card", "fuzzy_card", "memory_card"),
                    c("tools", "resonant_quartz_wrench", 2, 3).after("intro")
                            .recipes("resonant_quartz_cutting_knife", "nether_quartz_cutting_knife", "nether_quartz_pickaxe", "nether_quartz_wrench", "signal_crystal_pickaxe", "entropy_manipulator", "charged_staff", "matter_cannon", "color_applicator", "resonant_quartz_wrench", "resonant_quartz_pickaxe", "resonant_quartz_axe", "resonant_quartz_shovel", "resonant_quartz_hoe", "resonant_quartz_sword"),
                    c("power", "network_energy_cell", 4, 1).after("controller").recipes("network_energy_cell"),
                    c("wireless", "wireless_terminal", 6, 0).after("terminal").recipes("wireless_access_point", "wireless_terminal"),
                    c("autocraft", "pattern_assembler", 6, 1).after("terminal").recipes("blank_pattern", "pattern_assembler", "pattern_access_terminal", "crafting_unit", "crafting_coprocessor", "crafting_storage_1k", "crafting_monitor")));

    private GuideContents() {}
}
