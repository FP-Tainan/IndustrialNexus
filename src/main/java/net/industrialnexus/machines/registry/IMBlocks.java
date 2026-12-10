package net.industrialnexus.machines.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.conveyor.ConveyorBlock;
import net.industrialnexus.machines.machine.storage.BlackHoleLabelBlock;
import net.industrialnexus.machines.machine.IMMachineBlock;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.agriculture.AnimalByproductRecolectorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.AnimalGrowthIncreaserBlockEntity;
import net.industrialnexus.machines.machine.agriculture.AnimalIndependenceSelectorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.AnimalResourceHarvesterBlockEntity;
import net.industrialnexus.machines.machine.agriculture.AnimalStockIncreaserBlockEntity;
import net.industrialnexus.machines.machine.agriculture.MobSlaughterFactoryBlockEntity;
import net.industrialnexus.machines.machine.agriculture.SewageComposterBlockEntity;
import net.industrialnexus.machines.machine.agriculture.SludgeRefinerBlockEntity;
import net.industrialnexus.machines.machine.agriculture.CropEnrichMaterialInjectorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.CropRecolectorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.CropSowerBlockEntity;
import net.industrialnexus.machines.machine.agriculture.HydratorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.PlantInteractorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.SporesRecreatorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.WaterResourcesCollectorBlockEntity;
import net.industrialnexus.machines.machine.generator.BioreactorBlockEntity;
import net.industrialnexus.machines.machine.storage.BlackHoleUnitBlockEntity;
import net.industrialnexus.machines.machine.storage.BlackHoleTankBlockEntity;
import net.industrialnexus.machines.machine.storage.BlackHoleControllerBlockEntity;
import net.industrialnexus.machines.machine.storage.ItemSplitterBlockEntity;
import net.industrialnexus.machines.machine.world.BlockDestroyerBlockEntity;
import net.industrialnexus.machines.machine.world.BlockPlacerBlockEntity;
import net.industrialnexus.machines.machine.world.EnergyFieldProviderBlockEntity;
import net.industrialnexus.machines.machine.world.FluidPumpBlockEntity;
import net.industrialnexus.machines.machine.world.LaserBaseBlockEntity;
import net.industrialnexus.machines.machine.world.LaserDrillBlockEntity;
import net.industrialnexus.machines.machine.ore.OreWasherBlockEntity;
import net.industrialnexus.machines.machine.ore.OreFermenterBlockEntity;
import net.industrialnexus.machines.machine.ore.OreSieveBlockEntity;
import net.industrialnexus.machines.machine.ore.OreProcessorBlockEntity;
import net.industrialnexus.machines.machine.processing.DyeMixerBlockEntity;
import net.industrialnexus.machines.machine.processing.FluidCrafterBlockEntity;
import net.industrialnexus.machines.machine.processing.FluidDictionaryConverterBlockEntity;
import net.industrialnexus.machines.machine.processing.FrosterBlockEntity;
import net.industrialnexus.machines.machine.processing.OreDictionaryConverterBlockEntity;
import net.industrialnexus.machines.machine.processing.WaterCondensatorBlockEntity;
import net.industrialnexus.machines.machine.processing.MaterialStoneworkFactoryBlockEntity;
import net.industrialnexus.machines.machine.magic.EnchantmentAplicatorBlockEntity;
import net.industrialnexus.machines.machine.magic.EnchantmentExtractorBlockEntity;
import net.industrialnexus.machines.machine.magic.EnchantmentInvokerBlockEntity;
import net.industrialnexus.machines.machine.magic.EnchantmentRefinerBlockEntity;
import net.industrialnexus.machines.machine.magic.PotionEnervatorBlockEntity;
import net.industrialnexus.machines.machine.magic.ResourcefulFurnaceBlockEntity;
import net.industrialnexus.machines.machine.mob.MobDetectorBlock;
import net.industrialnexus.machines.machine.mob.MobDuplicatorBlockEntity;
import net.industrialnexus.machines.machine.mob.MobRelocatorBlockEntity;
import net.industrialnexus.machines.machine.mob.VillagerTradeExchangerBlockEntity;
import net.industrialnexus.machines.machine.mob.WitherBuilderBlockEntity;
import net.industrialnexus.machines.machine.generator.BiofuelGeneratorBlockEntity;
import net.industrialnexus.machines.machine.generator.LavaFabricatorBlockEntity;
import net.industrialnexus.machines.machine.generator.PetrifiedFuelGeneratorBlockEntity;
import net.industrialnexus.machines.machine.generator.PitifulFuelGeneratorBlockEntity;
import net.industrialnexus.machines.machine.generator.ProteinGeneratorBlockEntity;
import net.industrialnexus.machines.machine.generator.ProteinReactorBlockEntity;
import net.industrialnexus.machines.machine.world.LatexProcessingUnitBlockEntity;
import net.industrialnexus.machines.machine.world.TreeFluidExtractorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Blocos do Industrial Machines (os fluidos põem os seus blocos aqui também). */
public final class IMBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, IndustrialMachines.MODID);

    // ── látex e plástico ──────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> TREE_FLUID_EXTRACTOR = machine("tree_fluid_extractor", TreeFluidExtractorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> LATEX_PROCESSING_UNIT = machine("latex_processing_unit", LatexProcessingUnitBlockEntity::new);

    // ── geradores ─────────────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> BIOREACTOR = machine("bioreactor", BioreactorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> BIOFUEL_GENERATOR = machine("biofuel_generator", BiofuelGeneratorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> LAVA_FABRICATOR = machine("lava_fabricator", LavaFabricatorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> PETRIFIED_FUEL_GENERATOR = machine("petrified_fuel_generator", PetrifiedFuelGeneratorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> PITIFUL_FUEL_GENERATOR = machine("pitiful_fuel_generator", PitifulFuelGeneratorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> PROTEIN_GENERATOR = machine("protein_generator", ProteinGeneratorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> PROTEIN_REACTOR = machine("protein_reactor", ProteinReactorBlockEntity::new);

    // ── plantação ─────────────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> CROP_ENRICH_MATERIAL_INJECTOR = machine("crop_enrich_material_injector", CropEnrichMaterialInjectorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> CROP_RECOLECTOR = machine("crop_recolector", CropRecolectorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> CROP_SOWER = machine("crop_sower", CropSowerBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> HYDRATOR = machine("hydrator", HydratorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> PLANT_INTERACTOR = machine("plant_interactor", PlantInteractorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> SPORES_RECREATOR = machine("spores_recreator", SporesRecreatorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> WATER_RESOURCES_COLLECTOR = machine("water_resources_collector", WaterResourcesCollectorBlockEntity::new);

    // ── animais e lodo ────────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> ANIMAL_BYPRODUCT_RECOLECTOR = machine("animal_byproduct_recolector", AnimalByproductRecolectorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ANIMAL_GROWTH_INCREASER = machine("animal_growth_increaser", AnimalGrowthIncreaserBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ANIMAL_INDEPENDENCE_SELECTOR = machine("animal_independence_selector", AnimalIndependenceSelectorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ANIMAL_RESOURCE_HARVESTER = machine("animal_resource_harvester", AnimalResourceHarvesterBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ANIMAL_STOCK_INCREASER = machine("animal_stock_increaser", AnimalStockIncreaserBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> MOB_SLAUGHTER_FACTORY = machine("mob_slaughter_factory", MobSlaughterFactoryBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> SEWAGE_COMPOSTER_SOLIDIFIER = machine("sewage_composter_solidifier", SewageComposterBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> SLUDGE_REFINER = machine("sludge_refiner", SludgeRefinerBlockEntity::new);

    // ── mobs ──────────────────────────────────────────────────────────────
    public static final RegistryObject<MobDetectorBlock> MOB_DETECTOR = BLOCKS.register("mob_detector", () -> new MobDetectorBlock(machineProperties("mob_detector")));
    public static final RegistryObject<IMMachineBlock> MOB_DUPLICATOR = machine("mob_duplicator", MobDuplicatorBlockEntity::new);
    /** À prova de explosão, como no original. */
    public static final RegistryObject<IMMachineBlock> MOB_RELOCATOR = BLOCKS.register("mob_relocator",
            () -> new IMMachineBlock(machineProperties("mob_relocator").explosionResistance(3_600_000.0F), MobRelocatorBlockEntity::new));
    public static final RegistryObject<IMMachineBlock> VILLAGER_TRADE_EXCHANGER = machine("villager_trade_exchanger", VillagerTradeExchangerBlockEntity::new);
    /** À prova de explosão: aguenta o Wither que ele mesmo invoca. */
    public static final RegistryObject<IMMachineBlock> WITHER_BUILDER = BLOCKS.register("wither_builder",
            () -> new IMMachineBlock(machineProperties("wither_builder").explosionResistance(3_600_000.0F), WitherBuilderBlockEntity::new));

    // ── magia ─────────────────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> ENCHANTMENT_APLICATOR = machine("enchantment_aplicator", EnchantmentAplicatorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ENCHANTMENT_EXTRACTOR = machine("enchantment_extractor", EnchantmentExtractorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ENCHANTMENT_INVOKER = machine("enchantment_invoker", EnchantmentInvokerBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ENCHANTMENT_REFINER = machine("enchantment_refiner", EnchantmentRefinerBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> POTION_ENERVATOR = machine("potion_enervator", PotionEnervatorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> RESOURCEFUL_FURNACE = machine("resourceful_furnace", ResourcefulFurnaceBlockEntity::new);

    // ── processamento ─────────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> DYE_MIXER = machine("dye_mixer", DyeMixerBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> FLUID_CRAFTER = machine("fluid_crafter", FluidCrafterBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> FLUIDDICTIONARY_CONVERTER = machine("fluiddictionary_converter", FluidDictionaryConverterBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> FROSTER = machine("froster", FrosterBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> OREDICTIONARY_CONVERTER = machine("oredictionary_converter", OreDictionaryConverterBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> WATER_CONDENSATOR = machine("water_condensator", WaterCondensatorBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> MATERIAL_STONEWORK_FACTORY = machine("material_stonework_factory", MaterialStoneworkFactoryBlockEntity::new);

    // ── minério ───────────────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> ORE_WASHER = machine("ore_washer", OreWasherBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ORE_FERMENTER = machine("ore_fermenter", OreFermenterBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ORE_SIEVE = machine("ore_sieve", OreSieveBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ORE_PROCESSOR = machine("ore_processor", OreProcessorBlockEntity::new);

    // ── mundo ─────────────────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> BLOCK_DESTROYER = machine("block_destroyer", BlockDestroyerBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> BLOCK_PLACER = machine("block_placer", BlockPlacerBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ENERGY_FIELD_PROVIDER = machine("energy_field_provider", EnergyFieldProviderBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> FLUID_PUMP = machine("fluid_pump", FluidPumpBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> LASER_BASE = machine("laser_base", LaserBaseBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> LASER_DRILL = machine("laser_drill", LaserDrillBlockEntity::new);

    // ── armazenamento ─────────────────────────────────────────────────────
    public static final RegistryObject<IMMachineBlock> BLACK_HOLE_UNIT = machine("black_hole_unit", BlackHoleUnitBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> BLACK_HOLE_TANK = machine("black_hole_tank", BlackHoleTankBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> BLACK_HOLE_CONTROLLER = machine("black_hole_controller", BlackHoleControllerBlockEntity::new);
    public static final RegistryObject<IMMachineBlock> ITEM_SPLITTER = machine("item_splitter", ItemSplitterBlockEntity::new);

    // ── esteiras ──────────────────────────────────────────────────────────
    public static final RegistryObject<ConveyorBlock> CONVEYOR = BLOCKS.register("conveyor", () -> new ConveyorBlock(BlockBehaviour.Properties.of()
            .setId(BLOCKS.key("conveyor")).mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL).noOcclusion()));
    /** Placa fina que mostra o conteúdo da unidade ou do tanque em que está grudada. */
    public static final RegistryObject<BlackHoleLabelBlock> BLACK_HOLE_LABEL = BLOCKS.register("black_hole_label",
            () -> new BlackHoleLabelBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("black_hole_label"))
                    .mapColor(MapColor.METAL).strength(1.5F, 10.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL).noOcclusion()));

    private IMBlocks() {}

    private static RegistryObject<IMMachineBlock> machine(String name, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory) {
        return BLOCKS.register(name, () -> new IMMachineBlock(machineProperties(name), factory));
    }

    private static BlockBehaviour.Properties machineProperties(String name) {
        return BlockBehaviour.Properties.of().setId(BLOCKS.key(name))
                .mapColor(MapColor.METAL).strength(2.0F, 10.0F).requiresCorrectToolForDrops().sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL);
    }
}
