package net.industrialnexus.steelworks.registry;

import net.industrialnexus.steelworks.block.entity.ConnectorBlockEntity;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.AlloyKilnBlockEntity;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.block.entity.CraftingTableBlockEntity;
import net.industrialnexus.steelworks.block.entity.CrudeBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.ImprovedBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.PreheaterBlockEntity;
import net.industrialnexus.steelworks.block.entity.BreakerBlockEntity;
import net.industrialnexus.steelworks.block.entity.CapacitorBlockEntity;
import net.industrialnexus.steelworks.block.entity.TransformerBlockEntity;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.block.entity.DynamoBlockEntity;
import net.industrialnexus.steelworks.block.entity.FurnaceHeaterBlockEntity;
import net.industrialnexus.steelworks.block.entity.ThermoelectricBlockEntity;
import net.industrialnexus.steelworks.block.entity.WatermillBlockEntity;
import net.industrialnexus.steelworks.block.entity.WindmillBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Set;

/** Block entities do Steelworks (só os mestres das estruturas). */
public final class SWBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Steelworks.MODID);

    public static final RegistryObject<BlockEntityType<CokeOvenBlockEntity>> COKE_OVEN = BLOCK_ENTITIES.register("coke_oven",
            () -> new BlockEntityType<>(CokeOvenBlockEntity::new, Set.of(SWBlocks.COKE_OVEN.get())));
    public static final RegistryObject<BlockEntityType<CrudeBlastFurnaceBlockEntity>> CRUDE_BLAST_FURNACE = BLOCK_ENTITIES.register("crude_blast_furnace",
            () -> new BlockEntityType<>(CrudeBlastFurnaceBlockEntity::new, Set.of(SWBlocks.CRUDE_BLAST_FURNACE.get())));
    public static final RegistryObject<BlockEntityType<AlloyKilnBlockEntity>> ALLOY_KILN = BLOCK_ENTITIES.register("alloy_kiln",
            () -> new BlockEntityType<>(AlloyKilnBlockEntity::new, Set.of(SWBlocks.ALLOY_KILN.get())));

    public static final RegistryObject<BlockEntityType<ImprovedBlastFurnaceBlockEntity>> IMPROVED_BLAST_FURNACE = BLOCK_ENTITIES.register("improved_blast_furnace",
            () -> new BlockEntityType<>(ImprovedBlastFurnaceBlockEntity::new, Set.of(SWBlocks.IMPROVED_BLAST_FURNACE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.CrusherBlockEntity>> CRUSHER = BLOCK_ENTITIES.register("crusher",
            () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.CrusherBlockEntity::new, Set.of(SWBlocks.CRUSHER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.SheetmetalTankBlockEntity>> SHEETMETAL_TANK =
            BLOCK_ENTITIES.register("sheetmetal_tank", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.SheetmetalTankBlockEntity::new, Set.of(SWBlocks.SHEETMETAL_TANK.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity>> AUTOMATED_WORKBENCH =
            BLOCK_ENTITIES.register("automated_workbench", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity::new, Set.of(SWBlocks.AUTOMATED_WORKBENCH.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity>> SQUEEZER =
            BLOCK_ENTITIES.register("squeezer", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity::new, Set.of(SWBlocks.SQUEEZER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.FermenterBlockEntity>> FERMENTER =
            BLOCK_ENTITIES.register("ethanol_fermenter", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.FermenterBlockEntity::new, Set.of(SWBlocks.FERMENTER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity>> DIESEL_GENERATOR =
            BLOCK_ENTITIES.register("diesel_generator", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity::new, Set.of(SWBlocks.DIESEL_GENERATOR.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity>> BOTTLING_MACHINE =
            BLOCK_ENTITIES.register("bottling_machine", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity::new,
                    Set.of(SWBlocks.BOTTLING_MACHINE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity>> ARC_FURNACE =
            BLOCK_ENTITIES.register("arc_furnace", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity::new,
                    Set.of(SWBlocks.ARC_FURNACE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity>> ASSEMBLER =
            BLOCK_ENTITIES.register("assembler", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity::new,
                    Set.of(SWBlocks.ASSEMBLER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.MixerBlockEntity>> MIXER =
            BLOCK_ENTITIES.register("mixer", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.MixerBlockEntity::new, Set.of(SWBlocks.MIXER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.RefineryBlockEntity>> REFINERY =
            BLOCK_ENTITIES.register("refinery", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.RefineryBlockEntity::new, Set.of(SWBlocks.REFINERY.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.LightningRodBlockEntity>> LIGHTNING_ROD =
            BLOCK_ENTITIES.register("lightning_rod", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.LightningRodBlockEntity::new, Set.of(SWBlocks.LIGHTNING_ROD.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.SawmillBlockEntity>> SAWMILL =
            BLOCK_ENTITIES.register("sawmill", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.SawmillBlockEntity::new, Set.of(SWBlocks.SAWMILL.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity>> METAL_PRESS =
            BLOCK_ENTITIES.register("metal_press", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity::new, Set.of(SWBlocks.METAL_PRESS.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.SiloBlockEntity>> SILO =
            BLOCK_ENTITIES.register("silo", () -> new BlockEntityType<>(
                    net.industrialnexus.steelworks.block.entity.SiloBlockEntity::new, Set.of(SWBlocks.SILO.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity>> EXCAVATOR =
            BLOCK_ENTITIES.register("excavator", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity::new,
                    Set.of(SWBlocks.EXCAVATOR.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity>> RESONANZ_OBSERVER =
            BLOCK_ENTITIES.register("resonanz_observer", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity::new,
                    Set.of(SWBlocks.RESONANZ_OBSERVER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.CrateBlockEntity>> CRATE =
            BLOCK_ENTITIES.register("crate", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.CrateBlockEntity::new,
                    Set.of(SWBlocks.CRATE.get(), SWBlocks.REINFORCED_CRATE.get())));
    /** Fatia 8n: a caixa de ferramentas posta. */
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ToolboxBlockEntity>> TOOLBOX =
            BLOCK_ENTITIES.register("toolbox", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ToolboxBlockEntity::new,
                    Set.of(SWBlocks.TOOLBOX_BLOCK.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.TurntableBlockEntity>> TURNTABLE =
            BLOCK_ENTITIES.register("turntable", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.TurntableBlockEntity::new,
                    Set.of(SWBlocks.TURNTABLE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.SorterBlockEntity>> SORTER =
            BLOCK_ENTITIES.register("sorter", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.SorterBlockEntity::new,
                    Set.of(SWBlocks.SORTER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity>> FLUID_SORTER =
            BLOCK_ENTITIES.register("fluid_sorter", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity::new,
                    Set.of(SWBlocks.FLUID_SORTER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity>> TESLA_COIL =
            BLOCK_ENTITIES.register("large_tesla_coil", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity::new,
                    Set.of(SWBlocks.TESLA_COIL.get())));
    /** Fatia 8p: a torreta lança-químicos. */
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity>> TURRET_CHEM =
            BLOCK_ENTITIES.register("turret_chem", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity::new,
                    Set.of(SWBlocks.TURRET_CHEM.get())));
    /** Fatia 8o: a torreta de balas. */
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity>> TURRET_GUN =
            BLOCK_ENTITIES.register("turret_gun", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity::new,
                    Set.of(SWBlocks.TURRET_GUN.get())));
    /** Fatia 7bl: a cor das faixas das esteiras sem memória própria (a divisora e a extratora estendem esta). */
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.conveyor.ConveyorBlockEntity>> CONVEYOR = BLOCK_ENTITIES.register("conveyor_belt",
            () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.conveyor.ConveyorBlockEntity::new, Set.of(SWBlocks.CONVEYOR_BASIC.get(),
                    SWBlocks.CONVEYOR_REDSTONE.get(), SWBlocks.CONVEYOR_DROPPER.get(), SWBlocks.CONVEYOR_VERTICAL.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.conveyor.SplitterConveyorBlockEntity>> CONVEYOR_SPLITTER =
            BLOCK_ENTITIES.register("conveyor_splitter", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.conveyor.SplitterConveyorBlockEntity::new,
                    Set.of(SWBlocks.CONVEYOR_SPLITTER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlockEntity>> CONVEYOR_EXTRACT =
            BLOCK_ENTITIES.register("conveyor_extract", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlockEntity::new,
                    Set.of(SWBlocks.CONVEYOR_EXTRACT.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.RazorWireBlockEntity>> RAZOR_WIRE =
            BLOCK_ENTITIES.register("razor_wire", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.RazorWireBlockEntity::new,
                    Set.of(SWBlocks.RAZOR_WIRE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.FloodlightBlockEntity>> FLOODLIGHT =
            BLOCK_ENTITIES.register("floodlight", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.FloodlightBlockEntity::new,
                    Set.of(SWBlocks.FLOODLIGHT.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.FakeLightBlockEntity>> FAKE_LIGHT =
            BLOCK_ENTITIES.register("fake_light", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.FakeLightBlockEntity::new,
                    Set.of(SWBlocks.FAKE_LIGHT.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ElectricLanternBlockEntity>> ELECTRIC_LANTERN =
            BLOCK_ENTITIES.register("electric_lantern", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ElectricLanternBlockEntity::new,
                    Set.of(SWBlocks.ELECTRIC_LANTERN.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.SirenBlockEntity>> SIREN =
            BLOCK_ENTITIES.register("siren", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.SirenBlockEntity::new,
                    Set.of(SWBlocks.SIREN.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity>> ELECTROMAGNET =
            BLOCK_ENTITIES.register("electromagnet", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity::new,
                    Set.of(SWBlocks.ELECTROMAGNET.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ChargingStationBlockEntity>> CHARGING_STATION =
            BLOCK_ENTITIES.register("charging_station", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ChargingStationBlockEntity::new,
                    Set.of(SWBlocks.CHARGING_STATION.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.StripCurtainBlockEntity>> STRIP_CURTAIN =
            BLOCK_ENTITIES.register("strip_curtain", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.StripCurtainBlockEntity::new,
                    Set.of(SWBlocks.STRIP_CURTAIN.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity>> ITEM_BATCHER =
            BLOCK_ENTITIES.register("item_batcher", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity::new,
                    Set.of(SWBlocks.ITEM_BATCHER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.FeedthroughBlockEntity>> FEEDTHROUGH =
            BLOCK_ENTITIES.register("feedthrough", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.FeedthroughBlockEntity::new,
                    Set.of(SWBlocks.FEEDTHROUGH.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.ShelfBlockEntity>> SHELF =
            BLOCK_ENTITIES.register("shelf", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.ShelfBlockEntity::new,
                    Set.of(SWBlocks.SHELF.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity>> RADIO_TOWER =
            BLOCK_ENTITIES.register("radio_tower", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity::new,
                    Set.of(SWBlocks.RADIO_TOWER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.BucketWheelBlockEntity>> BUCKET_WHEEL =
            BLOCK_ENTITIES.register("bucket_wheel", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.BucketWheelBlockEntity::new,
                    Set.of(SWBlocks.BUCKET_WHEEL.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.SampleDrillBlockEntity>> SAMPLE_DRILL =
            BLOCK_ENTITIES.register("sample_drill", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.SampleDrillBlockEntity::new,
                    Set.of(SWBlocks.SAMPLE_DRILL.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity>> GARDEN_CLOCHE =
            BLOCK_ENTITIES.register("garden_cloche", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity::new,
                    Set.of(SWBlocks.GARDEN_CLOCHE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.CoresampleBlockEntity>> CORESAMPLE =
            BLOCK_ENTITIES.register("coresample", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.CoresampleBlockEntity::new,
                    Set.of(SWBlocks.CORESAMPLE.get())));
    public static final RegistryObject<BlockEntityType<PreheaterBlockEntity>> BLAST_FURNACE_PREHEATER = BLOCK_ENTITIES.register("blast_furnace_preheater",
            () -> new BlockEntityType<>(PreheaterBlockEntity::new, Set.of(SWBlocks.BLAST_FURNACE_PREHEATER.get())));

    public static final RegistryObject<BlockEntityType<CraftingTableBlockEntity>> ENGINEERS_CRAFTING_TABLE = BLOCK_ENTITIES.register("engineers_crafting_table",
            () -> new BlockEntityType<>(CraftingTableBlockEntity::new, Set.of(SWBlocks.ENGINEERS_CRAFTING_TABLE.get())));
    public static final RegistryObject<BlockEntityType<WorkbenchBlockEntity>> WORKBENCH = BLOCK_ENTITIES.register("engineers_workbench",
            () -> new BlockEntityType<>(WorkbenchBlockEntity::new, Set.of(SWBlocks.ENGINEERS_WORKBENCH.get())));

    public static final RegistryObject<BlockEntityType<ConnectorBlockEntity>> CONNECTOR = BLOCK_ENTITIES.register("connector",
            () -> new BlockEntityType<>(ConnectorBlockEntity::new, SWBlocks.CONNECTORS.values().stream()
                    .map(RegistryObject::get).collect(java.util.stream.Collectors.toUnmodifiableSet())));

    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity>> CONNECTOR_REDSTONE =
            BLOCK_ENTITIES.register("connector_redstone", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity::new,
                    Set.of(SWBlocks.CONNECTOR_REDSTONE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.RedstoneProbeBlockEntity>> CONNECTOR_PROBE =
            BLOCK_ENTITIES.register("connector_probe", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.RedstoneProbeBlockEntity::new,
                    Set.of(SWBlocks.CONNECTOR_PROBE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.RedstoneStateCellBlockEntity>> REDSTONE_STATE_CELL =
            BLOCK_ENTITIES.register("redstone_state_cell", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.RedstoneStateCellBlockEntity::new,
                    Set.of(SWBlocks.REDSTONE_STATE_CELL.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.RedstoneTimerBlockEntity>> REDSTONE_TIMER =
            BLOCK_ENTITIES.register("redstone_timer", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.RedstoneTimerBlockEntity::new,
                    Set.of(SWBlocks.REDSTONE_TIMER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity>> REDSTONE_SWITCHBOARD =
            BLOCK_ENTITIES.register("redstone_switchboard", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity::new,
                    Set.of(SWBlocks.REDSTONE_SWITCHBOARD.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.BundledConnectorBlockEntity>> CONNECTOR_BUNDLED =
            BLOCK_ENTITIES.register("connector_bundled", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.BundledConnectorBlockEntity::new,
                    Set.of(SWBlocks.CONNECTOR_BUNDLED.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.LogicUnitBlockEntity>> LOGIC_UNIT =
            BLOCK_ENTITIES.register("logic_unit", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.LogicUnitBlockEntity::new,
                    Set.of(SWBlocks.LOGIC_UNIT.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity>> MACHINE_INTERFACE =
            BLOCK_ENTITIES.register("machine_interface", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity::new,
                    Set.of(SWBlocks.MACHINE_INTERFACE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity>> CIRCUIT_TABLE =
            BLOCK_ENTITIES.register("circuit_table", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity::new,
                    Set.of(SWBlocks.CIRCUIT_TABLE.get())));

    public static final RegistryObject<BlockEntityType<TransformerBlockEntity>> TRANSFORMER = BLOCK_ENTITIES.register("transformer",
            () -> new BlockEntityType<>(TransformerBlockEntity::new, Set.of(SWBlocks.TRANSFORMER.get(), SWBlocks.TRANSFORMER_HV.get(), SWBlocks.POST_TRANSFORMER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.StructuralArmBlockEntity>> STRUCTURAL_ARM =
            BLOCK_ENTITIES.register("structural_arm", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.StructuralArmBlockEntity::new,
                    Set.of(SWBlocks.STEEL_SLOPE.get(), SWBlocks.ALUMINUM_SLOPE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.BlueprintShelfBlockEntity>> BLUEPRINT_SHELF =
            BLOCK_ENTITIES.register("blueprint_shelf", () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.BlueprintShelfBlockEntity::new,
                    Set.of(SWBlocks.BLUEPRINT_SHELF.get())));
    public static final RegistryObject<BlockEntityType<CapacitorBlockEntity>> CAPACITOR = BLOCK_ENTITIES.register("capacitor",
            () -> new BlockEntityType<>(CapacitorBlockEntity::new, Set.of(SWBlocks.CAPACITOR_LV.get(), SWBlocks.CAPACITOR_MV.get(), SWBlocks.CAPACITOR_HV.get(),
                    SWBlocks.CAPACITOR_CREATIVE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.BarrelBlockEntity>> BARREL = BLOCK_ENTITIES.register("steel_barrel",
            () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.BarrelBlockEntity::new, Set.of(SWBlocks.WOODEN_BARREL.get(), SWBlocks.METAL_BARREL.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.FluidPipeBlockEntity>> FLUID_PIPE = BLOCK_ENTITIES.register("steel_fluid_pipe",
            () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.FluidPipeBlockEntity::new, Set.of(SWBlocks.FLUID_PIPE.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.FluidPumpBlockEntity>> FLUID_PUMP = BLOCK_ENTITIES.register("pressure_pump",
            () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.FluidPumpBlockEntity::new, Set.of(SWBlocks.PRESSURE_PUMP.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.FluidPlacerBlockEntity>> FLUID_PLACER = BLOCK_ENTITIES.register("fluid_placer",
            () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.FluidPlacerBlockEntity::new, Set.of(SWBlocks.FLUID_PLACER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.CurrentTransformerBlockEntity>> CURRENT_TRANSFORMER = BLOCK_ENTITIES.register("current_transformer",
            () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.CurrentTransformerBlockEntity::new, Set.of(SWBlocks.CURRENT_TRANSFORMER.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.steelworks.block.entity.BalloonBlockEntity>> BALLOON = BLOCK_ENTITIES.register("balloon",
            () -> new BlockEntityType<>(net.industrialnexus.steelworks.block.entity.BalloonBlockEntity::new, Set.of(SWBlocks.BALLOON.get())));
    public static final RegistryObject<BlockEntityType<BreakerBlockEntity>> BREAKER = BLOCK_ENTITIES.register("breaker",
            () -> new BlockEntityType<>(BreakerBlockEntity::new, Set.of(SWBlocks.BREAKER_SWITCH.get(), SWBlocks.REDSTONE_BREAKER.get())));

    public static final RegistryObject<BlockEntityType<DynamoBlockEntity>> DYNAMO = BLOCK_ENTITIES.register("dynamo",
            () -> new BlockEntityType<>(DynamoBlockEntity::new, Set.of(SWBlocks.DYNAMO.get())));
    public static final RegistryObject<BlockEntityType<WatermillBlockEntity>> WATERMILL = BLOCK_ENTITIES.register("watermill",
            () -> new BlockEntityType<>(WatermillBlockEntity::new, Set.of(SWBlocks.WATERMILL.get())));
    public static final RegistryObject<BlockEntityType<WindmillBlockEntity>> WINDMILL = BLOCK_ENTITIES.register("windmill",
            () -> new BlockEntityType<>(WindmillBlockEntity::new, Set.of(SWBlocks.WINDMILL.get())));

    public static final RegistryObject<BlockEntityType<ThermoelectricBlockEntity>> THERMOELECTRIC = BLOCK_ENTITIES.register("thermoelectric_generator",
            () -> new BlockEntityType<>(ThermoelectricBlockEntity::new, Set.of(SWBlocks.THERMOELECTRIC_GENERATOR.get())));
    public static final RegistryObject<BlockEntityType<FurnaceHeaterBlockEntity>> FURNACE_HEATER = BLOCK_ENTITIES.register("furnace_heater",
            () -> new BlockEntityType<>(FurnaceHeaterBlockEntity::new, Set.of(SWBlocks.FURNACE_HEATER.get())));

    private SWBlockEntities() {}
}
