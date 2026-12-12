package net.industrialnexus.steelworks.registry;

import net.industrialnexus.steelworks.item.WireCoilItem;
import net.industrialnexus.steelworks.wire.WireType;
import java.util.EnumMap;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Itens do Steelworks ({@code IEItems} do Immersive Engineering). Lingote de chumbo, prata, aço e urânio, as placas e
 * os pós que o Nexus já tinha, o coque, a escória, o martelo e o cortador são os do Nexus.
 */
public final class SWItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Steelworks.MODID);

    private static final List<RegistryObject<? extends Item>> ORDER = new ArrayList<>();

    // ── minérios brutos, lingotes, pepitas, placas e pós ──────────────────────────────────
    public static final RegistryObject<Item> RAW_ALUMINUM = simple("raw_aluminum");
    public static final RegistryObject<Item> RAW_SILVER = simple("raw_silver");
    public static final RegistryObject<Item> RAW_NICKEL = simple("raw_nickel");

    public static final RegistryObject<Item> INGOT_ALUMINUM = simple("ingot_aluminum");
    public static final RegistryObject<Item> INGOT_NICKEL = simple("ingot_nickel");
    public static final RegistryObject<Item> INGOT_CONSTANTAN = simple("ingot_constantan");
    public static final RegistryObject<Item> INGOT_ELECTRUM = simple("ingot_electrum");

    public static final Map<String, RegistryObject<Item>> NUGGETS = group("nugget_",
            "aluminum", "lead", "silver", "nickel", "uranium", "constantan", "electrum", "steel", "netherite");
    public static final Map<String, RegistryObject<Item>> PLATES = group("plate_",
            "aluminum", "silver", "nickel", "uranium", "constantan", "electrum");
    public static final Map<String, RegistryObject<Item>> DUSTS = group("dust_",
            "aluminum", "nickel", "uranium", "constantan", "electrum", "steel");

    // ── componentes mecânicos ──────────────────────────────────────────────────────────────
    public static final RegistryObject<Item> COMPONENT_IRON = simple("component_iron");
    public static final RegistryObject<Item> COMPONENT_STEEL = simple("component_steel");
    public static final RegistryObject<Item> WATERWHEEL_SEGMENT = simple("waterwheel_segment");
    public static final RegistryObject<Item> WINDMILL_BLADE = simple("windmill_blade");
    public static final RegistryObject<Item> WINDMILL_SAIL = simple("windmill_sail");
    /** Lâmina de serra ({@code SawbladeItem}): 10.000 de vida, gasta 5 a cada tora serrada na serraria; vai também na serra circular. */
    public static final RegistryObject<net.industrialnexus.steelworks.item.SawbladeItem> SAWBLADE = register("sawblade",
            props -> new net.industrialnexus.steelworks.item.SawbladeItem(net.industrialnexus.steelworks.item.SawbladeItem.Kind.SAWBLADE, props));
    /** Moldes da prensa de metal (o de cápsula de munição veio com o revólver). */
    public static final Map<String, RegistryObject<Item>> MOLDS = group("mold_",
            "plate", "gear", "rod", "wire", "packing_4", "packing_9", "unpacking", "bullet_casing");
    /** Chave de fenda do engenheiro: por enquanto, regula a luz da lanterna e da luminária de gaiola. */
    public static final RegistryObject<Item> SCREWDRIVER = register("screwdriver", props -> new Item(props.stacksTo(1)));

    // ── ferramentas de aço ({@code IETools}: o dano e a velocidade de ataque das de ferro, com o material do aço) ──
    public static final RegistryObject<Item> PICKAXE_STEEL = register("pickaxe_steel",
            props -> new Item(props.pickaxe(net.industrialnexus.steelworks.item.SWMaterials.STEEL, 1.0F, -2.8F)));
    public static final RegistryObject<Item> SHOVEL_STEEL = register("shovel_steel",
            props -> new Item(props.shovel(net.industrialnexus.steelworks.item.SWMaterials.STEEL, 1.5F, -3.0F)));
    public static final RegistryObject<Item> AXE_STEEL = register("axe_steel",
            props -> new Item(props.axe(net.industrialnexus.steelworks.item.SWMaterials.STEEL, 6.0F, -3.1F)));
    public static final RegistryObject<Item> HOE_STEEL = register("hoe_steel",
            props -> new Item(props.hoe(net.industrialnexus.steelworks.item.SWMaterials.STEEL, -2.0F, -1.0F)));
    public static final RegistryObject<Item> SWORD_STEEL = register("sword_steel",
            props -> new Item(props.sword(net.industrialnexus.steelworks.item.SWMaterials.STEEL, 3.0F, -2.4F)));

    // ── armaduras ({@code IEArmorMaterials}): a de aço e o traje de Faraday ─────────────────────────────────
    public static final Map<net.minecraft.world.item.equipment.ArmorType, RegistryObject<Item>> STEEL_ARMOR = armor("armor_steel_",
            (type, props) -> new Item(props.humanoidArmor(net.industrialnexus.steelworks.item.SWMaterials.STEEL_ARMOR, type)));
    public static final Map<net.minecraft.world.item.equipment.ArmorType, RegistryObject<net.industrialnexus.steelworks.item.FaradaySuitItem>> FARADAY_SUIT =
            armor("armor_faraday_", (type, props) -> new net.industrialnexus.steelworks.item.FaradaySuitItem(type,
                    net.industrialnexus.steelworks.item.SWMaterials.faradayProperties(props, type)));

    // ── furadeira de mineração ({@code drill} no IE; no Nexus esse id é a perfuradora do Industrial Core) ──────
    /** O cabo da furadeira (e, mais adiante, do revólver e da serra). */
    public static final RegistryObject<Item> WOODEN_GRIP = simple("wooden_grip");
    public static final RegistryObject<net.industrialnexus.steelworks.item.MiningDrillItem> MINING_DRILL = register("mining_drill",
            net.industrialnexus.steelworks.item.MiningDrillItem::new);
    public static final RegistryObject<net.industrialnexus.steelworks.item.DrillheadItem> DRILLHEAD_STEEL = register("drillhead_steel",
            props -> new net.industrialnexus.steelworks.item.DrillheadItem(net.industrialnexus.steelworks.item.DrillheadItem.STEEL, props));
    public static final RegistryObject<net.industrialnexus.steelworks.item.DrillheadItem> DRILLHEAD_IRON = register("drillhead_iron",
            props -> new net.industrialnexus.steelworks.item.DrillheadItem(net.industrialnexus.steelworks.item.DrillheadItem.IRON, props));
    // fatia 8d: as melhorias da furadeira ({@code IEItems.Tools.TOOLUPGRADES})
    public static final EnumMap<net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind, RegistryObject<net.industrialnexus.steelworks.item.ToolUpgradeItem>>
            TOOL_UPGRADES = new EnumMap<>(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.class);
    static {
        for (net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind kind : net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.values()) {
            TOOL_UPGRADES.put(kind, register("toolupgrade_" + kind.name().toLowerCase(java.util.Locale.ROOT),
                    props -> new net.industrialnexus.steelworks.item.ToolUpgradeItem(kind, props)));
        }
    }

    // fatia 8e: a serra circular e as lâminas ({@code IEItems.Tools.BUZZSAW}, {@code SAWBLADE}, {@code ROCKCUTTER},
    // {@code GRINDINGDISK})
    public static final RegistryObject<net.industrialnexus.steelworks.item.BuzzsawItem> BUZZSAW = register("buzzsaw",
            net.industrialnexus.steelworks.item.BuzzsawItem::new);
    public static final RegistryObject<net.industrialnexus.steelworks.item.SawbladeItem> ROCKCUTTER = register("rockcutter",
            props -> new net.industrialnexus.steelworks.item.SawbladeItem(net.industrialnexus.steelworks.item.SawbladeItem.Kind.ROCKCUTTER, props));
    public static final RegistryObject<net.industrialnexus.steelworks.item.SawbladeItem> GRINDINGDISK = register("grindingdisk",
            props -> new net.industrialnexus.steelworks.item.SawbladeItem(net.industrialnexus.steelworks.item.SawbladeItem.Kind.GRINDING_DISK, props));

    // fatia 8f: o revólver, as três peças, a cápsula vazia e o cartucho Casull ({@code IEItems.Weapons}, {@code Ingredients})
    public static final RegistryObject<net.industrialnexus.steelworks.item.RevolverItem> REVOLVER = register("revolver",
            net.industrialnexus.steelworks.item.RevolverItem::new);
    public static final RegistryObject<net.industrialnexus.steelworks.item.RevolverPartItem> GUNPART_BARREL = register("gunpart_barrel",
            net.industrialnexus.steelworks.item.RevolverPartItem::new);
    public static final RegistryObject<net.industrialnexus.steelworks.item.RevolverPartItem> GUNPART_DRUM = register("gunpart_drum",
            net.industrialnexus.steelworks.item.RevolverPartItem::new);
    public static final RegistryObject<net.industrialnexus.steelworks.item.RevolverPartItem> GUNPART_HAMMER = register("gunpart_hammer",
            net.industrialnexus.steelworks.item.RevolverPartItem::new);
    public static final RegistryObject<Item> EMPTY_CASING = simple("empty_casing");
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_CASULL = register("bullet_casull",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.CASULL, props));
    // fatia 8g: o resto da munição, a cápsula de cartucho e o carregador rápido
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_ARMOR_PIERCING = register("bullet_armor_piercing",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.ARMOR_PIERCING, props));
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_BUCKSHOT = register("bullet_buckshot",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.BUCKSHOT, props));
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_HE = register("bullet_he",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.HIGH_EXPLOSIVE, props));
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_SILVER = register("bullet_silver",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.SILVER, props));
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_DRAGONS_BREATH = register("bullet_dragons_breath",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.DRAGONS_BREATH, props));
    /** O frasco mostra a duração da poção a um quarto, como o IE escrevia na dica. */
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_POTION = register("bullet_potion",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.POTION, props.component(net.minecraft.core.component.DataComponents.POTION_DURATION_SCALE, 0.25F)));
    /** A cor de fábrica do sinalizador, sem a linha «Tingido» do jogo (a dica do cartucho escreve a cor). */
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_FLARE = register("bullet_flare",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.FLARE, props
                    .component(net.minecraft.core.component.DataComponents.DYED_COLOR,
                            new net.minecraft.world.item.component.DyedItemColor(net.industrialnexus.steelworks.entity.RevolverShotFlare.DEFAULT_COLOUR))
                    .component(net.minecraft.core.component.DataComponents.TOOLTIP_DISPLAY,
                            net.minecraft.world.item.component.TooltipDisplay.DEFAULT.withHidden(net.minecraft.core.component.DataComponents.DYED_COLOR, true))));
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_FIREWORK = register("bullet_firework",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.FIREWORK, props.component(net.minecraft.core.component.DataComponents.FIREWORKS,
                    net.industrialnexus.steelworks.item.bullet.FireworkBullet.DEFAULT)));
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_HOMING = register("bullet_homing",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.HOMING, props));
    public static final RegistryObject<net.industrialnexus.steelworks.item.BulletItem> BULLET_WOLFPACK = register("bullet_wolfpack",
            props -> new net.industrialnexus.steelworks.item.BulletItem(net.industrialnexus.steelworks.item.bullet.Bullets.WOLFPACK, props));
    public static final RegistryObject<Item> EMPTY_SHELL = simple("empty_shell");
    public static final RegistryObject<net.industrialnexus.steelworks.item.SpeedloaderItem> SPEEDLOADER = register("speedloader",
            net.industrialnexus.steelworks.item.SpeedloaderItem::new);
    // fatia 8h: o canhão elétrico
    public static final RegistryObject<net.industrialnexus.steelworks.item.RailgunItem> RAILGUN = register("railgun",
            net.industrialnexus.steelworks.item.RailgunItem::new);
    // fatia 8i: o lança-químicos
    public static final RegistryObject<net.industrialnexus.steelworks.item.ChemthrowerItem> CHEMTHROWER = register("chemthrower",
            net.industrialnexus.steelworks.item.ChemthrowerItem::new);
    // fatia 8j: o gancho
    public static final RegistryObject<net.industrialnexus.steelworks.item.SkyhookItem> SKYHOOK = register("skyhook",
            net.industrialnexus.steelworks.item.SkyhookItem::new);
    // fatia 8k: o escudo de placas pesadas
    public static final RegistryObject<net.industrialnexus.steelworks.item.PlatedShieldItem> SHIELD = register("shield",
            net.industrialnexus.steelworks.item.PlatedShieldItem::new);
    // fatia 8l: a mochila acumuladora
    public static final RegistryObject<net.industrialnexus.steelworks.item.PowerpackItem> POWERPACK = register("powerpack",
            net.industrialnexus.steelworks.item.PowerpackItem::new);
    // fatia 8m: o galão, o protetor de ouvido e o planador
    public static final RegistryObject<net.industrialnexus.steelworks.item.JerrycanItem> JERRYCAN = register("jerrycan",
            net.industrialnexus.steelworks.item.JerrycanItem::new);
    public static final RegistryObject<net.industrialnexus.steelworks.item.EarmuffsItem> EARMUFFS = register("earmuffs",
            net.industrialnexus.steelworks.item.EarmuffsItem::new);
    public static final RegistryObject<net.industrialnexus.steelworks.item.GliderItem> GLIDER = register("glider",
            net.industrialnexus.steelworks.item.GliderItem::new);
    // fatia 8m: o kit de manutenção, a lâmpada fluorescente e as figuras para estandarte (na ordem do IE)
    public static final RegistryObject<net.industrialnexus.steelworks.item.MaintenanceKitItem> MAINTENANCE_KIT = register("maintenance_kit",
            net.industrialnexus.steelworks.item.MaintenanceKitItem::new);
    public static final RegistryObject<net.industrialnexus.steelworks.item.FluorescentTubeItem> FLUORESCENT_TUBE = register("fluorescent_tube",
            net.industrialnexus.steelworks.item.FluorescentTubeItem::new);
    /** Fatia 8w: o balde de poção, que o IE põe na aba de comidas e bebidas (fica fora da aba do Steelworks). */
    public static final RegistryObject<net.industrialnexus.steelworks.item.PotionBucketItem> POTION_BUCKET = register("potion_bucket",
            net.industrialnexus.steelworks.item.PotionBucketItem::new);
    /** Fatia 8n: a caixa de ferramentas do engenheiro. */
    public static final RegistryObject<net.industrialnexus.steelworks.item.ToolboxItem> TOOLBOX = register("toolbox",
            net.industrialnexus.steelworks.item.ToolboxItem::new);
    public static final List<String> BANNER_PATTERN_NAMES =
            List.of("hammer", "wirecutter", "screwdriver", "bevels", "ornate", "treated_wood", "windmill", "warning", "wolf");
    public static final Map<String, RegistryObject<net.industrialnexus.steelworks.item.BannerPatternItem>> BANNER_PATTERNS = bannerPatterns();

    // ── plantas e eletrônica ───────────────────────────────────────────────────────────────
    public static final RegistryObject<BlueprintItem> BLUEPRINT = register("engineers_blueprint", BlueprintItem::new);
    /** Ferramentas de prospecção mineral e o testemunho da sonda. */
    public static final RegistryObject<net.industrialnexus.steelworks.item.SurveyToolsItem> SURVEY_TOOLS = register("survey_tools",
            props -> new net.industrialnexus.steelworks.item.SurveyToolsItem(props.stacksTo(1)));
    public static final RegistryObject<net.industrialnexus.steelworks.item.CoresampleItem> CORESAMPLE = register("coresample",
            net.industrialnexus.steelworks.item.CoresampleItem::new);
    public static final RegistryObject<Item> ELECTRON_TUBE = simple("electron_tube");
    /** A lâmpada da redoma de cultivo (planta de componentes, três de uma vez). */
    public static final RegistryObject<Item> LIGHT_BULB = simple("light_bulb");
    /** O fertilizante do IE ({@code fertilizer}, nome que no Nexus já é do Industrial Core): multiplica por 1,6 na redoma. */
    public static final RegistryObject<Item> INDUSTRIAL_FERTILIZER = simple("industrial_fertilizer");
    /** Sai do arenito no britador; catalisador do biodiesel na refinaria. */
    public static final RegistryObject<Item> DUST_SALTPETER = simple("dust_saltpeter");
    public static final RegistryObject<Item> CIRCUIT_BOARD = simple("circuit_board");
    public static final RegistryObject<Item> COMPONENT_ELECTRONIC = simple("component_electronic");
    /** O circuito lógico feito na bancada de circuitos, que vai na unidade lógica. */
    public static final RegistryObject<net.industrialnexus.steelworks.item.LogicCircuitItem> LOGIC_CIRCUIT = register("logic_circuit",
            net.industrialnexus.steelworks.item.LogicCircuitItem::new);
    public static final RegistryObject<Item> COMPONENT_ELECTRONIC_ADV = simple("component_electronic_adv");

    // ── varetas e fios ─────────────────────────────────────────────────────────────────────
    public static final Map<String, RegistryObject<Item>> STICKS = group("stick_", "treated", "iron", "steel", "aluminum", "netherite");
    public static final Map<String, RegistryObject<Item>> WIRES = group("wire_", "copper", "electrum", "aluminum", "steel", "lead");

    // ── rolos de fio ───────────────────────────────────────────────────────────────────────
    public static final Map<WireType, RegistryObject<WireCoilItem>> WIRE_COILS = new EnumMap<>(WireType.class);

    static {
        for (WireType type : WireType.values()) {
            WIRE_COILS.put(type, register("wire_coil_" + type.getSerializedName(), props -> new WireCoilItem(type, props)));
        }
    }

    // ── cânhamo, coque e serragem ──────────────────────────────────────────────────────────
    public static final RegistryObject<BlockItem> HEMP_SEEDS = register("hemp_seeds",
            props -> new BlockItem(SWBlocks.HEMP.get(), props.useItemDescriptionPrefix()));
    public static final RegistryObject<Item> HEMP_FIBER = simple("hemp_fiber");
    public static final RegistryObject<Item> HEMP_FABRIC = simple("hemp_fabric");
    public static final RegistryObject<Item> DUST_COKE = simple("dust_coke");

    // ── grafite, duroplástico e couro sintético (o que a envasadora faz) ───────────────────
    /** Sai do pó de coque na espremedora. */
    public static final RegistryObject<Item> DUST_HOP_GRAPHITE = simple("dust_hop_graphite");
    /** O IE já não faz o lingote: ele só vai ao britador, de volta a pó. */
    public static final RegistryObject<Item> INGOT_HOP_GRAPHITE = simple("ingot_hop_graphite");
    public static final RegistryObject<Item> PLATE_HOP_GRAPHITE = simple("plate_hop_graphite");
    /** Eletrodo do forno a arco: 96.000 tiques de trabalho ({@code arcfurnace_electrodeDamage}). */
    /** Fatia 7ab: os caixotes, um por pilha. */
    public static final RegistryObject<net.industrialnexus.steelworks.item.CrateItem> CRATE = register("crate",
            props -> new net.industrialnexus.steelworks.item.CrateItem(SWBlocks.CRATE.get(), props.stacksTo(1).equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.CHEST).useBlockDescriptionPrefix()));
    public static final RegistryObject<net.industrialnexus.steelworks.item.CrateItem> REINFORCED_CRATE = register("reinforced_crate",
            props -> new net.industrialnexus.steelworks.item.CrateItem(SWBlocks.REINFORCED_CRATE.get(), props.stacksTo(1).equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.CHEST).useBlockDescriptionPrefix()));
    /** Fatia 7ag: os carrinhos de mina com caixote e barril ({@code IEMinecartItem}); o distribuidor os põe no trilho. */
    public static final RegistryObject<net.minecraft.world.item.MinecartItem> MINECART_WOODEN_CRATE = minecart("minecart_wooden_crate", SWEntities.MINECART_WOODEN_CRATE, false);
    public static final RegistryObject<net.minecraft.world.item.MinecartItem> MINECART_REINFORCED_CRATE = minecart("minecart_reinforced_crate", SWEntities.MINECART_REINFORCED_CRATE, false);
    public static final RegistryObject<net.minecraft.world.item.MinecartItem> MINECART_WOODEN_BARREL = minecart("minecart_wooden_barrel", SWEntities.MINECART_WOODEN_BARREL, true);
    public static final RegistryObject<net.minecraft.world.item.MinecartItem> MINECART_METAL_BARREL = minecart("minecart_metal_barrel", SWEntities.MINECART_METAL_BARREL, true);
    public static final RegistryObject<net.industrialnexus.steelworks.item.GraphiteElectrodeItem> GRAPHITE_ELECTRODE = register("graphite_electrode",
            props -> new net.industrialnexus.steelworks.item.GraphiteElectrodeItem(props.durability(net.industrialnexus.steelworks.item.GraphiteElectrodeItem.LIFETIME)));
    public static final RegistryObject<Item> PLATE_DUROPLAST = simple("plate_duroplast");
    public static final RegistryObject<Item> ERSATZ_LEATHER = simple("ersatz_leather");
    /** Serragem: queima 100 tiques, como no IE. */
    public static final RegistryObject<Item> DUST_WOOD = register("dust_wood", props -> new Item(props.cookingFuel(fuel("time_dust_wood"))));
    /** Fatia 8s: os ovos dos illagers do IE, antes do lobo autômato, como lá. */
    public static final RegistryObject<net.minecraft.world.item.SpawnEggItem> FUSILIER_SPAWN_EGG = register("fusilier_spawn_egg",
            props -> new net.minecraft.world.item.SpawnEggItem(props.spawns(SWEntities.FUSILIER.get())));
    public static final RegistryObject<net.minecraft.world.item.SpawnEggItem> COMMANDO_SPAWN_EGG = register("commando_spawn_egg",
            props -> new net.minecraft.world.item.SpawnEggItem(props.spawns(SWEntities.COMMANDO.get())));
    public static final RegistryObject<net.minecraft.world.item.SpawnEggItem> BULWARK_SPAWN_EGG = register("bulwark_spawn_egg",
            props -> new net.minecraft.world.item.SpawnEggItem(props.spawns(SWEntities.BULWARK.get())));
    /** Fatia 8r: o lobo autômato, o último da aba, como no IE (que o põe com os ovos). */
    public static final RegistryObject<net.industrialnexus.steelworks.item.RobotWolfItem> ROBOT_WOLF = register("robot_wolf",
            net.industrialnexus.steelworks.item.RobotWolfItem::new);

    // ── itens dos blocos ───────────────────────────────────────────────────────────────────
    public static final Map<String, RegistryObject<BlockItem>> BLOCK_ITEMS = new LinkedHashMap<>();

    static {
        for (RegistryObject<? extends Block> block : SWBlocks.withItems()) {
            String name = block.getId().getPath();
            UnaryOperator<Item.Properties> extra = name.equals("coke_block")
                    ? p -> p.cookingFuel(fuel("time_coke_block"))
                    : UnaryOperator.identity();
            RegistryObject<? extends Block> wall = SWBlocks.WALL_VARIANTS.get(name);
            BLOCK_ITEMS.put(name, register(name, props -> wall != null
                    ? signItem(block.get(), wall.get(), props.stacksTo(16).signText().useBlockDescriptionPrefix())
                    : name.equals("balloon")
                    ? new net.industrialnexus.steelworks.item.BalloonItem(block.get(), props.useBlockDescriptionPrefix())
                    : name.equals("transformer")
                    ? new net.industrialnexus.steelworks.item.TransformerItem(block.get(), props.useBlockDescriptionPrefix())
                    : name.equals("steel_door")
                    ? new DoubleHighBlockItem(block.get(), props.useBlockDescriptionPrefix())
                    : new BlockItem(block.get(), extra.apply(props).useBlockDescriptionPrefix())));
        }
    }

    private SWItems() {}

    /** As placas do IE ({@code SignHolder.registerItems}): a de pé põe a de parede de lado; a pendurada, a de parede. */
    private static BlockItem signItem(Block block, Block wall, Item.Properties props) {
        return block instanceof net.minecraft.world.level.block.CeilingHangingSignBlock
                ? new net.minecraft.world.item.HangingSignItem(block, wall, props)
                : new net.minecraft.world.item.StandingAndWallBlockItem(block, wall, net.minecraft.core.Direction.DOWN, props);
    }

    /** Itens na ordem da aba do criativo: primeiro os blocos, depois os materiais. */
    public static List<RegistryObject<? extends Item>> creativeOrder() {
        List<RegistryObject<? extends Item>> order = new ArrayList<>(BLOCK_ITEMS.values());
        for (RegistryObject<? extends Item> item : ORDER) {
            if (!BLOCK_ITEMS.containsValue(item) && item != POTION_BUCKET) order.add(item);
        }
        return Collections.unmodifiableList(order);
    }

    private static ResourceKey<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider> fuel(String name) {
        return ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.fromNamespaceAndPath(Steelworks.MODID, "cooking/" + name));
    }

    private static Map<String, RegistryObject<Item>> group(String prefix, String... names) {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        for (String name : names) map.put(name, simple(prefix + name));
        return Collections.unmodifiableMap(map);
    }

    /** {@code IEMinecartItem}: os carrinhos com caixote não vão dentro de recipiente ({@code fitsIntoContainer}); os com barril vão. */
    private static RegistryObject<net.minecraft.world.item.MinecartItem> minecart(String name,
                                                                          java.util.function.Supplier<? extends net.minecraft.world.entity.EntityType<?>> type,
                                                                          boolean fitsIntoContainer) {
        return register(name, props -> new net.minecraft.world.item.MinecartItem(props.stacksTo(1).spawns(type.get())
                .dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.MINECART)) {
            @Override
            public boolean canFitInsideContainerItems() {
                return fitsIntoContainer;
            }
        });
    }

    /** Capacete, peitoral, calças e botas, nessa ordem. */
    private static <I extends Item> Map<net.minecraft.world.item.equipment.ArmorType, RegistryObject<I>> armor(String prefix,
            java.util.function.BiFunction<net.minecraft.world.item.equipment.ArmorType, Item.Properties, I> factory) {
        Map<net.minecraft.world.item.equipment.ArmorType, RegistryObject<I>> map = new EnumMap<>(net.minecraft.world.item.equipment.ArmorType.class);
        for (net.minecraft.world.item.equipment.ArmorType type : new net.minecraft.world.item.equipment.ArmorType[]{
                net.minecraft.world.item.equipment.ArmorType.HELMET, net.minecraft.world.item.equipment.ArmorType.CHESTPLATE,
                net.minecraft.world.item.equipment.ArmorType.LEGGINGS, net.minecraft.world.item.equipment.ArmorType.BOOTS}) {
            map.put(type, register(prefix + type.getName(), props -> factory.apply(type, props)));
        }
        return Collections.unmodifiableMap(map);
    }

    /** {@code IEBannerPatterns}: uma figura por nome, com a etiqueta de figuras de mesmo nome. */
    private static Map<String, RegistryObject<net.industrialnexus.steelworks.item.BannerPatternItem>> bannerPatterns() {
        Map<String, RegistryObject<net.industrialnexus.steelworks.item.BannerPatternItem>> map = new java.util.LinkedHashMap<>();
        for (String name : BANNER_PATTERN_NAMES) {
            net.minecraft.tags.TagKey<net.minecraft.world.level.block.entity.BannerPattern> tag =
                    net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BANNER_PATTERN, net.industrialnexus.steelworks.Steelworks.id(name));
            map.put(name, register("bannerpattern_" + name, props -> new net.industrialnexus.steelworks.item.BannerPatternItem(props, tag)));
        }
        return Collections.unmodifiableMap(map);
    }

    private static RegistryObject<Item> simple(String name) {
        return register(name, Item::new);
    }

    private static <I extends Item> RegistryObject<I> register(String name, java.util.function.Function<Item.Properties, I> factory) {
        RegistryObject<I> entry = ITEMS.register(name, () -> factory.apply(new Item.Properties().setId(ITEMS.key(name))));
        ORDER.add(entry);
        return entry;
    }
}
