package net.industrialnexus.storage.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.storage.AdvancedStorage;
import net.industrialnexus.storage.craft.PatternItem;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.disk.FluidDiskItem;
import net.industrialnexus.storage.item.WirelessTerminalItem;
import net.industrialnexus.storage.item.LinkedCrystalItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Supplier;

/** Itens do Armazenamento Avançado, na ordem em que aparecem na aba. */
public final class ASItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, AdvancedStorage.MODID);

    // ── blocos ────────────────────────────────────────────────────────────
    public static final RegistryObject<BlockItem> NETWORK_CONTROLLER = block("network_controller", ASBlocks.NETWORK_CONTROLLER);
    public static final RegistryObject<BlockItem> DATA_CABLE = block("data_cable", ASBlocks.DATA_CABLE);
    public static final RegistryObject<BlockItem> COVERED_CABLE = block("covered_data_cable", ASBlocks.COVERED_CABLE);
    public static final RegistryObject<BlockItem> DENSE_CABLE = block("dense_data_cable", ASBlocks.DENSE_CABLE);
    public static final RegistryObject<BlockItem> DISK_BAY = block("disk_bay", ASBlocks.DISK_BAY);
    public static final RegistryObject<BlockItem> STORAGE_TERMINAL = block("storage_terminal", ASBlocks.STORAGE_TERMINAL);
    public static final RegistryObject<BlockItem> CRAFTING_TERMINAL = block("crafting_terminal", ASBlocks.CRAFTING_TERMINAL);
    public static final RegistryObject<BlockItem> NETWORK_PORT = block("network_port", ASBlocks.NETWORK_PORT);
    public static final RegistryObject<BlockItem> ASSEMBLER = block("pattern_assembler", ASBlocks.ASSEMBLER);
    public static final RegistryObject<BlockItem> WIRELESS_ACCESS_POINT = block("wireless_access_point", ASBlocks.WIRELESS_ACCESS_POINT);
    public static final RegistryObject<BlockItem> IMPORT_BUS = block("import_bus", ASBlocks.IMPORT_BUS);
    public static final RegistryObject<BlockItem> EXPORT_BUS = block("export_bus", ASBlocks.EXPORT_BUS);

    public static final RegistryObject<BlockItem> STORAGE_BUS = block("storage_bus", ASBlocks.STORAGE_BUS);
    public static final RegistryObject<BlockItem> P2P_TUNNEL = block("p2p_tunnel", ASBlocks.P2P_TUNNEL);

    public static final RegistryObject<BlockItem> LEVEL_EMITTER = block("level_emitter", ASBlocks.LEVEL_EMITTER);
    public static final RegistryObject<BlockItem> FLUID_IMPORT_BUS = block("fluid_import_bus", ASBlocks.FLUID_IMPORT_BUS);
    public static final RegistryObject<BlockItem> FLUID_EXPORT_BUS = block("fluid_export_bus", ASBlocks.FLUID_EXPORT_BUS);
    public static final RegistryObject<BlockItem> PLACEMENT_PLANE = block("placement_plane", ASBlocks.PLACEMENT_PLANE);
    public static final RegistryObject<BlockItem> BREAKING_PLANE = block("breaking_plane", ASBlocks.BREAKING_PLANE);
    public static final RegistryObject<BlockItem> ENERGY_CELL = block("network_energy_cell", ASBlocks.ENERGY_CELL);

    public static final RegistryObject<BlockItem> PATTERN_PROVIDER = block("pattern_provider", ASBlocks.PATTERN_PROVIDER);
    public static final RegistryObject<BlockItem> NETWORK_INTERFACE = block("network_interface", ASBlocks.NETWORK_INTERFACE);
    public static final RegistryObject<BlockItem> DISK_PORT = block("disk_io_port", ASBlocks.DISK_PORT);
    public static final RegistryObject<BlockItem> LONG_RANGE_BRIDGE = block("long_range_bridge", ASBlocks.LONG_RANGE_BRIDGE);
    public static final RegistryObject<BlockItem> SPATIAL_PORT = block("spatial_io_port", ASBlocks.SPATIAL_PORT);
    public static final RegistryObject<BlockItem> BUDDING_QUARTZ = block("budding_resonant_quartz", ASBlocks.BUDDING_QUARTZ);
    public static final RegistryObject<BlockItem> SMALL_QUARTZ_BUD = block("small_quartz_bud", ASBlocks.SMALL_QUARTZ_BUD);
    public static final RegistryObject<BlockItem> MEDIUM_QUARTZ_BUD = block("medium_quartz_bud", ASBlocks.MEDIUM_QUARTZ_BUD);
    public static final RegistryObject<BlockItem> LARGE_QUARTZ_BUD = block("large_quartz_bud", ASBlocks.LARGE_QUARTZ_BUD);
    public static final RegistryObject<BlockItem> QUARTZ_CLUSTER = block("quartz_cluster", ASBlocks.QUARTZ_CLUSTER);
    public static final RegistryObject<BlockItem> GROWTH_ACCELERATOR = block("growth_accelerator", ASBlocks.GROWTH_ACCELERATOR);
    /** Esquenta ou esfria blocos, com carga. */
    public static final RegistryObject<net.industrialnexus.storage.item.EntropyManipulatorItem> ENTROPY_MANIPULATOR = ITEMS.register("entropy_manipulator",
            () -> new net.industrialnexus.storage.item.EntropyManipulatorItem(new Item.Properties().setId(ITEMS.key("entropy_manipulator"))));
    /** Cortam blocos de quartzo de volta em cristais. */
    public static final RegistryObject<net.industrialnexus.storage.item.CuttingKnifeItem> RESONANT_CUTTING_KNIFE = ITEMS.register("resonant_quartz_cutting_knife",
            () -> new net.industrialnexus.storage.item.CuttingKnifeItem(new Item.Properties().setId(ITEMS.key("resonant_quartz_cutting_knife"))));
    public static final RegistryObject<net.industrialnexus.storage.item.CuttingKnifeItem> NETHER_CUTTING_KNIFE = ITEMS.register("nether_quartz_cutting_knife",
            () -> new net.industrialnexus.storage.item.CuttingKnifeItem(new Item.Properties().setId(ITEMS.key("nether_quartz_cutting_knife"))));
    /** Diz onde caiu o meteorito mais perto. */
    public static final RegistryObject<net.industrialnexus.storage.item.MeteoriteCompassItem> METEORITE_COMPASS = ITEMS.register("meteorite_compass",
            () -> new net.industrialnexus.storage.item.MeteoriteCompassItem(new Item.Properties().setId(ITEMS.key("meteorite_compass")).stacksTo(1)));
    /** Dispara Esferas de Matéria em linha reta. */
    public static final RegistryObject<net.industrialnexus.storage.item.MatterCannonItem> MATTER_CANNON = ITEMS.register("matter_cannon",
            () -> new net.industrialnexus.storage.item.MatterCannonItem(new Item.Properties().setId(ITEMS.key("matter_cannon"))));
    /** Pinta cabos de dados com carga, sem corante. */
    public static final RegistryObject<net.industrialnexus.storage.item.ColorApplicatorItem> COLOR_APPLICATOR = ITEMS.register("color_applicator",
            () -> new net.industrialnexus.storage.item.ColorApplicatorItem(new Item.Properties().setId(ITEMS.key("color_applicator"))));
    /** Arma de mão que bate forte enquanto tem carga. */
    public static final RegistryObject<net.industrialnexus.storage.item.ChargedStaffItem> CHARGED_STAFF = ITEMS.register("charged_staff",
            () -> new net.industrialnexus.storage.item.ChargedStaffItem(new Item.Properties().setId(ITEMS.key("charged_staff"))));
    public static final RegistryObject<BlockItem> SMART_CABLE = block("smart_data_cable", ASBlocks.SMART_CABLE);
    public static final RegistryObject<BlockItem> DENSE_SMART_CABLE = block("dense_smart_data_cable", ASBlocks.DENSE_SMART_CABLE);
    public static final RegistryObject<BlockItem> CRAFTING_COPROCESSOR = block("crafting_coprocessor", ASBlocks.CRAFTING_COPROCESSOR);
    public static final RegistryObject<BlockItem> SPATIAL_ANCHOR = block("spatial_anchor", ASBlocks.SPATIAL_ANCHOR);
    public static final RegistryObject<BlockItem> STORAGE_MONITOR = block("storage_monitor", ASBlocks.STORAGE_MONITOR);
    public static final RegistryObject<BlockItem> DISK_CHEST = block("disk_chest", ASBlocks.DISK_CHEST);
    public static final RegistryObject<BlockItem> TOGGLE_LINK = block("toggle_link", ASBlocks.TOGGLE_LINK);
    public static final RegistryObject<BlockItem> INVERTED_TOGGLE_LINK = block("inverted_toggle_link", ASBlocks.INVERTED_TOGGLE_LINK);
    public static final RegistryObject<BlockItem> DENSE_ENERGY_CELL = block("dense_energy_cell", ASBlocks.DENSE_ENERGY_CELL);
    public static final RegistryObject<BlockItem> CREATIVE_ENERGY_CELL = block("creative_energy_cell", ASBlocks.CREATIVE_ENERGY_CELL);
    public static final RegistryObject<BlockItem> ENERGY_ACCEPTOR = block("energy_acceptor", ASBlocks.ENERGY_ACCEPTOR);
    public static final RegistryObject<BlockItem> QUARTZ_GLASS = block("quartz_glass", ASBlocks.QUARTZ_GLASS);
    public static final RegistryObject<BlockItem> VIBRANT_QUARTZ_GLASS = block("vibrant_quartz_glass", ASBlocks.VIBRANT_QUARTZ_GLASS);
    public static final RegistryObject<BlockItem> QUARTZ_FIXTURE = block("quartz_fixture", ASBlocks.QUARTZ_FIXTURE);
    public static final RegistryObject<BlockItem> SPATIAL_PYLON = block("spatial_pylon", ASBlocks.SPATIAL_PYLON);
    public static final RegistryObject<BlockItem> PATTERN_ACCESS = block("pattern_access_terminal", ASBlocks.PATTERN_ACCESS);
    public static final RegistryObject<BlockItem> CRAFTING_UNIT = block("crafting_unit", ASBlocks.CRAFTING_UNIT);
    public static final RegistryObject<BlockItem> CRAFTING_MONITOR = block("crafting_monitor", ASBlocks.CRAFTING_MONITOR);
    public static final List<RegistryObject<BlockItem>> CRAFTING_STORAGES = ASBlocks.CRAFTING_STORAGES.stream()
            .map(storage -> block(storage.getId().getPath(), storage)).toList();
    public static final RegistryObject<BlockItem> CRANK = block("crank", ASBlocks.CRANK);
    public static final RegistryObject<BlockItem> METEORIC_CHEST = block("meteoric_chest", ASBlocks.METEORIC_CHEST);
    public static final RegistryObject<BlockItem> SMOOTH_METEORIC_CHEST = block("smooth_meteoric_chest", ASBlocks.SMOOTH_METEORIC_CHEST);
    public static final RegistryObject<BlockItem> METEORIC_TANK = block("meteoric_tank", ASBlocks.METEORIC_TANK);
    public static final RegistryObject<BlockItem> CONVERSION_MONITOR = block("conversion_monitor", ASBlocks.CONVERSION_MONITOR);
    public static final RegistryObject<BlockItem> LIGHT_DETECTOR = block("light_detector", ASBlocks.LIGHT_DETECTOR);
    public static final RegistryObject<BlockItem> TINY_TNT = block("tiny_tnt", ASBlocks.TINY_TNT);
    public static final RegistryObject<BlockItem> VIBRATION_CHAMBER = block("vibration_chamber", ASBlocks.VIBRATION_CHAMBER);
    public static final RegistryObject<BlockItem> MATTER_CONDENSER = block("matter_condenser", ASBlocks.MATTER_CONDENSER);
    /** O que o Condensador de Matéria solta a cada 256 itens destruídos. */
    public static final RegistryObject<Item> MATTER_BALL = simple("matter_ball");
    /** Os pós do macerador: quartzo ressonante e pedra meteórica moídos. */
    public static final RegistryObject<Item> RESONANT_QUARTZ_DUST = simple("resonant_quartz_dust");
    public static final RegistryObject<Item> METEORIC_DUST = simple("meteoric_dust");
    /** O que o Condensador de Matéria solta a cada 256.000 itens destruídos. */
    public static final RegistryObject<Item> SINGULARITY = simple("singularity");
    public static final RegistryObject<BlockItem> RESONANT_QUARTZ_BLOCK = block("resonant_quartz_block", ASBlocks.RESONANT_QUARTZ_BLOCK);
    public static final RegistryObject<BlockItem> CUT_RESONANT_QUARTZ = block("cut_resonant_quartz", ASBlocks.CUT_RESONANT_QUARTZ);
    public static final RegistryObject<BlockItem> SMOOTH_RESONANT_QUARTZ = block("smooth_resonant_quartz", ASBlocks.SMOOTH_RESONANT_QUARTZ);
    public static final RegistryObject<BlockItem> RESONANT_QUARTZ_BRICKS = block("resonant_quartz_bricks", ASBlocks.RESONANT_QUARTZ_BRICKS);
    public static final RegistryObject<BlockItem> CHISELED_RESONANT_QUARTZ = block("chiseled_resonant_quartz", ASBlocks.CHISELED_RESONANT_QUARTZ);
    public static final RegistryObject<BlockItem> RESONANT_QUARTZ_PILLAR = block("resonant_quartz_pillar", ASBlocks.RESONANT_QUARTZ_PILLAR);
    public static final RegistryObject<BlockItem> SIGNAL_CRYSTAL_BLOCK = block("signal_crystal_block", ASBlocks.SIGNAL_CRYSTAL_BLOCK);
    public static final RegistryObject<BlockItem> METEORIC_STONE = block("meteoric_stone", ASBlocks.METEORIC_STONE);
    public static final RegistryObject<BlockItem> SMOOTH_METEORIC_STONE = block("smooth_meteoric_stone", ASBlocks.SMOOTH_METEORIC_STONE);
    public static final RegistryObject<BlockItem> METEORIC_STONE_BRICKS = block("meteoric_stone_bricks", ASBlocks.METEORIC_STONE_BRICKS);
    public static final RegistryObject<BlockItem> SMALL_METEORIC_STONE_BRICKS = block("small_meteoric_stone_bricks", ASBlocks.SMALL_METEORIC_STONE_BRICKS);
    public static final RegistryObject<BlockItem> RESONANT_QUARTZ_ORE = block("resonant_quartz_ore", ASBlocks.RESONANT_QUARTZ_ORE);
    public static final RegistryObject<BlockItem> DEEPSLATE_RESONANT_QUARTZ_ORE = block("deepslate_resonant_quartz_ore", ASBlocks.DEEPSLATE_RESONANT_QUARTZ_ORE);
    public static final RegistryObject<BlockItem> DISK_WORKBENCH = block("disk_workbench", ASBlocks.DISK_WORKBENCH);
    public static final RegistryObject<BlockItem> QUARTZ_CHARGER = block("quartz_charger", ASBlocks.QUARTZ_CHARGER);
    public static final RegistryObject<BlockItem> CIRCUIT_PRESS = block("circuit_press", ASBlocks.CIRCUIT_PRESS);

    // ── materiais ─────────────────────────────────────────────────────────
    /** O que o minério solta. */
    public static final RegistryObject<Item> RESONANT_QUARTZ = simple("resonant_quartz");
    /** O quartzo depois do carregador. */
    public static final RegistryObject<Item> CHARGED_RESONANT_QUARTZ = simple("charged_resonant_quartz");
    /** Quartzo carregado, redstone e quartzo do Nether: o material dos cabos e dos processadores. */
    public static final RegistryObject<Item> SIGNAL_CRYSTAL = simple("signal_crystal");
    /** O processador dos aparelhos maiores, feito na prensa a partir do comum. */
    public static final RegistryObject<Item> ADVANCED_PROCESSOR = simple("advanced_processor");

    // ── peças ─────────────────────────────────────────────────────────────
    /** O miolo de todo aparelho da rede. */
    public static final RegistryObject<Item> DATA_PROCESSOR = simple("data_processor");
    /** A caixa vazia de um disco. */
    public static final RegistryObject<Item> DISK_HOUSING = simple("disk_housing");

    /** Um padrão ainda sem receita; o Terminal de Fabricação grava nele. */
    public static final RegistryObject<Item> BLANK_PATTERN = simple("blank_pattern");
    /** Um padrão com uma receita de bancada, para os montadores. */
    public static final RegistryObject<PatternItem> CRAFTING_PATTERN = ITEMS.register("crafting_pattern",
            () -> new PatternItem(new Item.Properties().setId(ITEMS.key("crafting_pattern")).stacksTo(1)));
    /** O terminal de bolso, vinculado a um ponto de acesso. */
    public static final RegistryObject<WirelessTerminalItem> WIRELESS_TERMINAL = ITEMS.register("wireless_terminal",
            () -> new WirelessTerminalItem(new Item.Properties().setId(ITEMS.key("wireless_terminal")).stacksTo(1)));

    /** O par que liga duas Pontes de Longa Distância. */
    public static final RegistryObject<LinkedCrystalItem> LINKED_CRYSTAL = ITEMS.register("linked_crystal",
            () -> new LinkedCrystalItem(new Item.Properties().setId(ITEMS.key("linked_crystal")).stacksTo(2)));

    // ── cartões de melhoria dos barramentos ───────────────────────────────
    public static final RegistryObject<Item> REDSTONE_CARD = card("redstone_card", net.industrialnexus.machines.item.AddonItem.Type.REDSTONE_CONTROL);
    public static final RegistryObject<Item> CAPACITY_CARD = card("capacity_card", net.industrialnexus.machines.item.AddonItem.Type.FILTER_CAPACITY);
    public static final RegistryObject<Item> INVERTER_CARD = card("inverter_card", net.industrialnexus.machines.item.AddonItem.Type.FILTER_INVERTER);
    public static final RegistryObject<Item> FUZZY_CARD = card("fuzzy_card", net.industrialnexus.machines.item.AddonItem.Type.FUZZY_MATCH);

    private static RegistryObject<Item> card(String name, net.industrialnexus.machines.item.AddonItem.Type type) {
        return ITEMS.register(name, () -> new net.industrialnexus.machines.item.AddonItem(new Item.Properties().setId(ITEMS.key(name)), type, 1));
    }

    /** Copia o filtro de um barramento e cola em outro. */
    public static final RegistryObject<net.industrialnexus.storage.item.MemoryCardItem> MEMORY_CARD = ITEMS.register("memory_card",
            () -> new net.industrialnexus.storage.item.MemoryCardItem(new Item.Properties().setId(ITEMS.key("memory_card")).stacksTo(1)));

    // ── ferramentas de quartzo ────────────────────────────────────────────
    public static final net.minecraft.tags.TagKey<Item> QUARTZ_TOOL_MATERIALS = net.minecraft.tags.TagKey.create(Registries.ITEM,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(AdvancedStorage.MODID, "resonant_quartz_tool_materials"));
    /** Nível de ferro, 250 usos, velocidade 6, +2 de dano, encantabilidade 14, reparo com Quartzo Ressonante. */
    public static final net.minecraft.world.item.ToolMaterial QUARTZ = new net.minecraft.world.item.ToolMaterial(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_IRON_TOOL, 250, 6.0F, 2.0F, 14, QUARTZ_TOOL_MATERIALS);
    public static final RegistryObject<Item> QUARTZ_SWORD = tool("resonant_quartz_sword", properties -> properties.sword(QUARTZ, 3.0F, -2.4F));
    public static final RegistryObject<Item> QUARTZ_PICKAXE = tool("resonant_quartz_pickaxe", properties -> properties.pickaxe(QUARTZ, 1.0F, -2.8F));
    public static final RegistryObject<Item> QUARTZ_AXE = tool("resonant_quartz_axe", properties -> properties.axe(QUARTZ, 6.0F, -3.1F));
    public static final RegistryObject<Item> QUARTZ_SHOVEL = tool("resonant_quartz_shovel", properties -> properties.shovel(QUARTZ, 1.5F, -3.0F));
    public static final RegistryObject<Item> QUARTZ_HOE = tool("resonant_quartz_hoe", properties -> properties.hoe(QUARTZ, -2.0F, -1.0F));
    public static final RegistryObject<net.industrialnexus.storage.item.QuartzWrenchItem> QUARTZ_WRENCH = ITEMS.register("resonant_quartz_wrench",
            () -> new net.industrialnexus.storage.item.QuartzWrenchItem(new Item.Properties().setId(ITEMS.key("resonant_quartz_wrench")).stacksTo(1)));

    // ── as mesmas ferramentas, de quartzo do Nether ───────────────────────
    public static final net.minecraft.tags.TagKey<Item> NETHER_QUARTZ_TOOL_MATERIALS = net.minecraft.tags.TagKey.create(Registries.ITEM,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(AdvancedStorage.MODID, "nether_quartz_tool_materials"));
    public static final net.minecraft.world.item.ToolMaterial NETHER_QUARTZ = new net.minecraft.world.item.ToolMaterial(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_IRON_TOOL, 250, 6.0F, 2.0F, 14, NETHER_QUARTZ_TOOL_MATERIALS);
    public static final RegistryObject<Item> NETHER_QUARTZ_SWORD = tool("nether_quartz_sword", properties -> properties.sword(NETHER_QUARTZ, 3.0F, -2.4F));
    public static final RegistryObject<Item> NETHER_QUARTZ_PICKAXE = tool("nether_quartz_pickaxe", properties -> properties.pickaxe(NETHER_QUARTZ, 1.0F, -2.8F));
    public static final RegistryObject<Item> NETHER_QUARTZ_AXE = tool("nether_quartz_axe", properties -> properties.axe(NETHER_QUARTZ, 6.0F, -3.1F));
    public static final RegistryObject<Item> NETHER_QUARTZ_SHOVEL = tool("nether_quartz_shovel", properties -> properties.shovel(NETHER_QUARTZ, 1.5F, -3.0F));
    public static final RegistryObject<Item> NETHER_QUARTZ_HOE = tool("nether_quartz_hoe", properties -> properties.hoe(NETHER_QUARTZ, -2.0F, -1.0F));
    public static final RegistryObject<net.industrialnexus.storage.item.QuartzWrenchItem> NETHER_QUARTZ_WRENCH = ITEMS.register("nether_quartz_wrench",
            () -> new net.industrialnexus.storage.item.QuartzWrenchItem(new Item.Properties().setId(ITEMS.key("nether_quartz_wrench")).stacksTo(1)));

    // ── ferramentas de cristal de sinal: um degrau acima ──────────────────
    public static final net.minecraft.tags.TagKey<Item> SIGNAL_TOOL_MATERIALS = net.minecraft.tags.TagKey.create(Registries.ITEM,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(AdvancedStorage.MODID, "signal_crystal_tool_materials"));
    /** Nível de diamante, 750 usos, velocidade 7, +2,5 de dano, encantabilidade 14, reparo com Cristal de Sinal. */
    public static final net.minecraft.world.item.ToolMaterial SIGNAL = new net.minecraft.world.item.ToolMaterial(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 750, 7.0F, 2.5F, 14, SIGNAL_TOOL_MATERIALS);
    public static final RegistryObject<Item> SIGNAL_SWORD = tool("signal_crystal_sword", properties -> properties.sword(SIGNAL, 3.0F, -2.4F));
    public static final RegistryObject<Item> SIGNAL_PICKAXE = tool("signal_crystal_pickaxe", properties -> properties.pickaxe(SIGNAL, 1.0F, -2.8F));
    public static final RegistryObject<Item> SIGNAL_AXE = tool("signal_crystal_axe", properties -> properties.axe(SIGNAL, 5.5F, -3.0F));
    public static final RegistryObject<Item> SIGNAL_SHOVEL = tool("signal_crystal_shovel", properties -> properties.shovel(SIGNAL, 1.5F, -3.0F));
    public static final RegistryObject<Item> SIGNAL_HOE = tool("signal_crystal_hoe", properties -> properties.hoe(SIGNAL, -2.5F, -0.5F));

    private static RegistryObject<Item> tool(String name, java.util.function.UnaryOperator<Item.Properties> shape) {
        return ITEMS.register(name, () -> new Item(shape.apply(new Item.Properties().setId(ITEMS.key(name)))));
    }

    // ── discos ────────────────────────────────────────────────────────────
    public static final RegistryObject<DiskItem> STORAGE_DISK_1K = disk(1);
    public static final RegistryObject<DiskItem> STORAGE_DISK_4K = disk(4);
    public static final RegistryObject<DiskItem> STORAGE_DISK_16K = disk(16);
    public static final RegistryObject<DiskItem> STORAGE_DISK_64K = disk(64);
    public static final RegistryObject<DiskItem> STORAGE_DISK_256K = disk(256);

    /** O filtro de visão de um terminal. */
    public static final RegistryObject<net.industrialnexus.storage.item.ViewDiskItem> VIEW_DISK = ITEMS.register("view_disk",
            () -> new net.industrialnexus.storage.item.ViewDiskItem(new Item.Properties().setId(ITEMS.key("view_disk")).stacksTo(1)));

    // ── discos portáteis ──────────────────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.storage.item.PortableDiskItem> PORTABLE_DISK_1K = portable(1);
    public static final RegistryObject<net.industrialnexus.storage.item.PortableDiskItem> PORTABLE_DISK_4K = portable(4);
    public static final RegistryObject<net.industrialnexus.storage.item.PortableDiskItem> PORTABLE_DISK_16K = portable(16);
    public static final RegistryObject<net.industrialnexus.storage.item.PortableDiskItem> PORTABLE_DISK_64K = portable(64);
    public static final RegistryObject<net.industrialnexus.storage.item.PortableDiskItem> PORTABLE_DISK_256K = portable(256);

    private static RegistryObject<net.industrialnexus.storage.item.PortableDiskItem> portable(int kilo) {
        String name = "portable_disk_" + kilo + "k";
        return ITEMS.register(name, () -> new net.industrialnexus.storage.item.PortableDiskItem(new Item.Properties().setId(ITEMS.key(name)).stacksTo(1), kilo));
    }

    // ── discos espaciais ──────────────────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.storage.spatial.SpatialDiskItem> SPATIAL_DISK_2 = spatial(2);
    public static final RegistryObject<net.industrialnexus.storage.spatial.SpatialDiskItem> SPATIAL_DISK_8 = spatial(8);
    public static final RegistryObject<net.industrialnexus.storage.spatial.SpatialDiskItem> SPATIAL_DISK_16 = spatial(16);

    private static RegistryObject<net.industrialnexus.storage.spatial.SpatialDiskItem> spatial(int size) {
        String name = "spatial_disk_" + size;
        return ITEMS.register(name, () -> new net.industrialnexus.storage.spatial.SpatialDiskItem(new Item.Properties().setId(ITEMS.key(name)).stacksTo(1), size));
    }

    // ── discos de fluidos ─────────────────────────────────────────────────
    public static final RegistryObject<FluidDiskItem> FLUID_DISK_1K = fluidDisk(1);
    public static final RegistryObject<FluidDiskItem> FLUID_DISK_4K = fluidDisk(4);
    public static final RegistryObject<FluidDiskItem> FLUID_DISK_16K = fluidDisk(16);
    public static final RegistryObject<FluidDiskItem> FLUID_DISK_64K = fluidDisk(64);
    public static final RegistryObject<FluidDiskItem> FLUID_DISK_256K = fluidDisk(256);
    /** Os discos de fluidos que trocam com tanques direto da mão. */
    public static final List<RegistryObject<net.industrialnexus.storage.disk.PortableFluidDiskItem>> PORTABLE_FLUID_DISKS = java.util.stream.IntStream.of(1, 4, 16, 64, 256)
            .mapToObj(kilo -> ITEMS.register("portable_fluid_disk_" + kilo + "k", () -> new net.industrialnexus.storage.disk.PortableFluidDiskItem(
                    new Item.Properties().setId(ITEMS.key("portable_fluid_disk_" + kilo + "k")).stacksTo(1), kilo))).toList();

    private static RegistryObject<FluidDiskItem> fluidDisk(int kilo) {
        String name = "fluid_disk_" + kilo + "k";
        return ITEMS.register(name, () -> new FluidDiskItem(new Item.Properties().setId(ITEMS.key(name)).stacksTo(1), kilo));
    }

    /** Os cinco discos, do menor para o maior. */
    public static List<RegistryObject<DiskItem>> disks() {
        return List.of(STORAGE_DISK_1K, STORAGE_DISK_4K, STORAGE_DISK_16K, STORAGE_DISK_64K, STORAGE_DISK_256K);
    }

    private ASItems() {}

    private static RegistryObject<DiskItem> disk(int kilo) {
        String name = "storage_disk_" + kilo + "k";
        return ITEMS.register(name, () -> new DiskItem(new Item.Properties().setId(ITEMS.key(name)).stacksTo(1), kilo));
    }

    private static RegistryObject<Item> simple(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().setId(ITEMS.key(name))));
    }

    static {
        ASBlocks.SHAPES.forEach((name, shape) -> block(name, shape));
    }

    private static RegistryObject<BlockItem> block(String name, Supplier<? extends Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties().setId(ITEMS.key(name)).useBlockDescriptionPrefix()));
    }
}
