package net.industrialnexus.ic2.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.ic2.IC2Reborn;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

/** Itens dos minérios exclusivos do IC2 Reborn. Estanho, borracha e ferramentas ficam no Craft Energy. */
public class IC2Items {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, IC2Reborn.MODID);

    public static final RegistryObject<BlockItem> LEAD_ORE =
            ITEMS.register("lead_ore", () -> new BlockItem(IC2Blocks.LEAD_ORE.get(), new Item.Properties().setId(ITEMS.key("lead_ore")).useBlockDescriptionPrefix()));
    public static final RegistryObject<BlockItem> DEEPSLATE_LEAD_ORE =
            ITEMS.register("deepslate_lead_ore", () -> new BlockItem(IC2Blocks.DEEPSLATE_LEAD_ORE.get(), new Item.Properties().setId(ITEMS.key("deepslate_lead_ore")).useBlockDescriptionPrefix()));
    public static final RegistryObject<BlockItem> URANIUM_ORE =
            ITEMS.register("uranium_ore", () -> new BlockItem(IC2Blocks.URANIUM_ORE.get(), new Item.Properties().setId(ITEMS.key("uranium_ore")).useBlockDescriptionPrefix()));
    public static final RegistryObject<BlockItem> DEEPSLATE_URANIUM_ORE =
            ITEMS.register("deepslate_uranium_ore", () -> new BlockItem(IC2Blocks.DEEPSLATE_URANIUM_ORE.get(), new Item.Properties().setId(ITEMS.key("deepslate_uranium_ore")).useBlockDescriptionPrefix()));

    /** Lata do enlatador de sólidos: 2 de fome e devolve a lata vazia. Registrada depois de IC2AutoItems. */
    public static final RegistryObject<Item> FILLED_TIN_CAN =
            ITEMS.register("filled_tin_can", () -> new Item(new Item.Properties().setId(ITEMS.key("filled_tin_can"))
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())
                    .usingConvertsTo(IC2AutoItems.TIN_CAN.get())));

    /** Palha orgânica: macerar plantas; na enlatadora, com água, vira biomassa. */
    public static final RegistryObject<Item> BIO_CHAFF =
            ITEMS.register("bio_chaff", () -> new Item(new Item.Properties().setId(ITEMS.key("bio_chaff"))));

    // itens que as receitas do conformador, cortador e centrífuga do IC2 pedem
    public static final RegistryObject<Item> PLATE_OBSIDIAN = simple("plate_obsidian");
    /** Crédito industrial (IC2: ic2:crafting#coin). */
    public static final RegistryObject<Item> COIN = simple("coin");
    /** Barra de combustível vazia, enchida na enlatadora com urânio. */
    public static final RegistryObject<Item> FUEL_ROD = simple("fuel_rod");
    public static final RegistryObject<Item> SLAG = simple("slag");
    public static final RegistryObject<Item> DUST_CLAY = simple("dust_clay");
    public static final RegistryObject<Item> CRUSHED_URANIUM = simple("crushed_uranium");
    public static final RegistryObject<Item> PURIFIED_URANIUM = simple("purified_uranium");
    /** Cinzas do gerador de calor sólido. */
    public static final RegistryObject<Item> ASHES = simple("ashes");

    /** Scanner OD do IC2 ("scanner" já é o bloco scanner de matéria UU). */
    public static final RegistryObject<Item> OD_SCANNER = ITEMS.register("od_scanner",
            () -> new net.industrialnexus.ic2.item.ScannerItem(new Item.Properties().setId(ITEMS.key("od_scanner")),
                    net.industrialnexus.ic2.item.ScannerItem.Tier.OD));

    // plantações do IC2
    /** Fungo da Terra: comer tira os efeitos ruins. */
    public static final RegistryObject<Item> TERRA_WART = ITEMS.register("terra_wart",
            () -> new net.industrialnexus.ic2.item.TerraWartItem(new Item.Properties().setId(ITEMS.key("terra_wart"))
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(0).saturationModifier(1.0F).alwaysEdible().build())));
    public static final RegistryObject<Item> OIL_BERRY = simple("oil_berry");
    public static final RegistryObject<Item> MILK_WART = simple("milk_wart");
    public static final RegistryObject<Item> BOBS_YER_UNCLE_RANKS_BERRY = simple("bobs_yer_uncle_ranks_berry");
    public static final RegistryObject<Item> HOPS = simple("hops");
    /** Erva daninha tirada com a espátula de capina. */
    public static final RegistryObject<Item> WEED = simple("weed");
    public static final RegistryObject<Item> DUST_SMALL_DIAMOND = simple("dust_small_diamond");
    public static final RegistryObject<Item> DUST_ENDER_PEARL = simple("dust_ender_pearl");
    /** Saco de sementes com planta e atributos (componente industrialnexus:crop_seed). */
    public static final RegistryObject<Item> CROP_SEED_BAG = ITEMS.register("crop_seed_bag",
            () -> new net.industrialnexus.ic2.item.CropSeedItem(new Item.Properties().setId(ITEMS.key("crop_seed_bag"))));
    /** Célula de hidratação: 10.000 mB de água para plantações e Cropmatron. */
    public static final RegistryObject<Item> HYDRATION_CELL = ITEMS.register("hydration_cell",
            () -> new net.industrialnexus.ic2.item.HydrationCellItem(new Item.Properties().setId(ITEMS.key("hydration_cell"))));
    /** Parede de espuma (colocada cinza-clara). */
    public static final RegistryObject<BlockItem> WALL = ITEMS.register("wall",
            () -> new BlockItem(IC2Blocks.WALL.get(), new Item.Properties().setId(ITEMS.key("wall")).useBlockDescriptionPrefix()));
    /** Coque do forno de coque (combustível forte). */
    /** Queima 3.200 ticks numa fornalha comum, o dobro do carvão (data/industrialnexus/context_int_provider/cooking/time_coke.json). */
    public static final RegistryObject<Item> COKE = ITEMS.register("coke", () -> new Item(new Item.Properties().setId(ITEMS.key("coke"))
            .cookingFuel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CONTEXT_INT_PROVIDER,
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "cooking/time_coke")))));
    // barras de combustível esgotadas (vão para a centrífuga térmica)
    public static final RegistryObject<Item> DEPLETED_URANIUM_FUEL_ROD = simple("depleted_uranium_fuel_rod");
    public static final RegistryObject<Item> DEPLETED_DUAL_URANIUM_FUEL_ROD = simple("depleted_dual_uranium_fuel_rod");
    public static final RegistryObject<Item> DEPLETED_QUAD_URANIUM_FUEL_ROD = simple("depleted_quad_uranium_fuel_rod");
    public static final RegistryObject<Item> DEPLETED_MOX_FUEL_ROD = simple("depleted_mox_fuel_rod");
    public static final RegistryObject<Item> DEPLETED_DUAL_MOX_FUEL_ROD = simple("depleted_dual_mox_fuel_rod");
    public static final RegistryObject<Item> DEPLETED_QUAD_MOX_FUEL_ROD = simple("depleted_quad_mox_fuel_rod");
    /** Caneca de cerveja ou rum tirada do barril. */
    public static final RegistryObject<Item> BOOZE_MUG = ITEMS.register("booze_mug",
            () -> new net.industrialnexus.ic2.item.BoozeMugItem(new Item.Properties().setId(ITEMS.key("booze_mug"))));
    /** Livro guia com os capítulos do mod. */
    public static final RegistryObject<Item> GUIDE_BOOK = ITEMS.register("guide_book",
            () -> new net.industrialnexus.ic2.item.GuideBookItem(new Item.Properties().setId(ITEMS.key("guide_book"))));
    private static RegistryObject<Item> simple(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().setId(ITEMS.key(name))));
    }

    public static final RegistryObject<Item> RAW_LEAD =
            ITEMS.register("raw_lead", () -> new Item(new Item.Properties().setId(ITEMS.key("raw_lead"))));
    public static final RegistryObject<Item> RAW_URANIUM =
            ITEMS.register("raw_uranium", () -> new Item(new Item.Properties().setId(ITEMS.key("raw_uranium"))));

    public static final RegistryObject<Item> INGOT_LEAD =
            ITEMS.register("ingot_lead", () -> new Item(new Item.Properties().setId(ITEMS.key("ingot_lead"))));
    public static final RegistryObject<Item> INGOT_URANIUM =
            ITEMS.register("ingot_uranium", () -> new Item(new Item.Properties().setId(ITEMS.key("ingot_uranium"))));
}
