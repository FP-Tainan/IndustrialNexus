package net.industrialnexus.storage;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.storage.block.entity.DiskBayBlockEntity;
import net.industrialnexus.storage.block.entity.EnergyCellBlockEntity;
import net.industrialnexus.storage.block.entity.MaterialMachineBlockEntity;
import net.industrialnexus.storage.block.entity.InterfaceBlockEntity;
import net.industrialnexus.storage.block.entity.DiskPortBlockEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity;
import net.industrialnexus.storage.menu.TerminalActionPayload;
import net.industrialnexus.storage.menu.TerminalContentsPayload;
import net.industrialnexus.storage.menu.TerminalFluidPayload;
import net.industrialnexus.storage.network.NetworkFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.industrialnexus.storage.menu.TerminalNoticePayload;
import net.industrialnexus.storage.network.NetworkStorage;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.industrialnexus.storage.registry.ASBlocks;
import net.industrialnexus.storage.registry.ASComponents;
import net.industrialnexus.storage.registry.ASItems;
import net.industrialnexus.storage.registry.ASMenus;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/**
 * Armazenamento Avançado: rede de armazenamento digital. Um controlador alimentado pelo Craft Energy liga baias de
 * discos, terminais e barramentos; os itens moram nos discos e aparecem juntos no terminal.
 *
 * <p>A ideia vem do Applied Energistics 2; o código, os nomes e as texturas daqui são próprios.
 */
public final class AdvancedStorage implements ModInitializer {
    public static final String MODID = "industrialnexus";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.feature.Feature>> FEATURES =
            DeferredRegister.create(Registries.FEATURE_TYPE, MODID);
    public static final RegistryObject<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.feature.Feature>> METEORITE =
            FEATURES.register("meteorite", () -> net.industrialnexus.storage.world.MeteoriteFeature.CODEC);
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("advanced_storage", () -> FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.industrialnexus.advanced_storage"))
            .icon(() -> new ItemStack(ASItems.STORAGE_TERMINAL.get()))
            .displayItems((params, output) -> ASItems.ITEMS.getEntries().forEach(entry -> output.accept(entry.get())))
            .build());

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    @Override
    public void onInitialize() {
        ASComponents.COMPONENTS.register();
        ASBlocks.BLOCKS.register();
        ASItems.ITEMS.register();
        ASBlockEntities.BLOCK_ENTITIES.register();
        ASMenus.MENUS.register();
        TABS.register();
        FEATURES.register();

        // o controlador é o único que pega energia; a baia aceita discos vindos de canos
        CraftEnergyApi.NODE.registerForBlockEntities((blockEntity, face) -> ((NetworkControllerBlockEntity) blockEntity).energyNode(),
                ASBlockEntities.NETWORK_CONTROLLER.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((DiskBayBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.DISK_BAY.get());

        CraftEnergyApi.NODE.registerForBlockEntities((blockEntity, face) -> ((EnergyCellBlockEntity) blockEntity).energyNode(),
                ASBlockEntities.ENERGY_CELL.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((InterfaceBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.NETWORK_INTERFACE.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((DiskPortBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.DISK_PORT.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.PatternProviderBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.PATTERN_PROVIDER.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.TunnelBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.P2P_TUNNEL.get());
        FluidStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.TunnelBlockEntity) blockEntity).fluidTunnel(face),
                ASBlockEntities.P2P_TUNNEL.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.SpatialPortBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.SPATIAL_PORT.get());
        CraftEnergyApi.NODE.registerForBlockEntities((blockEntity, face) -> ((EnergyCellBlockEntity) blockEntity).energyNode(),
                ASBlockEntities.DENSE_ENERGY_CELL.get(), ASBlockEntities.CREATIVE_ENERGY_CELL.get(), ASBlockEntities.ENERGY_ACCEPTOR.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.VibrationChamberBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.VIBRATION_CHAMBER.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.CondenserBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.MATTER_CONDENSER.get());
        // as máquinas de material: energia, e entrada e saída de itens por canos
        CraftEnergyApi.NODE.registerForBlockEntities((blockEntity, face) -> ((MaterialMachineBlockEntity) blockEntity).energyNode(),
                ASBlockEntities.QUARTZ_CHARGER.get(), ASBlockEntities.CIRCUIT_PRESS.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((MaterialMachineBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.QUARTZ_CHARGER.get(), ASBlockEntities.CIRCUIT_PRESS.get());
        FluidStorage.ITEM.registerForItems((stack, context) -> new net.industrialnexus.storage.disk.HeldFluidDiskStorage(context),
                ASItems.PORTABLE_FLUID_DISKS.stream().map(RegistryObject::get).toArray(net.minecraft.world.item.Item[]::new));
        CraftEnergyApi.NODE.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.TunnelBlockEntity) blockEntity).energyTunnel(face),
                ASBlockEntities.P2P_TUNNEL.get());
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.MeteoricChestBlockEntity) blockEntity).itemStorage(face),
                ASBlockEntities.METEORIC_CHEST.get());
        FluidStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((net.industrialnexus.storage.block.entity.MeteoricTankBlockEntity) blockEntity).fluidStorage(face),
                ASBlockEntities.METEORIC_TANK.get());
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, id("resonant_quartz_ore")));
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.LOCAL_MODIFICATIONS,
                ResourceKey.create(Registries.PLACED_FEATURE, id("meteorite")));
        // a porta não tem block entity: cada consulta dos canos ganha uma visão nova da rede
        ItemStorage.SIDED.registerForBlocks((level, pos, state, blockEntity, face) ->
                level instanceof net.minecraft.server.level.ServerLevel serverLevel ? new NetworkStorage(serverLevel, pos) : null,
                ASBlocks.NETWORK_PORT.get());

        PayloadTypeRegistry.clientboundPlay().register(TerminalContentsPayload.TYPE, TerminalContentsPayload.CODEC);
        FluidStorage.SIDED.registerForBlocks((level, pos, state, blockEntity, face) ->
                level instanceof net.minecraft.server.level.ServerLevel serverLevel ? new NetworkFluidStorage(serverLevel, pos) : null,
                ASBlocks.NETWORK_PORT.get());
        PayloadTypeRegistry.serverboundPlay().register(TerminalFluidPayload.TYPE, TerminalFluidPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TerminalFluidPayload.TYPE, (payload, context) -> payload.apply(context.player()));
        PayloadTypeRegistry.clientboundPlay().register(TerminalNoticePayload.TYPE, TerminalNoticePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.storage.menu.PartFacePayload.TYPE, net.industrialnexus.storage.menu.PartFacePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.storage.menu.TerminalQueuePayload.TYPE,
                net.industrialnexus.storage.menu.TerminalQueuePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(TerminalActionPayload.TYPE, TerminalActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TerminalActionPayload.TYPE, (payload, context) -> payload.apply(context.player()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(
                server -> net.industrialnexus.storage.network.StorageNetworks.clear());
        LOGGER.info("Armazenamento Avançado carregado");
    }
}
