package net.industrialnexus.storage.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.machines.machine.IMMachineBlock;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.storage.block.entity.MaterialMachineBlockEntity;
import net.industrialnexus.storage.block.entity.InterfaceBlockEntity;
import net.industrialnexus.storage.block.entity.BridgeBlockEntity;
import net.industrialnexus.storage.block.entity.DiskPortBlockEntity;
import net.industrialnexus.storage.block.entity.PatternProviderBlockEntity;
import net.industrialnexus.storage.AdvancedStorage;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.block.CraftingTerminalBlock;
import net.industrialnexus.storage.block.NetworkPortBlock;
import net.industrialnexus.storage.block.DataCableBlock;
import net.industrialnexus.storage.block.StorageMachineBlock;
import net.industrialnexus.storage.block.StorageTerminalBlock;
import net.industrialnexus.storage.block.WirelessAccessPointBlock;
import net.industrialnexus.storage.block.entity.AssemblerBlockEntity;
import net.industrialnexus.storage.block.entity.DiskBayBlockEntity;
import net.industrialnexus.storage.block.entity.ExportBusBlockEntity;
import net.industrialnexus.storage.block.entity.ImportBusBlockEntity;
import net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity;
import net.industrialnexus.storage.block.LevelEmitterBlock;
import net.industrialnexus.storage.block.entity.EnergyCellBlockEntity;
import net.industrialnexus.storage.block.entity.FluidBusBlockEntity;
import net.industrialnexus.storage.block.entity.LevelEmitterBlockEntity;
import net.industrialnexus.storage.block.entity.PlaneBlockEntity;
import net.industrialnexus.storage.block.entity.StorageBusBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Blocos do Armazenamento Avançado. */
public final class ASBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, AdvancedStorage.MODID);

    /** O coração da rede: recebe energia do Craft Energy e mantém os aparelhos ligados. */
    public static final RegistryObject<StorageMachineBlock> NETWORK_CONTROLLER = machine("network_controller", NetworkControllerBlockEntity::new);
    /** Guarda até dez discos e oferece o conteúdo deles à rede. */
    public static final RegistryObject<StorageMachineBlock> DISK_BAY = machine("disk_bay", DiskBayBlockEntity::new);
    /** Guarda padrões gravados e faz as fabricações pedidas à rede. */
    public static final RegistryObject<StorageMachineBlock> ASSEMBLER = machine("pattern_assembler", AssemblerBlockEntity::new);
    /** Liga blocos de rede que estão longe um do outro. */
    public static final RegistryObject<DataCableBlock> DATA_CABLE = BLOCKS.register("data_cable",
            () -> new DataCableBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("data_cable"))
                    .mapColor(MapColor.COLOR_CYAN).strength(0.5F, 3.0F).sound(BlockSoundSets.METAL).noOcclusion()));
    /** O cabo coberto: os mesmos oito canais, com capa. */
    public static final RegistryObject<DataCableBlock> COVERED_CABLE = BLOCKS.register("covered_data_cable",
            () -> new DataCableBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("covered_data_cable"))
                    .mapColor(MapColor.COLOR_GRAY).strength(0.5F, 3.0F).sound(BlockSoundSets.METAL).noOcclusion(), DataCableBlock.CHANNELS, 4));
    /** O cabo denso: trinta e dois canais, para o tronco da rede. */
    public static final RegistryObject<DataCableBlock> DENSE_CABLE = BLOCKS.register("dense_data_cable",
            () -> new DataCableBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("dense_data_cable"))
                    .mapColor(MapColor.COLOR_GRAY).strength(0.5F, 3.0F).sound(BlockSoundSets.METAL).noOcclusion(), DataCableBlock.DENSE_CHANNELS, 3));
    /** A tela da rede: mostra tudo o que os discos guardam e deixa pôr e tirar. */
    public static final RegistryObject<StorageTerminalBlock> STORAGE_TERMINAL = BLOCKS.register("storage_terminal",
            () -> new StorageTerminalBlock(properties("storage_terminal")));
    /** Abre de longe a tela dos Provedores de Padrões da rede. */
    public static final RegistryObject<StorageMachineBlock> PATTERN_ACCESS = BLOCKS.register("pattern_access_terminal",
            () -> new net.industrialnexus.storage.block.PatternAccessBlock(properties("pattern_access_terminal"), net.industrialnexus.storage.block.entity.PatternAccessBlockEntity::new));
    /** O terminal com uma bancada que se reabastece da rede. */
    public static final RegistryObject<CraftingTerminalBlock> CRAFTING_TERMINAL = BLOCKS.register("crafting_terminal",
            () -> new CraftingTerminalBlock(properties("crafting_terminal")));
    /** Mostra a rede inteira a canos e funis, como um inventário só. */
    public static final RegistryObject<NetworkPortBlock> NETWORK_PORT = BLOCKS.register("network_port",
            () -> new NetworkPortBlock(properties("network_port")));
    /** Atende os terminais sem fio vinculados a ele. */
    public static final RegistryObject<WirelessAccessPointBlock> WIRELESS_ACCESS_POINT = BLOCKS.register("wireless_access_point",
            () -> new WirelessAccessPointBlock(properties("wireless_access_point").noOcclusion()));
    /** Puxa itens do inventário à frente para dentro da rede. */
    /** Leva itens e fluidos direto de uma ponta à outra, por dentro da rede. */
    public static final RegistryObject<BusBlock> P2P_TUNNEL = BLOCKS.register("p2p_tunnel",
            () -> new net.industrialnexus.storage.block.TunnelBlock(properties("p2p_tunnel").lightLevel(state -> state.getValue(net.industrialnexus.storage.block.TunnelBlock.LIGHT)), net.industrialnexus.storage.block.entity.TunnelBlockEntity::new));
    public static final RegistryObject<BusBlock> IMPORT_BUS = BLOCKS.register("import_bus",
            () -> new BusBlock(properties("import_bus"), ImportBusBlockEntity::new));
    /** Empurra os itens escolhidos da rede para o inventário à frente. */
    public static final RegistryObject<BusBlock> EXPORT_BUS = BLOCKS.register("export_bus",
            () -> new BusBlock(properties("export_bus"), ExportBusBlockEntity::new));

    /** Faz o inventário à frente contar como parte da rede. */
    public static final RegistryObject<BusBlock> STORAGE_BUS = BLOCKS.register("storage_bus",
            () -> new BusBlock(properties("storage_bus"), StorageBusBlockEntity::new));

    /** Sinal de redstone enquanto a rede tem o bastante de um item. */
    public static final RegistryObject<LevelEmitterBlock> LEVEL_EMITTER = BLOCKS.register("level_emitter",
            () -> new LevelEmitterBlock(properties("level_emitter"), LevelEmitterBlockEntity::new));
    /** Puxa fluido do tanque à frente para a rede. */
    public static final RegistryObject<BusBlock> FLUID_IMPORT_BUS = BLOCKS.register("fluid_import_bus",
            () -> new BusBlock(properties("fluid_import_bus"), (pos, state) -> new FluidBusBlockEntity(ASBlockEntities.FLUID_IMPORT_BUS.get(), pos, state, true)));
    /** Empurra os fluidos escolhidos da rede para o tanque à frente. */
    public static final RegistryObject<BusBlock> FLUID_EXPORT_BUS = BLOCKS.register("fluid_export_bus",
            () -> new BusBlock(properties("fluid_export_bus"), (pos, state) -> new FluidBusBlockEntity(ASBlockEntities.FLUID_EXPORT_BUS.get(), pos, state, false)));
    /** Põe no mundo, à frente, blocos tirados da rede. */
    public static final RegistryObject<BusBlock> PLACEMENT_PLANE = BLOCKS.register("placement_plane",
            () -> new BusBlock(properties("placement_plane"), (pos, state) -> new PlaneBlockEntity(ASBlockEntities.PLACEMENT_PLANE.get(), pos, state, true)));
    /** Quebra o bloco à frente e guarda na rede o que ele solta. */
    public static final RegistryObject<BusBlock> BREAKING_PLANE = BLOCKS.register("breaking_plane",
            () -> new BusBlock(properties("breaking_plane"), (pos, state) -> new PlaneBlockEntity(ASBlockEntities.BREAKING_PLANE.get(), pos, state, false)));
    /** Reserva de energia a mais para a rede. */
    public static final RegistryObject<StorageMachineBlock> ENERGY_CELL = machine("network_energy_cell", EnergyCellBlockEntity::new);

    /** Manda os ingredientes de um padrão de processamento para a máquina à frente. */
    public static final RegistryObject<BusBlock> PATTERN_PROVIDER = BLOCKS.register("pattern_provider",
            () -> new BusBlock(properties("pattern_provider"), PatternProviderBlockEntity::new, false));
    /** Estoque que canos e máquinas enxergam, mantido e esvaziado pela rede. */
    public static final RegistryObject<StorageMachineBlock> NETWORK_INTERFACE = machine("network_interface", InterfaceBlockEntity::new);

    /** Passa o conteúdo entre um disco avulso e a rede. */
    public static final RegistryObject<StorageMachineBlock> DISK_PORT = machine("disk_io_port", DiskPortBlockEntity::new);
    /** Troca um cubo de blocos do mundo pelo que um Disco Espacial guarda. */
    public static final RegistryObject<StorageMachineBlock> SPATIAL_PORT = machine("spatial_io_port",
            net.industrialnexus.storage.block.entity.SpatialPortBlockEntity::new);
    /** Liga duas partes distantes da rede, por um par de cristais vinculados. */
    public static final RegistryObject<StorageMachineBlock> LONG_RANGE_BRIDGE = machine("long_range_bridge", BridgeBlockEntity::new);

    /** Célula de energia com oito vezes a reserva da comum. */
    public static final RegistryObject<StorageMachineBlock> DENSE_ENERGY_CELL = machine("dense_energy_cell", EnergyCellBlockEntity::dense);
    /** Sempre cheia; só no criativo. */
    public static final RegistryObject<StorageMachineBlock> CREATIVE_ENERGY_CELL = machine("creative_energy_cell", net.industrialnexus.storage.block.entity.CreativeEnergyCellBlockEntity::new);
    /** A entrada de energia da rede, com pouca reserva. */
    public static final RegistryObject<StorageMachineBlock> ENERGY_ACCEPTOR = machine("energy_acceptor", EnergyCellBlockEntity::acceptor);
    /** Vidro de quartzo e a versão que brilha. */
    public static final RegistryObject<Block> QUARTZ_GLASS = BLOCKS.register("quartz_glass",
            () -> new net.minecraft.world.level.block.TransparentBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("quartz_glass"))
                    .strength(0.6F).noOcclusion().isSuffocating((state, level, pos) -> false)));
    public static final RegistryObject<Block> VIBRANT_QUARTZ_GLASS = BLOCKS.register("vibrant_quartz_glass",
            () -> new net.minecraft.world.level.block.TransparentBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("vibrant_quartz_glass"))
                    .strength(0.6F).noOcclusion().lightLevel(state -> 15).isSuffocating((state, level, pos) -> false)));
    /** O monitor que também guarda e tira itens. */
    public static final RegistryObject<net.industrialnexus.storage.block.ConversionMonitorBlock> CONVERSION_MONITOR = BLOCKS.register("conversion_monitor",
            () -> new net.industrialnexus.storage.block.ConversionMonitorBlock(properties("conversion_monitor")));
    /** Solta um pulso de redstone quando a luz do lugar muda. */
    public static final RegistryObject<net.industrialnexus.storage.block.LightDetectorBlock> LIGHT_DETECTOR = BLOCKS.register("light_detector",
            () -> new net.industrialnexus.storage.block.LightDetectorBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("light_detector"))
                    .strength(0.3F).noCollision().noOcclusion()));
    /** Meio bloco de explosivo fraco. */
    public static final RegistryObject<net.industrialnexus.storage.block.TinyTntBlock> TINY_TNT = BLOCKS.register("tiny_tnt",
            () -> new net.industrialnexus.storage.block.TinyTntBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("tiny_tnt"))
                    .instabreak().noOcclusion()));
    /** Baús de 36 espaços, em pedra meteórica bruta e lisa. */
    public static final RegistryObject<net.industrialnexus.storage.block.MeteoricChestBlock> METEORIC_CHEST = BLOCKS.register("meteoric_chest",
            () -> new net.industrialnexus.storage.block.MeteoricChestBlock(properties("meteoric_chest").sound(BlockSoundSets.STONE).noOcclusion()));
    public static final RegistryObject<net.industrialnexus.storage.block.MeteoricChestBlock> SMOOTH_METEORIC_CHEST = BLOCKS.register("smooth_meteoric_chest",
            () -> new net.industrialnexus.storage.block.MeteoricChestBlock(properties("smooth_meteoric_chest").sound(BlockSoundSets.STONE).noOcclusion()));
    /** Tanque de 16 baldes. */
    public static final RegistryObject<IMMachineBlock> METEORIC_TANK = BLOCKS.register("meteoric_tank",
            () -> new IMMachineBlock(properties("meteoric_tank").sound(BlockSoundSets.STONE).noOcclusion(),
                    (pos, state) -> new net.industrialnexus.storage.block.entity.MeteoricTankBlockEntity(pos, state)));
    /** Carrega o Carregador de Quartzo no braço. */
    public static final RegistryObject<net.industrialnexus.storage.block.CrankBlock> CRANK = BLOCKS.register("crank",
            () -> new net.industrialnexus.storage.block.CrankBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("crank"))
                    .strength(0.5F).noOcclusion().sound(BlockSoundSets.WOOD)));
    /** Uma luz pequena presa a uma face. */
    public static final RegistryObject<net.industrialnexus.storage.block.QuartzFixtureBlock> QUARTZ_FIXTURE = BLOCKS.register("quartz_fixture",
            () -> new net.industrialnexus.storage.block.QuartzFixtureBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("quartz_fixture"))
                    .strength(0.3F).noCollision().noOcclusion().lightLevel(state -> 14)));
    /** Queima combustível e alimenta a rede direto. */
    public static final RegistryObject<StorageMachineBlock> VIBRATION_CHAMBER = machine("vibration_chamber", net.industrialnexus.storage.block.entity.VibrationChamberBlockEntity::new);
    /** Some com o que entra; pode render Esferas de Matéria e Singularidades. Não é peça de rede. */
    public static final RegistryObject<IMMachineBlock> MATTER_CONDENSER = BLOCKS.register("matter_condenser",
            () -> new IMMachineBlock(properties("matter_condenser"), (pos, state) -> new net.industrialnexus.storage.block.entity.CondenserBlockEntity(pos, state)));

    /** Como o cabo coberto e o denso, com a pele dos cabos inteligentes. */
    public static final RegistryObject<DataCableBlock> SMART_CABLE = BLOCKS.register("smart_data_cable",
            () -> new DataCableBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("smart_data_cable"))
                    .mapColor(MapColor.COLOR_GRAY).strength(0.5F, 3.0F).sound(BlockSoundSets.METAL).noOcclusion(), DataCableBlock.CHANNELS, 4));
    public static final RegistryObject<DataCableBlock> DENSE_SMART_CABLE = BLOCKS.register("dense_smart_data_cable",
            () -> new DataCableBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("dense_smart_data_cable"))
                    .mapColor(MapColor.COLOR_GRAY).strength(0.5F, 3.0F).sound(BlockSoundSets.METAL).noOcclusion(), DataCableBlock.DENSE_CHANNELS, 3));
    /** Cada um deixa a fila de fabricação fazer mais um passo de bancada por vez. */
    public static final RegistryObject<Block> CRAFTING_COPROCESSOR = BLOCKS.register("crafting_coprocessor",
            () -> new net.industrialnexus.storage.block.NetworkDeviceBlock(properties("crafting_coprocessor")));
    /** A peça base das outras peças de fabricação; sozinha não faz nada. */
    public static final RegistryObject<Block> CRAFTING_UNIT = BLOCKS.register("crafting_unit",
            () -> new net.industrialnexus.storage.block.NetworkDeviceBlock(properties("crafting_unit")));
    /** Cada "k" na rede aumenta a fila do controlador. */
    public static final java.util.List<RegistryObject<net.industrialnexus.storage.block.CraftingStorageBlock>> CRAFTING_STORAGES = java.util.stream.IntStream.of(1, 4, 16, 64, 256)
            .mapToObj(kilo -> BLOCKS.register("crafting_storage_" + kilo + "k",
                    () -> new net.industrialnexus.storage.block.CraftingStorageBlock(properties("crafting_storage_" + kilo + "k"), kilo))).toList();
    /** Mostra o que a fila está fazendo. */
    public static final RegistryObject<net.industrialnexus.storage.block.CraftingMonitorBlock> CRAFTING_MONITOR = BLOCKS.register("crafting_monitor",
            () -> new net.industrialnexus.storage.block.CraftingMonitorBlock(properties("crafting_monitor")));
    /** Pilar Espacial: peça de rede que só enfeita e ilumina; a Porta Espacial daqui não precisa de pilares. */
    public static final RegistryObject<Block> SPATIAL_PYLON = BLOCKS.register("spatial_pylon",
            () -> new net.industrialnexus.storage.block.NetworkDeviceBlock(properties("spatial_pylon").lightLevel(state -> 7)));
    /** Mantém carregado o pedaço de mundo em que está, com a rede ligada. */
    public static final RegistryObject<StorageMachineBlock> SPATIAL_ANCHOR = machine("spatial_anchor", net.industrialnexus.storage.block.entity.SpatialAnchorBlockEntity::new);
    /** Mostra na frente um item e quanto a rede tem dele. */
    public static final RegistryObject<net.industrialnexus.storage.block.StorageMonitorBlock> STORAGE_MONITOR = BLOCKS.register("storage_monitor",
            () -> new net.industrialnexus.storage.block.StorageMonitorBlock(properties("storage_monitor")));
    /** Guarda um disco e mostra o conteúdo dele, sem rede. */
    public static final RegistryObject<net.industrialnexus.storage.block.DiskChestBlock> DISK_CHEST = BLOCKS.register("disk_chest",
            () -> new net.industrialnexus.storage.block.DiskChestBlock(properties("disk_chest")));
    /** Trecho de cabo que só liga com sinal de redstone; a invertida, só sem sinal. */
    public static final RegistryObject<net.industrialnexus.storage.block.ToggleLinkBlock> TOGGLE_LINK = BLOCKS.register("toggle_link",
            () -> new net.industrialnexus.storage.block.ToggleLinkBlock(properties("toggle_link"), false));
    public static final RegistryObject<net.industrialnexus.storage.block.ToggleLinkBlock> INVERTED_TOGGLE_LINK = BLOCKS.register("inverted_toggle_link",
            () -> new net.industrialnexus.storage.block.ToggleLinkBlock(properties("inverted_toggle_link"), true));

    // ── blocos de construção ──────────────────────────────────────────────
    public static final RegistryObject<Block> RESONANT_QUARTZ_BLOCK = BLOCKS.register("resonant_quartz_block",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("resonant_quartz_block"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CUT_RESONANT_QUARTZ = BLOCKS.register("cut_resonant_quartz",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("cut_resonant_quartz"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SMOOTH_RESONANT_QUARTZ = BLOCKS.register("smooth_resonant_quartz",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("smooth_resonant_quartz"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> RESONANT_QUARTZ_BRICKS = BLOCKS.register("resonant_quartz_bricks",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("resonant_quartz_bricks"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CHISELED_RESONANT_QUARTZ = BLOCKS.register("chiseled_resonant_quartz",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("chiseled_resonant_quartz"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> RESONANT_QUARTZ_PILLAR = BLOCKS.register("resonant_quartz_pillar",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("resonant_quartz_pillar"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SIGNAL_CRYSTAL_BLOCK = BLOCKS.register("signal_crystal_block",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("signal_crystal_block"))
                    .mapColor(MapColor.COLOR_PURPLE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> METEORIC_STONE = BLOCKS.register("meteoric_stone",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("meteoric_stone"))
                    .mapColor(MapColor.COLOR_BLACK).strength(3.0F, 30.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SMOOTH_METEORIC_STONE = BLOCKS.register("smooth_meteoric_stone",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("smooth_meteoric_stone"))
                    .mapColor(MapColor.COLOR_BLACK).strength(3.0F, 30.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> METEORIC_STONE_BRICKS = BLOCKS.register("meteoric_stone_bricks",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("meteoric_stone_bricks"))
                    .mapColor(MapColor.COLOR_BLACK).strength(3.0F, 30.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SMALL_METEORIC_STONE_BRICKS = BLOCKS.register("small_meteoric_stone_bricks",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("small_meteoric_stone_bricks"))
                    .mapColor(MapColor.COLOR_BLACK).strength(3.0F, 30.0F).requiresCorrectToolForDrops()));

    /** Faz nascer e crescer brotos de quartzo nas faces livres. */
    public static final RegistryObject<Block> BUDDING_QUARTZ = BLOCKS.register("budding_resonant_quartz",
            () -> new net.industrialnexus.storage.block.BuddingQuartzBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("budding_resonant_quartz"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SMALL_QUARTZ_BUD = BLOCKS.register("small_quartz_bud",
            () -> new net.minecraft.world.level.block.AmethystClusterBlock(3.0F, 4.0F, BlockBehaviour.Properties.of().setId(BLOCKS.key("small_quartz_bud"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F).noOcclusion().forceSolidOn().lightLevel(state -> 1)
                    ));
    public static final RegistryObject<Block> MEDIUM_QUARTZ_BUD = BLOCKS.register("medium_quartz_bud",
            () -> new net.minecraft.world.level.block.AmethystClusterBlock(4.0F, 3.0F, BlockBehaviour.Properties.of().setId(BLOCKS.key("medium_quartz_bud"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F).noOcclusion().forceSolidOn().lightLevel(state -> 2)
                    ));
    public static final RegistryObject<Block> LARGE_QUARTZ_BUD = BLOCKS.register("large_quartz_bud",
            () -> new net.minecraft.world.level.block.AmethystClusterBlock(5.0F, 3.0F, BlockBehaviour.Properties.of().setId(BLOCKS.key("large_quartz_bud"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F).noOcclusion().forceSolidOn().lightLevel(state -> 4)
                    ));
    public static final RegistryObject<Block> QUARTZ_CLUSTER = BLOCKS.register("quartz_cluster",
            () -> new net.minecraft.world.level.block.AmethystClusterBlock(7.0F, 3.0F, BlockBehaviour.Properties.of().setId(BLOCKS.key("quartz_cluster"))
                    .mapColor(MapColor.QUARTZ).strength(1.5F).noOcclusion().forceSolidOn().lightLevel(state -> 5)
                    ));
    /** Apressa os brotadores encostados nele, com a rede ligada. */
    public static final RegistryObject<StorageMachineBlock> GROWTH_ACCELERATOR = machine("growth_accelerator", net.industrialnexus.storage.block.entity.GrowthAcceleratorBlockEntity::new);

    /** As lajes, escadas e muros dos blocos de construção, pelo nome do bloco de origem. */
    public static final java.util.Map<String, RegistryObject<Block>> SHAPES = new java.util.LinkedHashMap<>();

    static {
        for (RegistryObject<Block> base : java.util.List.of(RESONANT_QUARTZ_BLOCK, CUT_RESONANT_QUARTZ, SMOOTH_RESONANT_QUARTZ, RESONANT_QUARTZ_BRICKS, CHISELED_RESONANT_QUARTZ, RESONANT_QUARTZ_PILLAR, SIGNAL_CRYSTAL_BLOCK, METEORIC_STONE, SMOOTH_METEORIC_STONE, METEORIC_STONE_BRICKS, SMALL_METEORIC_STONE_BRICKS)) {
            String name = base.getId().getPath().replaceAll("_block$", "").replaceAll("bricks$", "brick");
            shape(name + "_slab", base, false, net.minecraft.world.level.block.SlabBlock::new);
            shape(name + "_stairs", base, false, properties -> new net.minecraft.world.level.block.StairBlock(base.get().defaultBlockState(), properties) {});
            shape(name + "_wall", base, true, net.minecraft.world.level.block.WallBlock::new);
        }
    }

    private static void shape(String name, RegistryObject<Block> base, boolean solid, java.util.function.Function<BlockBehaviour.Properties, Block> factory) {
        SHAPES.put(name, BLOCKS.register(name, () -> {
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(base.get()).setId(BLOCKS.key(name));
            return factory.apply(solid ? properties.forceSolidOn() : properties);
        }));
    }

    // ── materiais ─────────────────────────────────────────────────────────
    /** O minério da rede: aparece no subsolo do mundo comum e solta quartzo ressonante. */
    public static final RegistryObject<Block> RESONANT_QUARTZ_ORE = BLOCKS.register("resonant_quartz_ore",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("resonant_quartz_ore"))
                    .mapColor(MapColor.STONE).strength(3.0F, 3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> DEEPSLATE_RESONANT_QUARTZ_ORE = BLOCKS.register("deepslate_resonant_quartz_ore",
            () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key("deepslate_resonant_quartz_ore"))
                    .mapColor(MapColor.DEEPSLATE).strength(4.5F, 3.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE)));
    /** Energiza o quartzo ressonante. Não é peça de rede: trabalha sozinho, com energia do Craft Energy. */
    /** Grava as amostras num Disco de Visão. Não faz parte da rede. */
    public static final RegistryObject<IMMachineBlock> DISK_WORKBENCH = BLOCKS.register("disk_workbench",
            () -> new IMMachineBlock(properties("disk_workbench"), (pos, state) ->
                    new net.industrialnexus.storage.block.entity.DiskWorkbenchBlockEntity(pos, state)));
    public static final RegistryObject<IMMachineBlock> QUARTZ_CHARGER = BLOCKS.register("quartz_charger",
            () -> new IMMachineBlock(properties("quartz_charger").noOcclusion(), (pos, state) ->
                    new MaterialMachineBlockEntity(ASBlockEntities.QUARTZ_CHARGER.get(), pos, state, MaterialMachineBlockEntity.CHARGER)));
    /** Prensa os processadores. Também trabalha sozinha. */
    public static final RegistryObject<IMMachineBlock> CIRCUIT_PRESS = BLOCKS.register("circuit_press",
            () -> new IMMachineBlock(properties("circuit_press").noOcclusion(), (pos, state) ->
                    new MaterialMachineBlockEntity(ASBlockEntities.CIRCUIT_PRESS.get(), pos, state, MaterialMachineBlockEntity.PRESS)));

    private ASBlocks() {}

    private static RegistryObject<StorageMachineBlock> machine(String name, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory) {
        return BLOCKS.register(name, () -> new StorageMachineBlock(properties(name), factory));
    }

    private static BlockBehaviour.Properties properties(String name) {
        return BlockBehaviour.Properties.of().setId(BLOCKS.key(name))
                .mapColor(MapColor.METAL).strength(2.0F, 10.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL);
    }
}
