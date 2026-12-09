package net.industrialnexus.machines.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.conveyor.ConveyorBlockEntity;
import net.industrialnexus.machines.machine.storage.BlackHoleLabelBlockEntity;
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
import net.industrialnexus.machines.machine.mob.MobDetectorBlockEntity;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** Tipos de block entity do Industrial Machines. */
public final class IMBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IndustrialMachines.MODID);

    private static final List<RegistryObject<? extends BlockEntityType<? extends MachineBlockEntity>>> MACHINES = new ArrayList<>();

    // ── látex e plástico ──────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<TreeFluidExtractorBlockEntity>> TREE_FLUID_EXTRACTOR =
            machine("tree_fluid_extractor", TreeFluidExtractorBlockEntity::new, IMBlocks.TREE_FLUID_EXTRACTOR);
    public static final RegistryObject<BlockEntityType<LatexProcessingUnitBlockEntity>> LATEX_PROCESSING_UNIT =
            machine("latex_processing_unit", LatexProcessingUnitBlockEntity::new, IMBlocks.LATEX_PROCESSING_UNIT);

    // ── geradores ─────────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<BioreactorBlockEntity>> BIOREACTOR =
            machine("bioreactor", BioreactorBlockEntity::new, IMBlocks.BIOREACTOR);
    public static final RegistryObject<BlockEntityType<BiofuelGeneratorBlockEntity>> BIOFUEL_GENERATOR =
            machine("biofuel_generator", BiofuelGeneratorBlockEntity::new, IMBlocks.BIOFUEL_GENERATOR);
    public static final RegistryObject<BlockEntityType<LavaFabricatorBlockEntity>> LAVA_FABRICATOR =
            machine("lava_fabricator", LavaFabricatorBlockEntity::new, IMBlocks.LAVA_FABRICATOR);
    public static final RegistryObject<BlockEntityType<PetrifiedFuelGeneratorBlockEntity>> PETRIFIED_FUEL_GENERATOR =
            machine("petrified_fuel_generator", PetrifiedFuelGeneratorBlockEntity::new, IMBlocks.PETRIFIED_FUEL_GENERATOR);
    public static final RegistryObject<BlockEntityType<PitifulFuelGeneratorBlockEntity>> PITIFUL_FUEL_GENERATOR =
            machine("pitiful_fuel_generator", PitifulFuelGeneratorBlockEntity::new, IMBlocks.PITIFUL_FUEL_GENERATOR);
    public static final RegistryObject<BlockEntityType<ProteinGeneratorBlockEntity>> PROTEIN_GENERATOR =
            machine("protein_generator", ProteinGeneratorBlockEntity::new, IMBlocks.PROTEIN_GENERATOR);
    public static final RegistryObject<BlockEntityType<ProteinReactorBlockEntity>> PROTEIN_REACTOR =
            machine("protein_reactor", ProteinReactorBlockEntity::new, IMBlocks.PROTEIN_REACTOR);

    // ── plantação ─────────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<CropEnrichMaterialInjectorBlockEntity>> CROP_ENRICH_MATERIAL_INJECTOR =
            machine("crop_enrich_material_injector", CropEnrichMaterialInjectorBlockEntity::new, IMBlocks.CROP_ENRICH_MATERIAL_INJECTOR);
    public static final RegistryObject<BlockEntityType<CropRecolectorBlockEntity>> CROP_RECOLECTOR =
            machine("crop_recolector", CropRecolectorBlockEntity::new, IMBlocks.CROP_RECOLECTOR);
    public static final RegistryObject<BlockEntityType<CropSowerBlockEntity>> CROP_SOWER =
            machine("crop_sower", CropSowerBlockEntity::new, IMBlocks.CROP_SOWER);
    public static final RegistryObject<BlockEntityType<HydratorBlockEntity>> HYDRATOR =
            machine("hydrator", HydratorBlockEntity::new, IMBlocks.HYDRATOR);
    public static final RegistryObject<BlockEntityType<PlantInteractorBlockEntity>> PLANT_INTERACTOR =
            machine("plant_interactor", PlantInteractorBlockEntity::new, IMBlocks.PLANT_INTERACTOR);
    public static final RegistryObject<BlockEntityType<SporesRecreatorBlockEntity>> SPORES_RECREATOR =
            machine("spores_recreator", SporesRecreatorBlockEntity::new, IMBlocks.SPORES_RECREATOR);
    public static final RegistryObject<BlockEntityType<WaterResourcesCollectorBlockEntity>> WATER_RESOURCES_COLLECTOR =
            machine("water_resources_collector", WaterResourcesCollectorBlockEntity::new, IMBlocks.WATER_RESOURCES_COLLECTOR);

    // ── animais e lodo ────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<AnimalByproductRecolectorBlockEntity>> ANIMAL_BYPRODUCT_RECOLECTOR =
            machine("animal_byproduct_recolector", AnimalByproductRecolectorBlockEntity::new, IMBlocks.ANIMAL_BYPRODUCT_RECOLECTOR);
    public static final RegistryObject<BlockEntityType<AnimalGrowthIncreaserBlockEntity>> ANIMAL_GROWTH_INCREASER =
            machine("animal_growth_increaser", AnimalGrowthIncreaserBlockEntity::new, IMBlocks.ANIMAL_GROWTH_INCREASER);
    public static final RegistryObject<BlockEntityType<AnimalIndependenceSelectorBlockEntity>> ANIMAL_INDEPENDENCE_SELECTOR =
            machine("animal_independence_selector", AnimalIndependenceSelectorBlockEntity::new, IMBlocks.ANIMAL_INDEPENDENCE_SELECTOR);
    public static final RegistryObject<BlockEntityType<AnimalResourceHarvesterBlockEntity>> ANIMAL_RESOURCE_HARVESTER =
            machine("animal_resource_harvester", AnimalResourceHarvesterBlockEntity::new, IMBlocks.ANIMAL_RESOURCE_HARVESTER);
    public static final RegistryObject<BlockEntityType<AnimalStockIncreaserBlockEntity>> ANIMAL_STOCK_INCREASER =
            machine("animal_stock_increaser", AnimalStockIncreaserBlockEntity::new, IMBlocks.ANIMAL_STOCK_INCREASER);
    public static final RegistryObject<BlockEntityType<MobSlaughterFactoryBlockEntity>> MOB_SLAUGHTER_FACTORY =
            machine("mob_slaughter_factory", MobSlaughterFactoryBlockEntity::new, IMBlocks.MOB_SLAUGHTER_FACTORY);
    public static final RegistryObject<BlockEntityType<SewageComposterBlockEntity>> SEWAGE_COMPOSTER_SOLIDIFIER =
            machine("sewage_composter_solidifier", SewageComposterBlockEntity::new, IMBlocks.SEWAGE_COMPOSTER_SOLIDIFIER);
    public static final RegistryObject<BlockEntityType<SludgeRefinerBlockEntity>> SLUDGE_REFINER =
            machine("sludge_refiner", SludgeRefinerBlockEntity::new, IMBlocks.SLUDGE_REFINER);

    // ── mobs ──────────────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<MobDetectorBlockEntity>> MOB_DETECTOR =
            machine("mob_detector", MobDetectorBlockEntity::new, IMBlocks.MOB_DETECTOR);
    public static final RegistryObject<BlockEntityType<MobDuplicatorBlockEntity>> MOB_DUPLICATOR =
            machine("mob_duplicator", MobDuplicatorBlockEntity::new, IMBlocks.MOB_DUPLICATOR);
    public static final RegistryObject<BlockEntityType<MobRelocatorBlockEntity>> MOB_RELOCATOR =
            machine("mob_relocator", MobRelocatorBlockEntity::new, IMBlocks.MOB_RELOCATOR);
    public static final RegistryObject<BlockEntityType<VillagerTradeExchangerBlockEntity>> VILLAGER_TRADE_EXCHANGER =
            machine("villager_trade_exchanger", VillagerTradeExchangerBlockEntity::new, IMBlocks.VILLAGER_TRADE_EXCHANGER);
    public static final RegistryObject<BlockEntityType<WitherBuilderBlockEntity>> WITHER_BUILDER =
            machine("wither_builder", WitherBuilderBlockEntity::new, IMBlocks.WITHER_BUILDER);

    // ── magia ─────────────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<EnchantmentAplicatorBlockEntity>> ENCHANTMENT_APLICATOR =
            machine("enchantment_aplicator", EnchantmentAplicatorBlockEntity::new, IMBlocks.ENCHANTMENT_APLICATOR);
    public static final RegistryObject<BlockEntityType<EnchantmentExtractorBlockEntity>> ENCHANTMENT_EXTRACTOR =
            machine("enchantment_extractor", EnchantmentExtractorBlockEntity::new, IMBlocks.ENCHANTMENT_EXTRACTOR);
    public static final RegistryObject<BlockEntityType<EnchantmentInvokerBlockEntity>> ENCHANTMENT_INVOKER =
            machine("enchantment_invoker", EnchantmentInvokerBlockEntity::new, IMBlocks.ENCHANTMENT_INVOKER);
    public static final RegistryObject<BlockEntityType<EnchantmentRefinerBlockEntity>> ENCHANTMENT_REFINER =
            machine("enchantment_refiner", EnchantmentRefinerBlockEntity::new, IMBlocks.ENCHANTMENT_REFINER);
    public static final RegistryObject<BlockEntityType<PotionEnervatorBlockEntity>> POTION_ENERVATOR =
            machine("potion_enervator", PotionEnervatorBlockEntity::new, IMBlocks.POTION_ENERVATOR);
    public static final RegistryObject<BlockEntityType<ResourcefulFurnaceBlockEntity>> RESOURCEFUL_FURNACE =
            machine("resourceful_furnace", ResourcefulFurnaceBlockEntity::new, IMBlocks.RESOURCEFUL_FURNACE);

    // ── processamento ─────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<DyeMixerBlockEntity>> DYE_MIXER =
            machine("dye_mixer", DyeMixerBlockEntity::new, IMBlocks.DYE_MIXER);
    public static final RegistryObject<BlockEntityType<FluidCrafterBlockEntity>> FLUID_CRAFTER =
            machine("fluid_crafter", FluidCrafterBlockEntity::new, IMBlocks.FLUID_CRAFTER);
    public static final RegistryObject<BlockEntityType<FluidDictionaryConverterBlockEntity>> FLUIDDICTIONARY_CONVERTER =
            machine("fluiddictionary_converter", FluidDictionaryConverterBlockEntity::new, IMBlocks.FLUIDDICTIONARY_CONVERTER);
    public static final RegistryObject<BlockEntityType<FrosterBlockEntity>> FROSTER =
            machine("froster", FrosterBlockEntity::new, IMBlocks.FROSTER);
    public static final RegistryObject<BlockEntityType<OreDictionaryConverterBlockEntity>> OREDICTIONARY_CONVERTER =
            machine("oredictionary_converter", OreDictionaryConverterBlockEntity::new, IMBlocks.OREDICTIONARY_CONVERTER);
    public static final RegistryObject<BlockEntityType<WaterCondensatorBlockEntity>> WATER_CONDENSATOR =
            machine("water_condensator", WaterCondensatorBlockEntity::new, IMBlocks.WATER_CONDENSATOR);
    public static final RegistryObject<BlockEntityType<MaterialStoneworkFactoryBlockEntity>> MATERIAL_STONEWORK_FACTORY =
            machine("material_stonework_factory", MaterialStoneworkFactoryBlockEntity::new, IMBlocks.MATERIAL_STONEWORK_FACTORY);

    // ── minério ───────────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<OreWasherBlockEntity>> ORE_WASHER =
            machine("ore_washer", OreWasherBlockEntity::new, IMBlocks.ORE_WASHER);
    public static final RegistryObject<BlockEntityType<OreFermenterBlockEntity>> ORE_FERMENTER =
            machine("ore_fermenter", OreFermenterBlockEntity::new, IMBlocks.ORE_FERMENTER);
    public static final RegistryObject<BlockEntityType<OreSieveBlockEntity>> ORE_SIEVE =
            machine("ore_sieve", OreSieveBlockEntity::new, IMBlocks.ORE_SIEVE);
    public static final RegistryObject<BlockEntityType<OreProcessorBlockEntity>> ORE_PROCESSOR =
            machine("ore_processor", OreProcessorBlockEntity::new, IMBlocks.ORE_PROCESSOR);

    // ── mundo ─────────────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<BlockDestroyerBlockEntity>> BLOCK_DESTROYER =
            machine("block_destroyer", BlockDestroyerBlockEntity::new, IMBlocks.BLOCK_DESTROYER);
    public static final RegistryObject<BlockEntityType<BlockPlacerBlockEntity>> BLOCK_PLACER =
            machine("block_placer", BlockPlacerBlockEntity::new, IMBlocks.BLOCK_PLACER);
    public static final RegistryObject<BlockEntityType<EnergyFieldProviderBlockEntity>> ENERGY_FIELD_PROVIDER =
            machine("energy_field_provider", EnergyFieldProviderBlockEntity::new, IMBlocks.ENERGY_FIELD_PROVIDER);
    public static final RegistryObject<BlockEntityType<FluidPumpBlockEntity>> FLUID_PUMP =
            machine("fluid_pump", FluidPumpBlockEntity::new, IMBlocks.FLUID_PUMP);
    public static final RegistryObject<BlockEntityType<LaserBaseBlockEntity>> LASER_BASE =
            machine("laser_base", LaserBaseBlockEntity::new, IMBlocks.LASER_BASE);
    public static final RegistryObject<BlockEntityType<LaserDrillBlockEntity>> LASER_DRILL =
            machine("laser_drill", LaserDrillBlockEntity::new, IMBlocks.LASER_DRILL);

    // ── armazenamento ─────────────────────────────────────────────────────
    public static final RegistryObject<BlockEntityType<BlackHoleUnitBlockEntity>> BLACK_HOLE_UNIT =
            machine("black_hole_unit", BlackHoleUnitBlockEntity::new, IMBlocks.BLACK_HOLE_UNIT);
    public static final RegistryObject<BlockEntityType<BlackHoleTankBlockEntity>> BLACK_HOLE_TANK =
            machine("black_hole_tank", BlackHoleTankBlockEntity::new, IMBlocks.BLACK_HOLE_TANK);
    public static final RegistryObject<BlockEntityType<BlackHoleControllerBlockEntity>> BLACK_HOLE_CONTROLLER =
            machine("black_hole_controller", BlackHoleControllerBlockEntity::new, IMBlocks.BLACK_HOLE_CONTROLLER);
    public static final RegistryObject<BlockEntityType<ItemSplitterBlockEntity>> ITEM_SPLITTER =
            machine("item_splitter", ItemSplitterBlockEntity::new, IMBlocks.ITEM_SPLITTER);

    // ── esteiras (fora da lista de máquinas: sem energia nem inventário) ──
    public static final RegistryObject<BlockEntityType<ConveyorBlockEntity>> CONVEYOR = BLOCK_ENTITIES.register("conveyor",
            () -> new BlockEntityType<>(ConveyorBlockEntity::new, Set.of(IMBlocks.CONVEYOR.get())));
    /** A etiqueta não é máquina: fica fora da lista de energia e canos. */
    public static final RegistryObject<BlockEntityType<BlackHoleLabelBlockEntity>> BLACK_HOLE_LABEL = BLOCK_ENTITIES.register("black_hole_label",
            () -> new BlockEntityType<>(BlackHoleLabelBlockEntity::new, Set.of(IMBlocks.BLACK_HOLE_LABEL.get())));

    private IMBlockEntities() {}

    private static <T extends MachineBlockEntity> RegistryObject<BlockEntityType<T>> machine(
            String name, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block> block) {
        RegistryObject<BlockEntityType<T>> type = BLOCK_ENTITIES.register(name, () -> new BlockEntityType<>(factory, Set.of(block.get())));
        MACHINES.add(type);
        return type;
    }

    /** Todas as máquinas, para registrar energia, itens e fluidos de uma vez. */
    public static BlockEntityType<?>[] machineTypes() {
        return MACHINES.stream().map(RegistryObject::get).toArray(BlockEntityType<?>[]::new);
    }
}
