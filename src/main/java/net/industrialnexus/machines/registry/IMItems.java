package net.industrialnexus.machines.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.conveyor.ConveyorUpgradeType;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.item.ArtificialDyeItem;
import net.industrialnexus.machines.item.BlackHoleStorageItem;
import net.industrialnexus.machines.item.ConveyorUpgradeItem;
import net.industrialnexus.machines.item.EnergyFieldAddonItem;
import net.industrialnexus.machines.item.FertilizerItem;
import net.industrialnexus.machines.item.GuideBookItem;
import net.industrialnexus.machines.item.InfinityDrillItem;
import net.industrialnexus.machines.item.MeatFeederItem;
import net.industrialnexus.machines.registry.IMEntities;
import net.industrialnexus.machines.item.StrawItem;
import net.industrialnexus.machines.item.TransferAddonItem;
import net.industrialnexus.machines.item.LaserLensItem;
import net.industrialnexus.machines.item.MobImprisonmentToolItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Itens do Industrial Machines (os fluidos põem os baldes aqui também). */
public final class IMItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, IndustrialMachines.MODID);

    // ── materiais ─────────────────────────────────────────────────────────
    public static final RegistryObject<Item> PLASTIC = simple("plastic");
    public static final RegistryObject<Item> DRYRUBBER = simple("dryrubber");
    public static final RegistryObject<Item> TINYDRYRUBBER = simple("tinydryrubber");
    public static final RegistryObject<Item> PINK_SLIME = simple("pink_slime");
    /** Ovo do slime rosa, para pegar o mob no criativo. */
    public static final RegistryObject<Item> PINK_SLIME_SPAWN_EGG = ITEMS.register("pink_slime_spawn_egg",
            () -> new SpawnEggItem(new Item.Properties().setId(ITEMS.key("pink_slime_spawn_egg")).spawnEgg(IMEntities.PINK_SLIME.get())));
    public static final RegistryObject<Item> PINK_SLIME_INGOT = simple("pink_slime_ingot");
    public static final RegistryObject<Item> FERTILIZER = ITEMS.register("growth_fertilizer",
            () -> new FertilizerItem(new Item.Properties().setId(ITEMS.key("growth_fertilizer"))));
    /** No lugar da carcaça de máquina da TeslaCoreLib. */
    public static final RegistryObject<Item> MACHINE_FRAME = simple("machine_frame");
    // As engrenagens são as do BuildCraft (BCItems.GEAR_*); as receitas daqui pedem #c:gears/*.
    public static final RegistryObject<Item> MOB_IMPRISONMENT_TOOL = ITEMS.register("mob_imprisonment_tool",
            () -> new MobImprisonmentToolItem(new Item.Properties().setId(ITEMS.key("mob_imprisonment_tool")).stacksTo(1)));
    /** Guarda carne líquida e alimenta sozinho quem carrega. */
    public static final RegistryObject<Item> MEAT_FEEDER = ITEMS.register("meat_feeder",
            () -> new MeatFeederItem(new Item.Properties().setId(ITEMS.key("meat_feeder")).stacksTo(1)));
    public static final RegistryObject<Item> STRAW = ITEMS.register("straw",
            () -> new StrawItem(new Item.Properties().setId(ITEMS.key("straw")).stacksTo(1)));
    /** Todo jogador ganha um na primeira vez que entra. */
    public static final RegistryObject<Item> GUIDE_BOOK = ITEMS.register("machines_guide_book",
            () -> new GuideBookItem(new Item.Properties().setId(ITEMS.key("machines_guide_book"))));
    /** Quebra uma área inteira gastando biocombustível ou energia. */
    public static final RegistryObject<Item> INFINITY_DRILL = ITEMS.register("infinity_drill",
            () -> new InfinityDrillItem(new Item.Properties().setId(ITEMS.key("infinity_drill")).stacksTo(1)
                    .component(DataComponents.ENCHANTABLE, new Enchantable(2))));

    // ── addons ────────────────────────────────────────────────────────────
    private static final List<RegistryObject<Item>> RANGE_ADDON_LIST = new ArrayList<>();
    static {
        for (int tier = 1; tier <= 12; tier++) {
            int addonTier = tier;
            String name = "range_addon_" + (tier - 1);
            RANGE_ADDON_LIST.add(ITEMS.register(name, () -> new AddonItem(new Item.Properties().setId(ITEMS.key(name)), AddonItem.Type.RANGE, addonTier)));
        }
    }
    public static final List<RegistryObject<Item>> RANGE_ADDONS = Collections.unmodifiableList(RANGE_ADDON_LIST);
    public static final RegistryObject<Item> SPEED_UPGRADE_1 = ITEMS.register("speed_upgrade_1",
            () -> new AddonItem(new Item.Properties().setId(ITEMS.key("speed_upgrade_1")), AddonItem.Type.SPEED, 1));
    public static final RegistryObject<Item> SPEED_UPGRADE_2 = ITEMS.register("speed_upgrade_2",
            () -> new AddonItem(new Item.Properties().setId(ITEMS.key("speed_upgrade_2")), AddonItem.Type.SPEED, 2));
    public static final RegistryObject<Item> LEAF_SHEARING = ITEMS.register("leaf_shearing",
            () -> new AddonItem(new Item.Properties().setId(ITEMS.key("leaf_shearing")), AddonItem.Type.LEAF_SHEARING, 1));
    public static final RegistryObject<Item> ADULT_FILTER = ITEMS.register("adult_filter",
            () -> new AddonItem(new Item.Properties().setId(ITEMS.key("adult_filter")), AddonItem.Type.ADULT_FILTER, 1));
    public static final RegistryObject<Item> ENERGY_FIELD_ADDON = ITEMS.register("energy_field_addon",
            () -> new EnergyFieldAddonItem(new Item.Properties().setId(ITEMS.key("energy_field_addon"))));
    /** Encante com Fortuna: as máquinas usam o nível dele. */
    public static final RegistryObject<Item> FORTUNE_ADDON = ITEMS.register("fortune_addon",
            () -> new AddonItem(new Item.Properties().setId(ITEMS.key("fortune_addon")).component(DataComponents.ENCHANTABLE, new Enchantable(2)),
                    AddonItem.Type.FORTUNE, 1));
    public static final RegistryObject<Item> ITEMSTACK_TRANSFER_ADDON_PUSH = transferAddon("itemstack_transfer_addon_push", false, true);
    public static final RegistryObject<Item> ITEMSTACK_TRANSFER_ADDON_PULL = transferAddon("itemstack_transfer_addon_pull", false, false);
    public static final RegistryObject<Item> FLUID_TRANSFER_ADDON_PUSH = transferAddon("fluid_transfer_addon_push", true, true);
    public static final RegistryObject<Item> FLUID_TRANSFER_ADDON_PULL = transferAddon("fluid_transfer_addon_pull", true, false);

    // ── corantes artificiais e lentes laser (uma de cada cor, na ordem de DyeColor) ──
    private static final List<RegistryObject<Item>> ARTIFICIAL_DYE_LIST = new ArrayList<>();
    private static final List<RegistryObject<Item>> LASER_LENS_LIST = new ArrayList<>();
    private static final List<RegistryObject<Item>> LASER_LENS_INVERTED_LIST = new ArrayList<>();
    static {
        for (DyeColor color : DyeColor.values()) {
            String dye = "artificial_dye_" + color.getName();
            ARTIFICIAL_DYE_LIST.add(ITEMS.register(dye, () -> new ArtificialDyeItem(new Item.Properties().setId(ITEMS.key(dye)), color)));
            String lens = "laser_lens_" + color.getName();
            LASER_LENS_LIST.add(ITEMS.register(lens, () -> new LaserLensItem(new Item.Properties().setId(ITEMS.key(lens)).stacksTo(1), color, false)));
            String inverted = "laser_lens_inverted_" + color.getName();
            LASER_LENS_INVERTED_LIST.add(ITEMS.register(inverted, () -> new LaserLensItem(new Item.Properties().setId(ITEMS.key(inverted)).stacksTo(1), color, true)));
        }
    }
    public static final List<RegistryObject<Item>> ARTIFICIAL_DYES = Collections.unmodifiableList(ARTIFICIAL_DYE_LIST);
    public static final List<RegistryObject<Item>> LASER_LENSES = Collections.unmodifiableList(LASER_LENS_LIST);
    public static final List<RegistryObject<Item>> LASER_LENSES_INVERTED = Collections.unmodifiableList(LASER_LENS_INVERTED_LIST);

    // ── upgrades de esteira (na ordem de ConveyorUpgradeType) ─────────────
    private static final List<RegistryObject<Item>> CONVEYOR_UPGRADE_LIST = new ArrayList<>();
    static {
        for (ConveyorUpgradeType type : ConveyorUpgradeType.values()) {
            String name = "conveyor_" + type.id + "_upgrade";
            CONVEYOR_UPGRADE_LIST.add(ITEMS.register(name, () -> new ConveyorUpgradeItem(new Item.Properties().setId(ITEMS.key(name)), type)));
        }
    }
    public static final List<RegistryObject<Item>> CONVEYOR_UPGRADES = Collections.unmodifiableList(CONVEYOR_UPGRADE_LIST);

    // ── máquinas ──────────────────────────────────────────────────────────
    public static final RegistryObject<BlockItem> TREE_FLUID_EXTRACTOR = block("tree_fluid_extractor", IMBlocks.TREE_FLUID_EXTRACTOR);
    public static final RegistryObject<BlockItem> LATEX_PROCESSING_UNIT = block("latex_processing_unit", IMBlocks.LATEX_PROCESSING_UNIT);
    public static final RegistryObject<BlockItem> BIOREACTOR = block("bioreactor", IMBlocks.BIOREACTOR);
    public static final RegistryObject<BlockItem> BIOFUEL_GENERATOR = block("biofuel_generator", IMBlocks.BIOFUEL_GENERATOR);
    public static final RegistryObject<BlockItem> LAVA_FABRICATOR = block("lava_fabricator", IMBlocks.LAVA_FABRICATOR);
    public static final RegistryObject<BlockItem> PETRIFIED_FUEL_GENERATOR = block("petrified_fuel_generator", IMBlocks.PETRIFIED_FUEL_GENERATOR);
    public static final RegistryObject<BlockItem> PITIFUL_FUEL_GENERATOR = block("pitiful_fuel_generator", IMBlocks.PITIFUL_FUEL_GENERATOR);
    public static final RegistryObject<BlockItem> PROTEIN_GENERATOR = block("protein_generator", IMBlocks.PROTEIN_GENERATOR);
    public static final RegistryObject<BlockItem> PROTEIN_REACTOR = block("protein_reactor", IMBlocks.PROTEIN_REACTOR);
    public static final RegistryObject<BlockItem> CROP_ENRICH_MATERIAL_INJECTOR = block("crop_enrich_material_injector", IMBlocks.CROP_ENRICH_MATERIAL_INJECTOR);
    public static final RegistryObject<BlockItem> CROP_RECOLECTOR = block("crop_recolector", IMBlocks.CROP_RECOLECTOR);
    public static final RegistryObject<BlockItem> CROP_SOWER = block("crop_sower", IMBlocks.CROP_SOWER);
    public static final RegistryObject<BlockItem> HYDRATOR = block("hydrator", IMBlocks.HYDRATOR);
    public static final RegistryObject<BlockItem> PLANT_INTERACTOR = block("plant_interactor", IMBlocks.PLANT_INTERACTOR);
    public static final RegistryObject<BlockItem> SPORES_RECREATOR = block("spores_recreator", IMBlocks.SPORES_RECREATOR);
    public static final RegistryObject<BlockItem> WATER_RESOURCES_COLLECTOR = block("water_resources_collector", IMBlocks.WATER_RESOURCES_COLLECTOR);
    public static final RegistryObject<BlockItem> ANIMAL_BYPRODUCT_RECOLECTOR = block("animal_byproduct_recolector", IMBlocks.ANIMAL_BYPRODUCT_RECOLECTOR);
    public static final RegistryObject<BlockItem> ANIMAL_GROWTH_INCREASER = block("animal_growth_increaser", IMBlocks.ANIMAL_GROWTH_INCREASER);
    public static final RegistryObject<BlockItem> ANIMAL_INDEPENDENCE_SELECTOR = block("animal_independence_selector", IMBlocks.ANIMAL_INDEPENDENCE_SELECTOR);
    public static final RegistryObject<BlockItem> ANIMAL_RESOURCE_HARVESTER = block("animal_resource_harvester", IMBlocks.ANIMAL_RESOURCE_HARVESTER);
    public static final RegistryObject<BlockItem> ANIMAL_STOCK_INCREASER = block("animal_stock_increaser", IMBlocks.ANIMAL_STOCK_INCREASER);
    public static final RegistryObject<BlockItem> MOB_SLAUGHTER_FACTORY = block("mob_slaughter_factory", IMBlocks.MOB_SLAUGHTER_FACTORY);
    public static final RegistryObject<BlockItem> SEWAGE_COMPOSTER_SOLIDIFIER = block("sewage_composter_solidifier", IMBlocks.SEWAGE_COMPOSTER_SOLIDIFIER);
    public static final RegistryObject<BlockItem> SLUDGE_REFINER = block("sludge_refiner", IMBlocks.SLUDGE_REFINER);
    public static final RegistryObject<BlockItem> MOB_DETECTOR = block("mob_detector", IMBlocks.MOB_DETECTOR);
    public static final RegistryObject<BlockItem> MOB_DUPLICATOR = block("mob_duplicator", IMBlocks.MOB_DUPLICATOR);
    public static final RegistryObject<BlockItem> MOB_RELOCATOR = block("mob_relocator", IMBlocks.MOB_RELOCATOR);
    public static final RegistryObject<BlockItem> VILLAGER_TRADE_EXCHANGER = block("villager_trade_exchanger", IMBlocks.VILLAGER_TRADE_EXCHANGER);
    public static final RegistryObject<BlockItem> WITHER_BUILDER = block("wither_builder", IMBlocks.WITHER_BUILDER);
    public static final RegistryObject<BlockItem> ENCHANTMENT_APLICATOR = block("enchantment_aplicator", IMBlocks.ENCHANTMENT_APLICATOR);
    public static final RegistryObject<BlockItem> ENCHANTMENT_EXTRACTOR = block("enchantment_extractor", IMBlocks.ENCHANTMENT_EXTRACTOR);
    public static final RegistryObject<BlockItem> ENCHANTMENT_INVOKER = block("enchantment_invoker", IMBlocks.ENCHANTMENT_INVOKER);
    public static final RegistryObject<BlockItem> ENCHANTMENT_REFINER = block("enchantment_refiner", IMBlocks.ENCHANTMENT_REFINER);
    public static final RegistryObject<BlockItem> POTION_ENERVATOR = block("potion_enervator", IMBlocks.POTION_ENERVATOR);
    public static final RegistryObject<BlockItem> RESOURCEFUL_FURNACE = block("resourceful_furnace", IMBlocks.RESOURCEFUL_FURNACE);
    public static final RegistryObject<BlockItem> DYE_MIXER = block("dye_mixer", IMBlocks.DYE_MIXER);
    public static final RegistryObject<BlockItem> FLUID_CRAFTER = block("fluid_crafter", IMBlocks.FLUID_CRAFTER);
    public static final RegistryObject<BlockItem> FLUIDDICTIONARY_CONVERTER = block("fluiddictionary_converter", IMBlocks.FLUIDDICTIONARY_CONVERTER);
    public static final RegistryObject<BlockItem> FROSTER = block("froster", IMBlocks.FROSTER);
    public static final RegistryObject<BlockItem> OREDICTIONARY_CONVERTER = block("oredictionary_converter", IMBlocks.OREDICTIONARY_CONVERTER);
    public static final RegistryObject<BlockItem> WATER_CONDENSATOR = block("water_condensator", IMBlocks.WATER_CONDENSATOR);
    public static final RegistryObject<BlockItem> MATERIAL_STONEWORK_FACTORY = block("material_stonework_factory", IMBlocks.MATERIAL_STONEWORK_FACTORY);
    public static final RegistryObject<BlockItem> ORE_WASHER = block("ore_washer", IMBlocks.ORE_WASHER);
    public static final RegistryObject<BlockItem> ORE_FERMENTER = block("ore_fermenter", IMBlocks.ORE_FERMENTER);
    public static final RegistryObject<BlockItem> ORE_SIEVE = block("ore_sieve", IMBlocks.ORE_SIEVE);
    public static final RegistryObject<BlockItem> ORE_PROCESSOR = block("ore_processor", IMBlocks.ORE_PROCESSOR);
    public static final RegistryObject<BlockItem> BLOCK_DESTROYER = block("block_destroyer", IMBlocks.BLOCK_DESTROYER);
    public static final RegistryObject<BlockItem> BLOCK_PLACER = block("block_placer", IMBlocks.BLOCK_PLACER);
    public static final RegistryObject<BlockItem> ENERGY_FIELD_PROVIDER = block("energy_field_provider", IMBlocks.ENERGY_FIELD_PROVIDER);
    public static final RegistryObject<BlockItem> FLUID_PUMP = block("fluid_pump", IMBlocks.FLUID_PUMP);
    public static final RegistryObject<BlockItem> LASER_BASE = block("laser_base", IMBlocks.LASER_BASE);
    public static final RegistryObject<BlockItem> LASER_DRILL = block("laser_drill", IMBlocks.LASER_DRILL);
    public static final RegistryObject<BlockItem> BLACK_HOLE_UNIT = ITEMS.register("black_hole_unit",
            () -> new BlackHoleStorageItem(IMBlocks.BLACK_HOLE_UNIT.get(), new Item.Properties().setId(ITEMS.key("black_hole_unit")).useBlockDescriptionPrefix().stacksTo(1)));
    public static final RegistryObject<BlockItem> BLACK_HOLE_TANK = ITEMS.register("black_hole_tank",
            () -> new BlackHoleStorageItem(IMBlocks.BLACK_HOLE_TANK.get(), new Item.Properties().setId(ITEMS.key("black_hole_tank")).useBlockDescriptionPrefix().stacksTo(1)));
    public static final RegistryObject<BlockItem> BLACK_HOLE_CONTROLLER = block("black_hole_controller", IMBlocks.BLACK_HOLE_CONTROLLER);
    public static final RegistryObject<BlockItem> ITEM_SPLITTER = block("item_splitter", IMBlocks.ITEM_SPLITTER);
    public static final RegistryObject<BlockItem> CONVEYOR = block("conveyor", IMBlocks.CONVEYOR);
    public static final RegistryObject<BlockItem> BLACK_HOLE_LABEL = block("black_hole_label", IMBlocks.BLACK_HOLE_LABEL);

    private IMItems() {}

    private static RegistryObject<Item> transferAddon(String name, boolean fluid, boolean push) {
        return ITEMS.register(name, () -> new TransferAddonItem(new Item.Properties().setId(ITEMS.key(name))
                .component(DataComponents.ENCHANTABLE, new Enchantable(2)), fluid, push));
    }

    private static RegistryObject<Item> simple(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().setId(ITEMS.key(name))));
    }

    private static RegistryObject<BlockItem> block(String name, Supplier<? extends Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties().setId(ITEMS.key(name)).useBlockDescriptionPrefix()));
    }
}
