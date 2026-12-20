package net.industrialnexus.storage.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.storage.AdvancedStorage;
import net.industrialnexus.storage.block.entity.AssemblerBlockEntity;
import net.industrialnexus.storage.block.entity.DiskBayBlockEntity;
import net.industrialnexus.storage.block.entity.ExportBusBlockEntity;
import net.industrialnexus.storage.block.entity.ImportBusBlockEntity;
import net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity;
import net.industrialnexus.storage.block.entity.EnergyCellBlockEntity;
import net.industrialnexus.storage.block.entity.FluidBusBlockEntity;
import net.industrialnexus.storage.block.entity.LevelEmitterBlockEntity;
import net.industrialnexus.storage.block.entity.MaterialMachineBlockEntity;
import net.industrialnexus.storage.block.entity.InterfaceBlockEntity;
import net.industrialnexus.storage.block.entity.BridgeBlockEntity;
import net.industrialnexus.storage.block.entity.DiskPortBlockEntity;
import net.industrialnexus.storage.block.entity.PatternProviderBlockEntity;
import net.industrialnexus.storage.block.entity.PlaneBlockEntity;
import net.industrialnexus.storage.block.entity.StorageBusBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Set;
import java.util.function.Supplier;

/** Tipos de block entity do Armazenamento Avançado. Todos usam a tela genérica das máquinas. */
public final class ASBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AdvancedStorage.MODID);

    public static final RegistryObject<BlockEntityType<NetworkControllerBlockEntity>> NETWORK_CONTROLLER =
            type("network_controller", NetworkControllerBlockEntity::new, ASBlocks.NETWORK_CONTROLLER);
    public static final RegistryObject<BlockEntityType<DiskBayBlockEntity>> DISK_BAY =
            type("disk_bay", DiskBayBlockEntity::new, ASBlocks.DISK_BAY);
    public static final RegistryObject<BlockEntityType<ImportBusBlockEntity>> IMPORT_BUS =
            type("import_bus", ImportBusBlockEntity::new, ASBlocks.IMPORT_BUS);
    public static final RegistryObject<BlockEntityType<ExportBusBlockEntity>> EXPORT_BUS =
            type("export_bus", ExportBusBlockEntity::new, ASBlocks.EXPORT_BUS);

    public static final RegistryObject<BlockEntityType<AssemblerBlockEntity>> ASSEMBLER =
            type("pattern_assembler", AssemblerBlockEntity::new, ASBlocks.ASSEMBLER);

    public static final RegistryObject<BlockEntityType<StorageBusBlockEntity>> STORAGE_BUS =
            type("storage_bus", StorageBusBlockEntity::new, ASBlocks.STORAGE_BUS);

    public static final RegistryObject<BlockEntityType<LevelEmitterBlockEntity>> LEVEL_EMITTER =
            type("level_emitter", LevelEmitterBlockEntity::new, ASBlocks.LEVEL_EMITTER);
    public static final RegistryObject<BlockEntityType<FluidBusBlockEntity>> FLUID_IMPORT_BUS =
            type("fluid_import_bus", (pos, state) -> new FluidBusBlockEntity(fluidImportBus(), pos, state, true), ASBlocks.FLUID_IMPORT_BUS);
    public static final RegistryObject<BlockEntityType<FluidBusBlockEntity>> FLUID_EXPORT_BUS =
            type("fluid_export_bus", (pos, state) -> new FluidBusBlockEntity(fluidExportBus(), pos, state, false), ASBlocks.FLUID_EXPORT_BUS);
    public static final RegistryObject<BlockEntityType<PlaneBlockEntity>> PLACEMENT_PLANE =
            type("placement_plane", (pos, state) -> new PlaneBlockEntity(placementPlane(), pos, state, true), ASBlocks.PLACEMENT_PLANE);
    public static final RegistryObject<BlockEntityType<PlaneBlockEntity>> BREAKING_PLANE =
            type("breaking_plane", (pos, state) -> new PlaneBlockEntity(breakingPlane(), pos, state, false), ASBlocks.BREAKING_PLANE);
    public static final RegistryObject<BlockEntityType<EnergyCellBlockEntity>> ENERGY_CELL =
            type("network_energy_cell", EnergyCellBlockEntity::new, ASBlocks.ENERGY_CELL);

    public static final RegistryObject<BlockEntityType<PatternProviderBlockEntity>> PATTERN_PROVIDER =
            type("pattern_provider", PatternProviderBlockEntity::new, ASBlocks.PATTERN_PROVIDER);
    public static final RegistryObject<BlockEntityType<InterfaceBlockEntity>> NETWORK_INTERFACE =
            type("network_interface", InterfaceBlockEntity::new, ASBlocks.NETWORK_INTERFACE);
    public static final RegistryObject<BlockEntityType<DiskPortBlockEntity>> DISK_PORT =
            type("disk_io_port", DiskPortBlockEntity::new, ASBlocks.DISK_PORT);
    public static final RegistryObject<BlockEntityType<BridgeBlockEntity>> LONG_RANGE_BRIDGE =
            type("long_range_bridge", BridgeBlockEntity::new, ASBlocks.LONG_RANGE_BRIDGE);
    public static final RegistryObject<BlockEntityType<MaterialMachineBlockEntity>> QUARTZ_CHARGER =
            type("quartz_charger", (pos, state) -> new MaterialMachineBlockEntity(quartzCharger(), pos, state, MaterialMachineBlockEntity.CHARGER), ASBlocks.QUARTZ_CHARGER);
    public static final RegistryObject<BlockEntityType<MaterialMachineBlockEntity>> CIRCUIT_PRESS =
            type("circuit_press", (pos, state) -> new MaterialMachineBlockEntity(circuitPress(), pos, state, MaterialMachineBlockEntity.PRESS), ASBlocks.CIRCUIT_PRESS);

    // os tipos acima se referem a si mesmos na fábrica; estes métodos só adiam a leitura do campo
    private static BlockEntityType<MaterialMachineBlockEntity> quartzCharger() { return QUARTZ_CHARGER.get(); }
    private static BlockEntityType<MaterialMachineBlockEntity> circuitPress() { return CIRCUIT_PRESS.get(); }
    private static BlockEntityType<FluidBusBlockEntity> fluidImportBus() { return FLUID_IMPORT_BUS.get(); }
    private static BlockEntityType<FluidBusBlockEntity> fluidExportBus() { return FLUID_EXPORT_BUS.get(); }
    private static BlockEntityType<PlaneBlockEntity> placementPlane() { return PLACEMENT_PLANE.get(); }
    private static BlockEntityType<PlaneBlockEntity> breakingPlane() { return BREAKING_PLANE.get(); }

    private ASBlockEntities() {}

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.TerminalBlockEntity>> TERMINAL =
            BLOCK_ENTITIES.register("storage_terminal", () -> new BlockEntityType<>(net.industrialnexus.storage.block.entity.TerminalBlockEntity::new,
                    Set.of(ASBlocks.STORAGE_TERMINAL.get(), ASBlocks.CRAFTING_TERMINAL.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.DiskWorkbenchBlockEntity>> DISK_WORKBENCH =
            type("disk_workbench", net.industrialnexus.storage.block.entity.DiskWorkbenchBlockEntity::new, ASBlocks.DISK_WORKBENCH);

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.TunnelBlockEntity>> P2P_TUNNEL =
            type("p2p_tunnel", net.industrialnexus.storage.block.entity.TunnelBlockEntity::new, ASBlocks.P2P_TUNNEL);

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.SpatialPortBlockEntity>> SPATIAL_PORT =
            type("spatial_io_port", net.industrialnexus.storage.block.entity.SpatialPortBlockEntity::new, ASBlocks.SPATIAL_PORT);

    public static final RegistryObject<BlockEntityType<EnergyCellBlockEntity>> DENSE_ENERGY_CELL =
            type("dense_energy_cell", EnergyCellBlockEntity::dense, ASBlocks.DENSE_ENERGY_CELL);
    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.CreativeEnergyCellBlockEntity>> CREATIVE_ENERGY_CELL =
            type("creative_energy_cell", net.industrialnexus.storage.block.entity.CreativeEnergyCellBlockEntity::new, ASBlocks.CREATIVE_ENERGY_CELL);
    public static final RegistryObject<BlockEntityType<EnergyCellBlockEntity>> ENERGY_ACCEPTOR =
            type("energy_acceptor", EnergyCellBlockEntity::acceptor, ASBlocks.ENERGY_ACCEPTOR);
    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.VibrationChamberBlockEntity>> VIBRATION_CHAMBER =
            type("vibration_chamber", net.industrialnexus.storage.block.entity.VibrationChamberBlockEntity::new, ASBlocks.VIBRATION_CHAMBER);
    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.CondenserBlockEntity>> MATTER_CONDENSER =
            type("matter_condenser", net.industrialnexus.storage.block.entity.CondenserBlockEntity::new, ASBlocks.MATTER_CONDENSER);

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.DiskChestBlockEntity>> DISK_CHEST =
            BLOCK_ENTITIES.register("disk_chest", () -> new BlockEntityType<>(net.industrialnexus.storage.block.entity.DiskChestBlockEntity::new, Set.of(ASBlocks.DISK_CHEST.get())));

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.GrowthAcceleratorBlockEntity>> GROWTH_ACCELERATOR =
            type("growth_accelerator", net.industrialnexus.storage.block.entity.GrowthAcceleratorBlockEntity::new, ASBlocks.GROWTH_ACCELERATOR);

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.SpatialAnchorBlockEntity>> SPATIAL_ANCHOR =
            type("spatial_anchor", net.industrialnexus.storage.block.entity.SpatialAnchorBlockEntity::new, ASBlocks.SPATIAL_ANCHOR);
    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity>> STORAGE_MONITOR =
            BLOCK_ENTITIES.register("storage_monitor", () -> new BlockEntityType<>(net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity::new, Set.of(ASBlocks.STORAGE_MONITOR.get(), ASBlocks.CONVERSION_MONITOR.get(), ASBlocks.CRAFTING_MONITOR.get())));

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.CableFacadesBlockEntity>> CABLE_FACADES =
            BLOCK_ENTITIES.register("cable_facades", () -> new BlockEntityType<>(net.industrialnexus.storage.block.entity.CableFacadesBlockEntity::new,
                    Set.of(ASBlocks.DATA_CABLE.get(), ASBlocks.COVERED_CABLE.get(), ASBlocks.DENSE_CABLE.get(), ASBlocks.SMART_CABLE.get(), ASBlocks.DENSE_SMART_CABLE.get())));

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.MeteoricChestBlockEntity>> METEORIC_CHEST =
            BLOCK_ENTITIES.register("meteoric_chest", () -> new BlockEntityType<>(net.industrialnexus.storage.block.entity.MeteoricChestBlockEntity::new,
                    Set.of(ASBlocks.METEORIC_CHEST.get(), ASBlocks.SMOOTH_METEORIC_CHEST.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.MeteoricTankBlockEntity>> METEORIC_TANK =
            type("meteoric_tank", net.industrialnexus.storage.block.entity.MeteoricTankBlockEntity::new, ASBlocks.METEORIC_TANK);

    public static final RegistryObject<BlockEntityType<net.industrialnexus.storage.block.entity.PatternAccessBlockEntity>> PATTERN_ACCESS =
            type("pattern_access_terminal", net.industrialnexus.storage.block.entity.PatternAccessBlockEntity::new, ASBlocks.PATTERN_ACCESS);

    private static <T extends MachineBlockEntity> RegistryObject<BlockEntityType<T>> type(
            String name, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block> block) {
        return BLOCK_ENTITIES.register(name, () -> new BlockEntityType<>(factory, Set.of(block.get())));
    }
}
