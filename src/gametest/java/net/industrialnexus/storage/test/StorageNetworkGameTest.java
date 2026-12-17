package net.industrialnexus.storage.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.storage.menu.CraftingTerminalMenu;
import net.industrialnexus.storage.block.entity.AssemblerBlockEntity;
import net.industrialnexus.storage.block.LevelEmitterBlock;
import net.industrialnexus.storage.block.CableColor;
import net.industrialnexus.storage.block.entity.EnergyCellBlockEntity;
import net.industrialnexus.storage.block.entity.FluidBusBlockEntity;
import net.industrialnexus.storage.block.entity.LevelEmitterBlockEntity;
import net.industrialnexus.storage.block.entity.MaterialMachineBlockEntity;
import net.industrialnexus.storage.block.entity.InterfaceBlockEntity;
import net.industrialnexus.storage.block.entity.BridgeBlockEntity;
import net.industrialnexus.storage.block.entity.DiskPortBlockEntity;
import net.industrialnexus.storage.item.LinkedCrystalItem;
import net.industrialnexus.storage.registry.ASComponents;
import net.industrialnexus.storage.block.entity.PatternProviderBlockEntity;
import net.industrialnexus.storage.block.entity.PlaneBlockEntity;
import net.industrialnexus.storage.disk.FluidDiskItem;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.Fluids;
import net.industrialnexus.storage.block.entity.StorageBusBlockEntity;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.craft.CraftPlanner;
import net.industrialnexus.storage.craft.Crafting;
import net.industrialnexus.storage.craft.PatternItem;
import net.industrialnexus.storage.menu.WirelessTerminalMenu;
import net.industrialnexus.storage.item.WirelessTerminalItem;
import net.industrialnexus.storage.block.WirelessAccessPointBlock;
import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.block.DataCableBlock;
import net.industrialnexus.storage.block.entity.BusBlockEntity;
import net.industrialnexus.storage.block.entity.DiskBayBlockEntity;
import net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.disk.DiskInventory;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.menu.TerminalActionPayload;
import net.industrialnexus.storage.menu.TerminalMenu;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlocks;
import net.industrialnexus.storage.registry.ASItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Armazenamento Avançado, fatia 1: rede, discos, controlador, barramentos e os cliques do terminal. */
public class StorageNetworkGameTest {
    private static final BlockPos CONTROLLER = new BlockPos(1, 1, 1);
    private static final BlockPos CABLE = new BlockPos(2, 1, 1);
    private static final BlockPos BAY = new BlockPos(3, 1, 1);
    private static final BlockPos BUS = new BlockPos(3, 1, 2);
    private static final BlockPos CHEST = new BlockPos(3, 1, 3);

    /** Controlador, cabo e baia com um disco de 1k; o controlador começa com a reserva cheia. */
    private static DiskBayBlockEntity build(GameTestHelper helper, boolean charged) {
        helper.setBlock(CONTROLLER, ASBlocks.NETWORK_CONTROLLER.get());
        helper.setBlock(CABLE, ASBlocks.DATA_CABLE.get());
        helper.setBlock(BAY, ASBlocks.DISK_BAY.get());
        if (charged) charge(helper, CONTROLLER);
        DiskBayBlockEntity bay = helper.getBlockEntity(BAY, DiskBayBlockEntity.class);
        bay.diskSlots().container().setItem(0, new ItemStack(ASItems.STORAGE_DISK_1K.get()));
        return bay;
    }

    private static void charge(GameTestHelper helper, BlockPos pos) {
        helper.getBlockEntity(pos, NetworkControllerBlockEntity.class).energy().setStored(NetworkControllerBlockEntity.CAPACITY);
    }

    private static StorageNetwork network(GameTestHelper helper) {
        StorageNetwork network = StorageNetworks.find(helper.getLevel(), helper.absolutePos(BAY));
        if (network == null) helper.fail("a baia deveria estar numa rede");
        return network;
    }

    /** Tudo o que a fatia registra existe. */
    @GameTest(maxTicks = 20)
    public void everythingIsRegistered(GameTestHelper helper) {
        for (String name : new String[]{"network_controller", "data_cable", "disk_bay", "storage_terminal", "import_bus", "export_bus", "crafting_terminal", "network_port", "wireless_access_point", "wireless_terminal", "pattern_assembler", "storage_bus", "level_emitter", "fluid_import_bus", "fluid_export_bus", "placement_plane", "breaking_plane", "network_energy_cell", "fluid_disk_1k", "fluid_disk_4k", "fluid_disk_16k", "fluid_disk_64k", "blank_pattern", "crafting_pattern",
                "disk_io_port", "long_range_bridge", "linked_crystal", "pattern_provider", "network_interface", "resonant_quartz_ore", "deepslate_resonant_quartz_ore", "quartz_charger", "circuit_press", "resonant_quartz",
                "charged_resonant_quartz", "signal_crystal", "advanced_processor", "data_processor", "disk_housing", "storage_disk_1k", "storage_disk_4k", "storage_disk_16k", "storage_disk_64k", "storage_disk_256k"}) {
            if (!BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath("industrialnexus", name))) helper.fail("falta o item " + name);
        }
        if (!BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(Identifier.fromNamespaceAndPath("industrialnexus", "advanced_storage"))) {
            helper.fail("falta a aba Armazenamento Avançado");
        }
        helper.succeed();
    }

    /** O que entra pela rede vai parar no disco, e sai de lá na conta certa. */
    @GameTest(maxTicks = 40)
    public void networkStoresInTheDisk(GameTestHelper helper) {
        DiskBayBlockEntity bay = build(helper, true);
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            if (!network.online()) helper.fail("com um controlador carregado a rede deveria estar ligada");
            ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
            long in = network.insert(cobblestone, 100, false);
            if (in != 100) helper.fail("deveriam entrar 100 pedregulhos, entraram " + in);
            DiskContents onDisk = DiskItem.contents(bay.diskSlots().getItem(0));
            if (onDisk.total() != 100) helper.fail("o disco deveria guardar 100, guarda " + onDisk.total());
            long out = network.extract(cobblestone, 40, false);
            if (out != 40) helper.fail("deveriam sair 40, saíram " + out);
            if (network.contents().getOrDefault(cobblestone, 0L) != 60) helper.fail("deveriam sobrar 60 na rede");
            if (network.extract(ItemVariant.of(Items.DIRT), 1, false) != 0) helper.fail("não há terra para tirar");
            helper.succeed();
        });
    }

    /** O cabo liga os dois lados, e tirar o cabo desfaz a rede. */
    @GameTest(maxTicks = 40)
    public void cableJoinsAndSplits(GameTestHelper helper) {
        build(helper, true);
        if (!helper.getBlockState(CABLE).getValue(DataCableBlock.CONNECTIONS.get(Direction.EAST))
                || !helper.getBlockState(CABLE).getValue(DataCableBlock.CONNECTIONS.get(Direction.WEST))) {
            helper.fail("o cabo deveria mostrar ligação para os dois lados");
        }
        helper.runAfterDelay(5, () -> {
            if (!network(helper).online()) helper.fail("ligada pelo cabo, a rede deveria funcionar");
            helper.setBlock(CABLE, Blocks.AIR);
            StorageNetwork alone = network(helper);
            if (alone.valid() || alone.online()) helper.fail("sem o cabo, a baia fica sem controlador");
            if (alone.insert(ItemVariant.of(Items.COBBLESTONE), 1, false) != 0) helper.fail("rede parada não aceita itens");
            helper.succeed();
        });
    }

    /** Sem energia a rede para, e o que está no disco continua lá. */
    @GameTest(maxTicks = 40)
    public void noPowerNoAccess(GameTestHelper helper) {
        DiskBayBlockEntity bay = build(helper, false);
        bay.diskSlots().getItem(0).set(net.industrialnexus.storage.registry.ASComponents.DISK_CONTENTS.get(),
                new DiskContents(java.util.List.of(new DiskContents.Entry(ItemVariant.of(Items.IRON_INGOT), 10))));
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            if (network.online()) helper.fail("sem energia a rede não deveria estar ligada");
            if (network.extract(ItemVariant.of(Items.IRON_INGOT), 10, false) != 0) helper.fail("rede parada não entrega itens");
            if (DiskItem.contents(bay.diskSlots().getItem(0)).total() != 10) helper.fail("o disco deveria continuar com os 10 lingotes");
            helper.succeed();
        });
    }

    /** Dois controladores na mesma rede: ela para. */
    @GameTest(maxTicks = 40)
    public void twoControllersStopTheNetwork(GameTestHelper helper) {
        build(helper, true);
        BlockPos second = BAY.above();
        helper.setBlock(second, ASBlocks.NETWORK_CONTROLLER.get());
        charge(helper, second);
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            if (network.valid() || network.online()) helper.fail("com dois controladores a rede deveria parar");
            helper.succeed();
        });
    }

    /** O controlador gasta a reserva: 200 CW dele, 50 da baia e 25 do disco por tique. */
    @GameTest(maxTicks = 40)
    public void controllerPaysForTheNetwork(GameTestHelper helper) {
        build(helper, true);
        NetworkControllerBlockEntity controller = helper.getBlockEntity(CONTROLLER, NetworkControllerBlockEntity.class);
        helper.runAfterDelay(10, () -> {
            long expected = NetworkControllerBlockEntity.BASE_COST + NetworkControllerBlockEntity.DEVICE_COST + NetworkControllerBlockEntity.DISK_COST;
            if (controller.cost() != expected) helper.fail("o gasto deveria ser " + expected + " CW, é " + controller.cost());
            if (controller.energy().stored() >= NetworkControllerBlockEntity.CAPACITY) helper.fail("a reserva deveria ter baixado");
            helper.succeed();
        });
    }

    /** Um disco de 1k guarda 8.192 itens e 63 tipos, e não aceita outro disco com coisa dentro. */
    @GameTest(maxTicks = 20)
    public void diskLimits(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ASItems.STORAGE_DISK_1K.get());
        DiskInventory disk = new DiskInventory(stack, () -> {});
        long in = disk.insert(ItemVariant.of(Items.STONE), 10_000, false);
        if (in != 8_192) helper.fail("deveriam caber 8.192, couberam " + in);
        if (disk.insert(ItemVariant.of(Items.DIRT), 1, false) != 0) helper.fail("disco cheio não aceita mais nada");
        if (new DiskInventory(stack, () -> {}).total() != 8_192) helper.fail("o conteúdo deveria estar gravado no item");

        DiskInventory types = new DiskInventory(new ItemStack(ASItems.STORAGE_DISK_4K.get()), () -> {});
        int accepted = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            if (types.insert(ItemVariant.of(item), 1, false) == 1) accepted++;
            if (accepted > DiskItem.MAX_TYPES + 5) break;
        }
        if (accepted != DiskItem.MAX_TYPES) helper.fail("deveriam caber 63 tipos, couberam " + accepted);

        DiskBayBlockEntity bay = build(helper, true);
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            if (network.insert(ItemVariant.of(stack), 1, false) != 0) helper.fail("disco com coisa dentro não entra na rede");
            if (network.insert(ItemVariant.of(new ItemStack(ASItems.STORAGE_DISK_4K.get())), 1, false) != 1) helper.fail("disco vazio entra");
            if (bay.diskSlots().getItem(0).isEmpty()) helper.fail("o disco da baia deveria continuar lá");
            helper.succeed();
        });
    }

    /** O barramento de importação esvazia o baú para dentro da rede. */
    @GameTest(maxTicks = 100)
    public void importBusEmptiesTheChest(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(BUS, ASBlocks.IMPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        helper.setBlock(CHEST, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 32));
        chest.setItem(5, new ItemStack(Items.REDSTONE, 16));
        helper.succeedWhen(() -> {
            if (!chest.isEmpty()) helper.fail("o baú ainda tem itens");
            var contents = network(helper).contents();
            if (contents.getOrDefault(ItemVariant.of(Items.IRON_INGOT), 0L) != 32) helper.fail("faltam os 32 lingotes na rede");
            if (contents.getOrDefault(ItemVariant.of(Items.REDSTONE), 0L) != 16) helper.fail("faltam os 16 de redstone na rede");
        });
    }

    /** Com a Melhoria de Velocidade II, o barramento de importação leva o baú inteiro em poucos passos. */
    @GameTest(maxTicks = 60)
    public void speedUpgradeMakesTheBusFaster(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(BUS, ASBlocks.IMPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        helper.setBlock(CHEST, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
        for (int slot = 0; slot < 8; slot++) chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        BusBlockEntity bus = helper.getBlockEntity(BUS, BusBlockEntity.class);
        ItemStack upgrade = new ItemStack(net.industrialnexus.machines.registry.IMItems.SPEED_UPGRADE_2.get());
        if (!bus.canInstallAddon(upgrade)) helper.fail("o barramento deveria aceitar a melhoria de velocidade");
        if (bus.perStep() != BusBlockEntity.PER_STEP) helper.fail("sem melhoria, o passo é o de sempre");
        bus.addons().setItem(0, upgrade);
        if (bus.perStep() != 16L * BusBlockEntity.PER_STEP) helper.fail("a melhoria II deveria dar 16 vezes por passo");
        // sem a melhoria, dois passos levariam no máximo 128
        helper.runAfterDelay(5 + 2 * BusBlockEntity.INTERVAL + 2, () -> {
            long stored = network(helper).count(ItemVariant.of(Items.COBBLESTONE));
            if (stored != 512 || !chest.isEmpty()) helper.fail("os 512 pedregulhos já deveriam estar na rede, há " + stored);
            helper.succeed();
        });
    }

    /** Com o Cartão de Redstone o barramento espera o sinal; com o de Capacidade a segunda fileira passa a valer. */
    @GameTest(maxTicks = 100)
    public void redstoneAndCapacityCards(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(BUS, ASBlocks.IMPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        helper.setBlock(CHEST, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 32));
        BusBlockEntity bus = helper.getBlockEntity(BUS, BusBlockEntity.class);
        bus.addons().setItem(0, new ItemStack(ASItems.REDSTONE_CARD.get()));
        if (bus.canInstallAddon(new ItemStack(ASItems.REDSTONE_CARD.get()))) helper.fail("um cartão de cada tipo só");
        if (bus.canInstallAddon(new ItemStack(ASItems.INVERTER_CARD.get()))) helper.fail("o inversor não é do barramento de importação");
        // amostra na segunda fileira: sem o cartão de capacidade não conta, e o filtro vazio deixa tudo passar
        bus.filterSlots().container().setItem(12, new ItemStack(Items.DIRT));
        if (!bus.passes(ItemVariant.of(Items.COBBLESTONE))) helper.fail("sem o cartão de capacidade a segunda fileira não deveria valer");
        bus.addons().setItem(1, new ItemStack(ASItems.CAPACITY_CARD.get()));
        if (bus.passes(ItemVariant.of(Items.COBBLESTONE))) helper.fail("com o cartão de capacidade a amostra de terra deveria barrar o pedregulho");
        bus.addons().setItem(1, ItemStack.EMPTY);
        helper.runAfterDelay(3 * BusBlockEntity.INTERVAL, () -> {
            if (network(helper).count(ItemVariant.of(Items.COBBLESTONE)) != 0) helper.fail("sem sinal, o barramento não deveria puxar");
            helper.setBlock(BUS.above(), Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(2 * BusBlockEntity.INTERVAL + 2, () -> {
                if (network(helper).count(ItemVariant.of(Items.COBBLESTONE)) != 32) helper.fail("com sinal, os 32 pedregulhos deveriam ter ido");
                helper.succeed();
            });
        });
    }

    /** O Cartão Inversor faz o barramento de armazenamento recusar as amostras; o Difuso casa itens gastos. */
    @GameTest(maxTicks = 40)
    public void inverterAndFuzzyCards(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(BUS, ASBlocks.STORAGE_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        BusBlockEntity bus = helper.getBlockEntity(BUS, BusBlockEntity.class);
        bus.filterSlots().container().setItem(0, new ItemStack(Items.IRON_PICKAXE));
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamageValue(40);
        if (bus.passes(ItemVariant.of(worn))) helper.fail("sem o cartão difuso, a picareta gasta não casa com a amostra");
        bus.addons().setItem(0, new ItemStack(ASItems.FUZZY_CARD.get()));
        if (!bus.passes(ItemVariant.of(worn))) helper.fail("com o cartão difuso, a picareta gasta deveria casar");
        if (bus.passes(ItemVariant.of(Items.DIRT))) helper.fail("terra não está no filtro");
        bus.addons().setItem(1, new ItemStack(ASItems.INVERTER_CARD.get()));
        if (bus.passes(ItemVariant.of(worn)) || !bus.passes(ItemVariant.of(Items.DIRT))) helper.fail("com o inversor, o filtro deveria trocar de lado");
        helper.succeed();
    }

    /** O disco portátil guarda e devolve pelo terminal que ele mesmo abre, sem rede. */
    @GameTest
    public void portableDiskStoresWithoutANetwork(GameTestHelper helper) {
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack disk = new ItemStack(ASItems.PORTABLE_DISK_1K.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, disk);
        player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 64));
        net.industrialnexus.storage.menu.PortableDiskMenu menu =
                new net.industrialnexus.storage.menu.PortableDiskMenu(1, player.getInventory(), net.minecraft.world.InteractionHand.MAIN_HAND);
        if (!menu.stillValid(player)) helper.fail("com o disco na mão o terminal deveria ficar aberto");
        menu.quickMoveStack(player, 0);
        if (!player.getInventory().getItem(9).isEmpty()) helper.fail("o pedregulho deveria ter ido para o disco");
        if (net.industrialnexus.storage.disk.DiskItem.contents(disk).total() != 64) helper.fail("o disco deveria guardar 64");
        // o próprio disco não entra nele (está na casa 0 da barra, que é a casa 27 do menu)
        menu.quickMoveStack(player, 27);
        if (player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND) != disk) helper.fail("o disco não pode entrar nele mesmo");
        long capacity = ((net.industrialnexus.storage.disk.DiskItem) disk.getItem()).capacity();
        if (capacity != net.industrialnexus.storage.disk.DiskItem.ITEMS_PER_KILO / 2) helper.fail("o portátil guarda a metade de um disco comum");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (menu.stillValid(player)) helper.fail("sem o disco na mão o terminal deveria fechar");
        helper.succeed();
    }

    /** O cartão de memória leva o filtro de um barramento para outro. */
    @GameTest
    public void memoryCardCopiesTheFilter(GameTestHelper helper) {
        helper.setBlock(BUS, ASBlocks.IMPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        helper.setBlock(BUS.above(), ASBlocks.EXPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        BusBlockEntity from = helper.getBlockEntity(BUS, BusBlockEntity.class);
        BusBlockEntity to = helper.getBlockEntity(BUS.above(), BusBlockEntity.class);
        from.filterSlots().container().setItem(2, new ItemStack(Items.DIAMOND));
        from.filterSlots().container().setItem(11, new ItemStack(Items.DIRT));
        to.filterSlots().container().setItem(0, new ItemStack(Items.STICK));
        ItemStack card = new ItemStack(ASItems.MEMORY_CARD.get());
        if (net.industrialnexus.storage.item.MemoryCardItem.paste(card, to)) helper.fail("cartão vazio não cola nada");
        net.industrialnexus.storage.item.MemoryCardItem.copy(card, from);
        if (!net.industrialnexus.storage.item.MemoryCardItem.paste(card, to)) helper.fail("o cartão gravado deveria colar");
        if (!to.filterSlots().getItem(0).isEmpty() || !to.filterSlots().getItem(2).is(Items.DIAMOND) || !to.filterSlots().getItem(11).is(Items.DIRT)) {
            helper.fail("o filtro de destino deveria ficar igual ao copiado");
        }
        helper.succeed();
    }

    /** A bancada grava as amostras no disco de visão, e o terminal com o disco no painel mostra só elas. */
    @GameTest
    public void viewDiskFiltersTheTerminal(GameTestHelper helper) {
        helper.setBlock(BUS, ASBlocks.DISK_WORKBENCH.get());
        helper.setBlock(BUS.above(), ASBlocks.STORAGE_TERMINAL.get());
        net.industrialnexus.storage.block.entity.DiskWorkbenchBlockEntity bench =
                helper.getBlockEntity(BUS, net.industrialnexus.storage.block.entity.DiskWorkbenchBlockEntity.class);
        if (bench.write()) helper.fail("sem disco não há o que gravar");
        ItemStack disk = new ItemStack(ASItems.VIEW_DISK.get());
        bench.diskSlot().container().setItem(0, disk);
        bench.sampleSlots().container().setItem(0, new ItemStack(Items.COBBLESTONE));
        bench.sampleSlots().container().setItem(9, new ItemStack(Items.IRON_PICKAXE));
        if (!bench.write()) helper.fail("com disco a bancada deveria gravar");
        if (net.industrialnexus.storage.item.ViewDiskItem.samples(disk).size() != 2) helper.fail("o disco deveria ter duas amostras");

        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        net.industrialnexus.storage.menu.TerminalMenu menu =
                new net.industrialnexus.storage.menu.TerminalMenu(1, player.getInventory(), helper.absolutePos(BUS.above()));
        if (menu.viewSlots() != 5) helper.fail("o terminal de bloco deveria ter cinco casas de disco de visão");
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamageValue(30);
        java.util.Map<ItemVariant, Long> contents = new java.util.LinkedHashMap<>();
        contents.put(ItemVariant.of(Items.COBBLESTONE), 10L);
        contents.put(ItemVariant.of(Items.DIRT), 20L);
        contents.put(ItemVariant.of(worn), 1L);
        if (menu.visible(contents).size() != 3) helper.fail("sem disco no painel a grade mostra tudo");
        helper.getBlockEntity(BUS.above(), net.industrialnexus.storage.block.entity.TerminalBlockEntity.class).views().setItem(2, disk);
        java.util.Map<ItemVariant, Long> shown = menu.visible(contents);
        if (shown.size() != 2 || shown.containsKey(ItemVariant.of(Items.DIRT))) helper.fail("com o disco, só pedregulho e picareta deveriam aparecer");
        helper.succeed();
    }

    /** Dez aparelhos atrás de um cabo fino: dois ficam sem canal; com o cabo denso, nenhum. */
    @GameTest
    public void cablesLimitChannels(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ASBlocks.NETWORK_CONTROLLER.get());
        helper.setBlock(CABLE, ASBlocks.DATA_CABLE.get());
        java.util.List<BlockPos> devices = new java.util.ArrayList<>();
        for (int y = 1; y <= 3; y++) for (int z = 1; z <= 3; z++) devices.add(new BlockPos(3, y, z));
        devices.add(new BlockPos(4, 1, 1));
        for (BlockPos pos : devices) helper.setBlock(pos, ASBlocks.NETWORK_INTERFACE.get());
        StorageNetwork thin = StorageNetworks.of(helper.getLevel()).at(helper.absolutePos(CONTROLLER));
        if (thin == null || thin.unchanneled().size() != 2) helper.fail("com o cabo fino, dois dos dez aparelhos deveriam ficar sem canal");
        BlockPos left = thin.unchanneled().iterator().next();
        if (StorageNetworks.find(helper.getLevel(), left) != null) helper.fail("aparelho sem canal não deveria achar a rede");
        if (StorageNetworks.find(helper.getLevel(), helper.absolutePos(BAY)) == null) helper.fail("o aparelho encostado no cabo tem canal");
        helper.setBlock(CABLE, ASBlocks.DENSE_CABLE.get());
        StorageNetwork dense = StorageNetworks.of(helper.getLevel()).at(helper.absolutePos(CONTROLLER));
        if (dense == null || !dense.unchanneled().isEmpty()) helper.fail("com o cabo denso, todos deveriam ter canal");
        helper.succeed();
    }

    /** O que entra no túnel de entrada sai no baú à frente do túnel de saída, sem tocar nos discos. */
    @GameTest
    public void tunnelCarriesItemsAcross(GameTestHelper helper) {
        build(helper, true);
        BlockPos in = BAY.above();
        BlockPos out = BUS;
        helper.setBlock(in, ASBlocks.P2P_TUNNEL.get().defaultBlockState().setValue(BusBlock.FACING, Direction.UP));
        helper.setBlock(out, ASBlocks.P2P_TUNNEL.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        helper.setBlock(CHEST, Blocks.CHEST);
        net.industrialnexus.storage.block.entity.TunnelBlockEntity entry =
                helper.getBlockEntity(in, net.industrialnexus.storage.block.entity.TunnelBlockEntity.class);
        net.industrialnexus.storage.block.entity.TunnelBlockEntity exit =
                helper.getBlockEntity(out, net.industrialnexus.storage.block.entity.TunnelBlockEntity.class);
        if (entry.itemStorage(Direction.UP) != null) helper.fail("túnel sem vínculo não tem boca");
        entry.link(77, false);
        exit.link(77, true);
        if (entry.itemStorage(Direction.NORTH) != null || exit.itemStorage(Direction.SOUTH) != null) helper.fail("só a frente da entrada tem boca");
        helper.runAfterDelay(3, () -> {
            net.fabricmc.fabric.api.transfer.v1.storage.Storage<ItemVariant> mouth = entry.itemStorage(Direction.UP);
            try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                if (mouth.insert(ItemVariant.of(Items.GOLD_INGOT), 40, transaction) != 40) helper.fail("os 40 lingotes deveriam passar");
                transaction.commit();
            }
            if (helper.getBlockEntity(CHEST, ChestBlockEntity.class).countItem(Items.GOLD_INGOT) != 40) helper.fail("os lingotes deveriam estar no baú da saída");
            if (network(helper).count(ItemVariant.of(Items.GOLD_INGOT)) != 0) helper.fail("o túnel não passa pelos discos");
            helper.succeed();
        });
    }

    /** A porta espacial leva o cubo para o disco (com o que o baú guardava) e traz de volta na segunda troca. */
    @GameTest
    public void spatialPortSwapsARegion(GameTestHelper helper) {
        build(helper, true);
        BlockPos port = BAY.above();
        // virada para dentro da área da prova (para fora há o bloco da própria prova, que é inquebrável)
        helper.setBlock(port, ASBlocks.SPATIAL_PORT.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        net.industrialnexus.storage.block.entity.SpatialPortBlockEntity entity =
                helper.getBlockEntity(port, net.industrialnexus.storage.block.entity.SpatialPortBlockEntity.class);
        if (entity.trigger() != net.industrialnexus.storage.block.entity.SpatialPortBlockEntity.STATUS_NO_DISK) helper.fail("sem disco não há troca");
        ItemStack disk = new ItemStack(ASItems.SPATIAL_DISK_2.get());
        entity.inputSlot().container().setItem(0, disk);
        BlockPos corner = entity.corner(2);
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        level.setBlockAndUpdate(corner, Blocks.CHEST.defaultBlockState());
        ((ChestBlockEntity) level.getBlockEntity(corner)).setItem(4, new ItemStack(Items.DIAMOND, 7));
        level.setBlockAndUpdate(corner.above(), Blocks.GOLD_BLOCK.defaultBlockState());
        helper.runAfterDelay(3, () -> {
            int first = entity.trigger();
            if (first != net.industrialnexus.storage.block.entity.SpatialPortBlockEntity.STATUS_DONE) helper.fail("a troca deveria acontecer, deu estado " + first);
            if (!level.getBlockState(corner).isAir() || !level.getBlockState(corner.above()).isAir()) helper.fail("o cubo deveria ter ficado vazio");
            if (!level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(corner).inflate(3)).isEmpty()) {
                helper.fail("nada deveria cair no chão");
            }
            ItemStack out = entity.outputSlot().getItem(0);
            if (out != disk || net.industrialnexus.storage.spatial.SpatialDiskItem.stored(out) != 2) helper.fail("o disco deveria sair com dois blocos guardados");
            if (entity.trigger() != net.industrialnexus.storage.block.entity.SpatialPortBlockEntity.STATUS_NO_DISK) helper.fail("disco na saída não dispara de novo");
            entity.outputSlot().container().setItem(0, ItemStack.EMPTY);
            entity.inputSlot().container().setItem(0, out);
            if (entity.trigger() != net.industrialnexus.storage.block.entity.SpatialPortBlockEntity.STATUS_DONE) helper.fail("a segunda troca deveria acontecer");
            if (!level.getBlockState(corner.above()).is(Blocks.GOLD_BLOCK)) helper.fail("o bloco de ouro deveria ter voltado");
            if (!(level.getBlockEntity(corner) instanceof ChestBlockEntity chest) || chest.getItem(4).getCount() != 7) {
                helper.fail("o baú deveria ter voltado com os 7 diamantes");
            }
            if (net.industrialnexus.storage.spatial.SpatialDiskItem.stored(out) != 0) helper.fail("depois de devolver, o disco fica vazio");
            level.setBlockAndUpdate(corner, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(corner.above(), Blocks.AIR.defaultBlockState());
            helper.succeed();
        });
    }

    /** A câmara de vibração queima carvão e liga uma rede que não tinha energia. */
    @GameTest
    public void vibrationChamberPowersTheNetwork(GameTestHelper helper) {
        build(helper, false);
        BlockPos chamber = BAY.above();
        helper.setBlock(chamber, ASBlocks.VIBRATION_CHAMBER.get());
        net.industrialnexus.storage.block.entity.VibrationChamberBlockEntity entity = helper.getBlockEntity(chamber, net.industrialnexus.storage.block.entity.VibrationChamberBlockEntity.class);
        entity.fuelSlot().container().setItem(0, new ItemStack(Items.COAL, 2));
        helper.runAfterDelay(20, () -> {
            if (!entity.burning()) helper.fail("a câmara deveria estar queimando");
            if (entity.fuelSlot().getItem(0).getCount() != 1) helper.fail("um carvão por vez");
            if (!network(helper).online()) helper.fail("a rede deveria ligar com a energia da câmara");
            helper.succeed();
        });
    }

    /** O condensador some com os itens e solta uma esfera a cada 256. */
    @GameTest
    public void condenserMakesMatterBalls(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ASBlocks.MATTER_CONDENSER.get());
        net.industrialnexus.storage.block.entity.CondenserBlockEntity entity = helper.getBlockEntity(pos, net.industrialnexus.storage.block.entity.CondenserBlockEntity.class);
        entity.inputSlot().container().setItem(0, new ItemStack(Items.COBBLESTONE, 64));
        entity.serverTick();
        if (!entity.inputSlot().getItem(0).isEmpty() || !entity.outputSlot().getItem(0).isEmpty()) helper.fail("no modo lixeira só some");
        entity.setMode(net.industrialnexus.storage.block.entity.CondenserBlockEntity.MATTER_BALL);
        for (int i = 0; i < 9; i++) {
            entity.inputSlot().container().setItem(0, new ItemStack(Items.COBBLESTONE, 64));
            entity.serverTick();
        }
        ItemStack out = entity.outputSlot().getItem(0);
        if (!out.is(ASItems.MATTER_BALL.get()) || out.getCount() != 2) helper.fail("576 itens deveriam dar duas esferas, deu " + out);
        helper.succeed();
    }

    /** A chave de rede só deixa a baia na rede do controlador com sinal de redstone. */
    @GameTest
    public void toggleLinkCutsTheNetwork(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(CABLE, ASBlocks.TOGGLE_LINK.get());
        helper.runAfterDelay(3, () -> {
            if (network(helper).members().contains(helper.absolutePos(CONTROLLER))) helper.fail("sem sinal a chave corta a rede");
            helper.setBlock(CABLE.above(), Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(3, () -> {
                if (!network(helper).members().contains(helper.absolutePos(CONTROLLER))) helper.fail("com sinal a chave liga a baia");
                helper.succeed();
            });
        });
    }

    /** O sinal de redstone na frente da entrada sai pela frente da saída. */
    @GameTest
    public void tunnelCarriesRedstone(GameTestHelper helper) {
        build(helper, true);
        BlockPos in = BAY.above();
        helper.setBlock(in, ASBlocks.P2P_TUNNEL.get().defaultBlockState().setValue(BusBlock.FACING, Direction.UP));
        helper.setBlock(BUS, ASBlocks.P2P_TUNNEL.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        net.industrialnexus.storage.block.entity.TunnelBlockEntity entry = helper.getBlockEntity(in, net.industrialnexus.storage.block.entity.TunnelBlockEntity.class);
        net.industrialnexus.storage.block.entity.TunnelBlockEntity exit = helper.getBlockEntity(BUS, net.industrialnexus.storage.block.entity.TunnelBlockEntity.class);
        entry.link(91, false);
        exit.link(91, true);
        helper.setBlock(CHEST, Blocks.REDSTONE_LAMP);
        helper.runAfterDelay(5, () -> {
            if (exit.emitted() != 0) helper.fail("sem sinal na entrada a saída fica apagada");
            helper.setBlock(in.above(), Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(5, () -> {
                if (exit.emitted() != 15) helper.fail("a saída deveria soltar 15, soltou " + exit.emitted());
                if (!helper.getBlockState(CHEST).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT)) helper.fail("a lâmpada à frente da saída deveria acender");
                helper.succeed();
            });
        });
    }

    /** O baú de disco mostra e mexe no disco que guarda. */
    @GameTest
    public void diskChestOpensItsDisk(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ASBlocks.DISK_CHEST.get());
        net.industrialnexus.storage.block.entity.DiskChestBlockEntity chest = helper.getBlockEntity(pos, net.industrialnexus.storage.block.entity.DiskChestBlockEntity.class);
        ItemStack disk = new ItemStack(ASItems.STORAGE_DISK_1K.get());
        new net.industrialnexus.storage.disk.DiskInventory(disk, () -> {}).insert(ItemVariant.of(Items.IRON_INGOT), 30, false);
        chest.setDisk(disk);
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        net.industrialnexus.storage.menu.DiskChestMenu menu = new net.industrialnexus.storage.menu.DiskChestMenu(1, player.getInventory(), chest);
        chest.setDisk(ItemStack.EMPTY);
        if (menu.stillValid(player)) helper.fail("sem o disco o menu fecha");
        if (new net.industrialnexus.storage.disk.DiskInventory(disk, () -> {}).amount(ItemVariant.of(Items.IRON_INGOT)) != 30) helper.fail("o disco guarda os 30 lingotes");
        helper.succeed();
    }

    /** O brotador faz nascer o broto e o leva até o aglomerado; o acelerador só trabalha com rede. */
    @GameTest
    public void buddingQuartzGrowsACluster(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ASBlocks.BUDDING_QUARTZ.get());
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(pos);
        for (int i = 0; i < 4; i++) {
            if (!net.industrialnexus.storage.block.BuddingQuartzBlock.grow(level, absolute, Direction.UP)) helper.fail("deveria crescer no passo " + i);
        }
        if (!helper.getBlockState(pos.above()).is(ASBlocks.QUARTZ_CLUSTER.get())) helper.fail("quatro passos dão um aglomerado");
        if (net.industrialnexus.storage.block.BuddingQuartzBlock.grow(level, absolute, Direction.UP)) helper.fail("o aglomerado não cresce mais");
        helper.setBlock(pos.north(), ASBlocks.GROWTH_ACCELERATOR.get());
        net.industrialnexus.storage.block.entity.GrowthAcceleratorBlockEntity accelerator = helper.getBlockEntity(pos.north(), net.industrialnexus.storage.block.entity.GrowthAcceleratorBlockEntity.class);
        if (accelerator.pulse(level) != -1) helper.fail("sem rede o acelerador não trabalha");
        helper.succeed();
    }

    /** O manipulador de entropia esfria a pedra e assa a areia. */
    @GameTest
    public void entropyManipulatorHeatsAndCools(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        helper.setBlock(pos, Blocks.STONE);
        if (!net.industrialnexus.storage.item.EntropyManipulatorItem.apply(level, helper.absolutePos(pos), Direction.UP, false)) helper.fail("a pedra deveria esfriar");
        if (!helper.getBlockState(pos).is(Blocks.COBBLESTONE)) helper.fail("pedra fria vira pedregulho");
        if (!net.industrialnexus.storage.item.EntropyManipulatorItem.apply(level, helper.absolutePos(pos), Direction.UP, true)) helper.fail("o pedregulho deveria assar");
        if (!helper.getBlockState(pos).is(Blocks.STONE)) helper.fail("pedregulho quente vira pedra");
        helper.setBlock(pos, Blocks.ICE);
        net.industrialnexus.storage.item.EntropyManipulatorItem.apply(level, helper.absolutePos(pos), Direction.UP, true);
        if (!helper.getBlockState(pos).is(Blocks.WATER)) helper.fail("gelo quente vira água");
        helper.setBlock(pos, Blocks.AIR);
        helper.succeed();
    }

    /** O armazenamento de fabricação aumenta a fila; o monitor de fabricação não tem amostra para escolher. */
    @GameTest
    public void craftingStorageRaisesTheQueue(GameTestHelper helper) {
        build(helper, true);
        BlockPos monitorPos = BAY.above();
        helper.setBlock(BUS, ASBlocks.CRAFTING_STORAGES.get(1).get());
        helper.setBlock(monitorPos, ASBlocks.CRAFTING_MONITOR.get());
        net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity monitor = helper.getBlockEntity(monitorPos, net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity.class);
        helper.runAfterDelay(3, () -> {
            StorageNetwork network = network(helper);
            if (network.craftStorage() != 4) helper.fail("um armazenamento 4k soma 4, somou " + network.craftStorage());
            net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity controller =
                    (net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity) helper.getLevel().getBlockEntity(network.controllers().get(0));
            int wanted = 4 * net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity.STEPS_PER_KILO;
            if (controller.queueLimit() != wanted) helper.fail("a fila deveria caber " + wanted + ", cabe " + controller.queueLimit());
            if (network.cpus().size() != 1 || network.cpus().get(0).kilo() != 4) helper.fail("armazenamento e monitor não encostados: uma CPU de 4k, achou " + network.cpus());
            monitor.refresh();
            if (!monitor.sample().isEmpty() || monitor.amount() != -1) helper.fail("sem fila o monitor de fabricação fica vazio");
            helper.succeed();
        });
    }

    /** O terminal de acesso lista os provedores da rede e libera a tela do provedor só para quem abriu por ele. */
    @GameTest
    public void patternAccessListsProviders(GameTestHelper helper) {
        build(helper, true);
        BlockPos accessPos = BAY.above();
        helper.setBlock(BUS, ASBlocks.PATTERN_PROVIDER.get());
        helper.setBlock(accessPos, ASBlocks.PATTERN_ACCESS.get());
        helper.runAfterDelay(3, () -> {
            var access = (net.industrialnexus.storage.block.entity.PatternAccessBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(accessPos));
            access.refresh();
            if (access.providers().size() != 1 || !access.providers().get(0).equals(helper.absolutePos(BUS))) helper.fail("deveria listar o provedor da rede");
            // a grade: sem provedor na linha o espaço recusa; com ele, o padrão posto ali vai parar no provedor
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            var menu = new net.industrialnexus.storage.menu.PatternAccessMenu(0, player.getInventory(), access);
            ItemStack smelt = new ItemStack(ASItems.CRAFTING_PATTERN.get());
            smelt.set(ASComponents.PATTERN.get(), new CraftPattern(List.of(new CraftPattern.Cell(0, ItemVariant.of(Items.COBBLESTONE))), new DiskContents.Entry(ItemVariant.of(Items.STONE), 1), true));
            if (menu.count() != 1) helper.fail("a grade deveria contar um provedor");
            if (menu.getSlot(0).mayPlace(smelt)) helper.fail("linha sem provedor não aceita padrão");
            menu.clickMenuButton(player, net.industrialnexus.storage.menu.PatternAccessMenu.button(0, 0));
            if (!menu.getSlot(0).mayPlace(smelt)) helper.fail("com o provedor na linha o espaço aceita o padrão de processamento");
            menu.getSlot(0).set(smelt);
            var provider = (PatternProviderBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BUS));
            if (provider.patternSlots().getItem(0).isEmpty()) helper.fail("o padrão posto na grade deveria estar no provedor");
            player.discard();
            helper.succeed();
        });
    }

    /** A faca corta bloco de quartzo em quatro cristais; o túnel só tem nó elétrico na frente, e ele muda com o papel. */
    @GameTest
    public void knifeCutsAndTunnelHasAPowerNode(GameTestHelper helper) {
        ItemStack cut = net.industrialnexus.storage.item.CuttingKnifeItem.cut(ASBlocks.RESONANT_QUARTZ_BLOCK.get().defaultBlockState());
        if (!cut.is(ASItems.RESONANT_QUARTZ.get()) || cut.getCount() != 4) helper.fail("o bloco de quartzo ressonante vira quatro cristais");
        if (!net.industrialnexus.storage.item.CuttingKnifeItem.cut(Blocks.STONE.defaultBlockState()).isEmpty()) helper.fail("pedra a faca não corta");
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ASBlocks.P2P_TUNNEL.get());
        var tunnel = (net.industrialnexus.storage.block.entity.TunnelBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        Direction facing = helper.getBlockState(pos).getValue(net.industrialnexus.storage.block.BusBlock.FACING);
        if (tunnel.energyTunnel(facing) != tunnel.powerIn()) helper.fail("a entrada recebe energia pela frente");
        if (tunnel.energyTunnel(facing.getOpposite()) != null) helper.fail("atrás não há nó elétrico");
        tunnel.link(7, true);
        if (tunnel.energyTunnel(facing) != tunnel.powerOut()) helper.fail("a saída entrega energia pela frente");
        helper.succeed();
    }

    /** A fachada cola numa face do cabo, uma por face, engrossa a forma dele e sai devolvendo a aparência. */
    @GameTest
    public void cableHoldsThinFacades(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ASBlocks.DATA_CABLE.get());
        BlockPos real = helper.absolutePos(pos);
        if (!(helper.getLevel().getBlockEntity(real) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity facades)) {
            helper.fail("todo cabo guarda as fachadas dele");
            return;
        }
        double before = helper.getLevel().getBlockState(real).getShape(helper.getLevel(), real).bounds().getXsize();
        if (!facades.attach(Direction.NORTH, Blocks.BRICKS.defaultBlockState())) helper.fail("a face livre aceita a fachada");
        if (facades.attach(Direction.NORTH, Blocks.STONE.defaultBlockState())) helper.fail("só cabe uma fachada por face");
        if (!facades.attach(Direction.UP, Blocks.GLASS.defaultBlockState())) helper.fail("outra face aceita outra fachada");
        double after = helper.getLevel().getBlockState(real).getShape(helper.getLevel(), real).bounds().getXsize();
        if (before >= 1 || after != 1) helper.fail("com fachada a forma do cabo ocupa a face inteira: " + before + " -> " + after);
        var back = facades.remove(Direction.NORTH);
        if (back == null || !back.is(Blocks.BRICKS)) helper.fail("tirar devolve a aparência");
        if (facades.look(Direction.UP) == null || facades.look(Direction.NORTH) != null) helper.fail("a outra face continua com a dela");
        helper.succeed();
    }

    /** Um cabo segura duas peças: o barramento de armazenamento preso nele mostra o baú à rede, e cada peça é um aparelho. */
    @GameTest(maxTicks = 60)
    public void cableHostsTwoParts(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(BUS, ASBlocks.DATA_CABLE.get());
        helper.setBlock(CHEST, Blocks.CHEST);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(CHEST));
        chest.setItem(0, new ItemStack(Items.DIAMOND, 5));
        var host = (net.industrialnexus.storage.block.entity.CableFacadesBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BUS));
        int before = network(helper).devices();
        var storageBus = net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.partState(ASBlocks.STORAGE_BUS.get(), Direction.SOUTH);
        var importBus = net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.partState(ASBlocks.IMPORT_BUS.get(), Direction.UP);
        if (net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.partState(ASBlocks.STORAGE_TERMINAL.get(), Direction.UP) != null) helper.fail("terminal não vai na face de cima");
        if (net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.partState(ASBlocks.NETWORK_CONTROLLER.get(), Direction.UP) != null) helper.fail("controlador não é peça");
        if (!host.attachPart(Direction.SOUTH, storageBus) || !host.attachPart(Direction.UP, importBus)) helper.fail("duas faces livres aceitam duas peças");
        if (host.attachPart(Direction.SOUTH, importBus)) helper.fail("só cabe uma peça por face");
        if (host.attach(Direction.UP, Blocks.BRICKS.defaultBlockState())) helper.fail("face com peça não aceita fachada");
        helper.runAfterDelay(20, () -> {
            StorageNetwork network = network(helper);
            if (network.devices() != before + 2) helper.fail("as duas peças são dois aparelhos: " + before + " -> " + network.devices());
            if (network.count(ItemVariant.of(Items.DIAMOND)) != 5) helper.fail("o barramento preso ao cabo deveria mostrar os 5 diamantes do baú, mostrou " + network.count(ItemVariant.of(Items.DIAMOND)));
            // salvar e ler de volta: as peças voltam com o cabo
            net.minecraft.nbt.CompoundTag tag = host.saveWithoutMetadata(helper.getLevel().registryAccess());
            var copy = new net.industrialnexus.storage.block.entity.CableFacadesBlockEntity(host.getBlockPos(), host.getBlockState());
            copy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
            copy.setLevel(helper.getLevel());
            if (copy.partCount() != 2 || !(copy.part(Direction.SOUTH) instanceof net.industrialnexus.storage.block.entity.StorageBusBlockEntity)) helper.fail("as peças deveriam voltar do disco");
            if (!host.removePart(Direction.UP) || host.partCount() != 1) helper.fail("soltar tira só aquela peça");
            helper.succeed();
        });
    }

    /** O monitor conta o item da amostra na rede; o coprocessador dá um passo a mais; a âncora prende o chunk. */
    @GameTest
    public void monitorCoprocessorAndAnchor(GameTestHelper helper) {
        build(helper, true);
        BlockPos monitorPos = BAY.above();
        BlockPos anchorPos = BAY.above(2);
        helper.setBlock(monitorPos, ASBlocks.STORAGE_MONITOR.get());
        helper.setBlock(BUS, ASBlocks.CRAFTING_COPROCESSOR.get());
        helper.setBlock(anchorPos, ASBlocks.SPATIAL_ANCHOR.get());
        net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity monitor = helper.getBlockEntity(monitorPos, net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity.class);
        net.industrialnexus.storage.block.entity.SpatialAnchorBlockEntity anchor = helper.getBlockEntity(anchorPos, net.industrialnexus.storage.block.entity.SpatialAnchorBlockEntity.class);
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        long chunk = net.minecraft.world.level.ChunkPos.containing(helper.absolutePos(anchorPos)).pack();
        boolean before = level.getForceLoadedChunks().contains(chunk);
        helper.runAfterDelay(3, () -> {
            StorageNetwork network = network(helper);
            if (network.craftSteps() != 1) helper.fail("um coprocessador dá um passo, deu " + network.craftSteps());
            network.insert(ItemVariant.of(Items.EMERALD), 23, false);
            monitor.setSample(new ItemStack(Items.EMERALD, 5));
            monitor.refresh();
            if (monitor.amount() != 23) helper.fail("o monitor deveria contar 23, contou " + monitor.amount());
            if (monitor.sample().getCount() != 1) helper.fail("a amostra é um item só");
            anchor.refresh();
            if (!anchor.holding() || !level.getForceLoadedChunks().contains(chunk)) helper.fail("a âncora deveria prender o chunk");
            if (!before) level.setChunkForced(net.minecraft.world.level.ChunkPos.containing(helper.absolutePos(anchorPos)).x(),
                    net.minecraft.world.level.ChunkPos.containing(helper.absolutePos(anchorPos)).z(), false);
            helper.setBlock(anchorPos, Blocks.AIR);
            helper.succeed();
        });
    }

    /** O meteorito é uma bola de pedra meteórica com o brotador no miolo; a feature está nos dados do mundo. */
    @GameTest
    public void meteoriteHasABuddingCore(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(6, 9, 6));
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(7);
        int radius = 3 + net.minecraft.util.RandomSource.create(7).nextInt(2);
        if (!new net.industrialnexus.storage.world.MeteoriteFeature().build(level, random, origin)) helper.fail("o meteorito deveria ser montado");
        BlockPos center = net.industrialnexus.storage.world.MeteoriteFeature.center(origin, radius);
        if (!level.getBlockState(center).is(ASBlocks.BUDDING_QUARTZ.get())) helper.fail("o miolo é o brotador");
        if (!level.getBlockState(center.above()).is(ASBlocks.RESONANT_QUARTZ_BLOCK.get())) helper.fail("em volta do miolo, blocos de quartzo");
        if (!level.getBlockState(center.above(radius)).is(ASBlocks.METEORIC_STONE.get())) helper.fail("a casca é pedra meteórica");
        if (level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE)
                .get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.PLACED_FEATURE, net.industrialnexus.storage.AdvancedStorage.id("meteorite"))).isEmpty()) {
            helper.fail("o meteorito deveria estar nos dados de geração");
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }

    /** O canhão acerta a criatura à frente; o aplicador roda as cores e pinta o cabo. */
    @GameTest
    public void cannonAndApplicator(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        net.minecraft.world.entity.animal.cow.Cow shooter = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.COW, new BlockPos(1, 1, 1));
        net.minecraft.world.entity.animal.cow.Cow target = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.COW, new BlockPos(1, 1, 5));
        shooter.setYRot(0);
        shooter.setXRot(0);
        float before = target.getHealth();
        if (net.industrialnexus.storage.item.MatterCannonItem.fire(level, shooter) != target) helper.fail("o disparo deveria acertar a vaca à frente");
        if (target.getHealth() >= before) helper.fail("a vaca deveria perder vida");
        ItemStack applicator = new ItemStack(ASItems.COLOR_APPLICATOR.get());
        if (net.industrialnexus.storage.item.ColorApplicatorItem.color(applicator) != net.industrialnexus.storage.block.CableColor.NONE) helper.fail("começa em limpar");
        if (net.industrialnexus.storage.item.ColorApplicatorItem.cycle(applicator) != net.industrialnexus.storage.block.CableColor.WHITE) helper.fail("a segunda da roda é o branco");
        shooter.discard();
        target.discard();
        helper.succeed();
    }

    /** A célula criativa se enche sozinha; a luminária cai sem apoio; a picareta do Nether é uma picareta. */
    @GameTest
    public void creativeCellFixtureAndNetherTools(GameTestHelper helper) {
        BlockPos cell = new BlockPos(1, 1, 1);
        BlockPos base = new BlockPos(3, 1, 3);
        helper.setBlock(cell, ASBlocks.CREATIVE_ENERGY_CELL.get());
        helper.setBlock(base, Blocks.STONE);
        helper.setBlock(base.above(), ASBlocks.QUARTZ_FIXTURE.get());
        if (!new ItemStack(ASItems.NETHER_QUARTZ_PICKAXE.get()).is(net.minecraft.tags.ItemTags.PICKAXES)) helper.fail("a picareta do Nether deveria estar na etiqueta de picaretas");
        if (net.industrialnexus.storage.block.entity.EnergyCellBlockEntity.acceptor(helper.absolutePos(cell), ASBlocks.ENERGY_ACCEPTOR.get().defaultBlockState())
                .energy().capacity() * 10 != net.industrialnexus.storage.block.entity.EnergyCellBlockEntity.CAPACITY) helper.fail("o receptor guarda um décimo");
        helper.runAfterDelay(5, () -> {
            net.industrialnexus.storage.block.entity.EnergyCellBlockEntity entity =
                    (net.industrialnexus.storage.block.entity.EnergyCellBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(cell));
            if (entity.energy().stored() != entity.energy().capacity()) helper.fail("a célula criativa deveria estar cheia");
            if (!helper.getBlockState(base.above()).is(ASBlocks.QUARTZ_FIXTURE.get())) helper.fail("a luminária deveria ficar sobre a pedra");
            helper.setBlock(base, Blocks.AIR);
            helper.runAfterDelay(3, () -> {
                if (!helper.getBlockState(base.above()).isAir()) helper.fail("sem apoio a luminária deveria cair");
                helper.succeed();
            });
        });
    }

    /** O detector pulsa quando a luz muda; a TNT minúscula some dois segundos depois de acesa. */
    @GameTest(maxTicks = 80)
    public void lightDetectorAndTinyTnt(GameTestHelper helper) {
        BlockPos base = new BlockPos(1, 1, 1);
        BlockPos tnt = new BlockPos(5, 1, 5);
        helper.setBlock(base, Blocks.STONE);
        helper.setBlock(base.east(), Blocks.GLOWSTONE);
        helper.setBlock(base.above(), ASBlocks.LIGHT_DETECTOR.get());
        helper.setBlock(tnt, ASBlocks.TINY_TNT.get());
        if (!net.industrialnexus.storage.block.TinyTntBlock.ignite(helper.getLevel(), helper.absolutePos(tnt))) helper.fail("a TNT deveria acender");
        if (net.industrialnexus.storage.block.TinyTntBlock.ignite(helper.getLevel(), helper.absolutePos(tnt))) helper.fail("acesa, não acende de novo");
        if (!new ItemStack(ASItems.SIGNAL_PICKAXE.get()).is(net.minecraft.tags.ItemTags.PICKAXES)) helper.fail("a picareta de cristal de sinal deveria estar na etiqueta");
        helper.runAfterDelay(15, () -> {
            if (!helper.getBlockState(base.above()).getValue(net.industrialnexus.storage.block.LightDetectorBlock.POWERED)) helper.fail("com a luz nova o detector deveria pulsar");
            helper.runAfterDelay(12, () -> {
                if (helper.getBlockState(base.above()).getValue(net.industrialnexus.storage.block.LightDetectorBlock.POWERED)) helper.fail("o pulso deveria acabar");
                helper.runAfterDelay(20, () -> {
                    if (!helper.getBlockState(tnt).isAir()) helper.fail("a TNT minúscula deveria ter explodido");
                    helper.succeed();
                });
            });
        });
    }

    /** O baú meteórico tem 36 espaços e aceita itens por fora; o tanque guarda 16 baldes de um fluido. */
    @GameTest
    public void meteoricChestAndTank(GameTestHelper helper) {
        BlockPos chest = new BlockPos(1, 1, 1);
        BlockPos tank = new BlockPos(3, 1, 1);
        helper.setBlock(chest, ASBlocks.SMOOTH_METEORIC_CHEST.get());
        helper.setBlock(tank, ASBlocks.METEORIC_TANK.get());
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        var items = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, helper.absolutePos(chest), Direction.UP);
        var fluids = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(level, helper.absolutePos(tank), Direction.UP);
        if (items == null || fluids == null) helper.fail("baú e tanque deveriam aceitar canos");
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long stored = items.insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.COBBLESTONE), 64L * 40, transaction);
            if (stored != 64L * 36) helper.fail("o baú guarda 36 pilhas, guardou " + stored);
            long water = fluids.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                    20 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, transaction);
            if (water != 16 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET) helper.fail("o tanque guarda 16 baldes");
            if (fluids.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.LAVA),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, transaction) != 0) helper.fail("um fluido só");
        }
        helper.succeed();
    }

    /** O disco portátil de fluidos enche e esvazia como recipiente, e guarda metade do disco comum. */
    @GameTest
    public void portableFluidDiskIsAContainer(GameTestHelper helper) {
        net.minecraft.world.SimpleContainer hand = new net.minecraft.world.SimpleContainer(1);
        hand.setItem(0, new ItemStack(ASItems.PORTABLE_FLUID_DISKS.get(0).get()));
        var context = net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofSingleSlot(
                net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage.of(hand, null).getSlot(0));
        var storage = context.find(net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM);
        if (storage == null) helper.fail("o disco portátil deveria ser um recipiente de fluidos");
        var water = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        long bucket = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET;
        long half = ASItems.FLUID_DISK_1K.get().capacity() / 2;
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            if (storage.insert(water, 3 * bucket, transaction) != 3 * bucket) helper.fail("deveriam entrar três baldes");
        }
        if (!net.industrialnexus.storage.disk.FluidDiskItem.contents(hand.getItem(0)).entries().isEmpty()) helper.fail("transação abortada não muda o disco");
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            if (storage.insert(water, half + bucket, transaction) != half) helper.fail("o portátil guarda metade do disco comum");
            if (storage.extract(water, bucket, transaction) != bucket) helper.fail("deveria sair um balde");
            transaction.commit();
        }
        var entries = net.industrialnexus.storage.disk.FluidDiskItem.contents(hand.getItem(0)).entries();
        if (entries.size() != 1 || entries.get(0).amount() != half - bucket) helper.fail("o disco deveria ficar com a conta certa");
        helper.succeed();
    }

    /** A manivela põe energia no carregador em que está presa, e só nele. */
    @GameTest
    public void crankChargesTheCharger(GameTestHelper helper) {
        BlockPos charger = new BlockPos(1, 1, 1);
        BlockPos stone = new BlockPos(3, 1, 1);
        helper.setBlock(charger, ASBlocks.QUARTZ_CHARGER.get());
        helper.setBlock(charger.above(), ASBlocks.CRANK.get());
        helper.setBlock(stone, Blocks.STONE);
        helper.setBlock(stone.above(), ASBlocks.CRANK.get());
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        var machine = (net.industrialnexus.storage.block.entity.MaterialMachineBlockEntity) level.getBlockEntity(helper.absolutePos(charger));
        long before = machine.energy().stored();
        if (!net.industrialnexus.storage.block.CrankBlock.turn(level, helper.absolutePos(charger.above()))) helper.fail("o giro deveria carregar o carregador");
        if (machine.energy().stored() <= before) helper.fail("o carregador deveria ganhar energia");
        if (net.industrialnexus.storage.block.CrankBlock.turn(level, helper.absolutePos(stone.above()))) helper.fail("na pedra a manivela gira à toa");
        helper.succeed();
    }

    /** A bússola acha o meteorito anotado mais perto e dá o rumo certo. */
    @GameTest
    public void compassFindsTheNearestMeteorite(GameTestHelper helper) {
        BlockPos here = helper.absolutePos(new BlockPos(1, 1, 1));
        var store = net.industrialnexus.storage.world.MeteoriteStore.of(helper.getLevel());
        BlockPos near = here.offset(40, 0, -40);
        store.add(near);
        store.add(here.offset(900, 0, 0));
        net.industrialnexus.storage.world.MeteoriteStore.queue(here.offset(0, 0, 700));
        if (!near.equals(net.industrialnexus.storage.world.MeteoriteStore.of(helper.getLevel()).nearest(here, 2048))) helper.fail("o mais perto é o de 40 blocos");
        if (store.nearest(here, 20) != null) helper.fail("fora do alcance não acha nada");
        if (store.nearest(here.offset(0, 0, 690), 64) == null) helper.fail("o da fila deveria ter entrado na lista");
        if (!"ne".equals(net.industrialnexus.storage.item.MeteoriteCompassItem.heading(here, near))) helper.fail("leste e norte é nordeste");
        if (!"s".equals(net.industrialnexus.storage.item.MeteoriteCompassItem.heading(here, here.south(50)))) helper.fail("+z é sul");
        if (!"w".equals(net.industrialnexus.storage.item.MeteoriteCompassItem.heading(here, here.west(50)))) helper.fail("-x é oeste");
        helper.succeed();
    }

    /** A chave vira a frente do barramento para a direção seguinte. */
    @GameTest
    public void wrenchTurnsTheBus(GameTestHelper helper) {
        helper.setBlock(BUS, ASBlocks.IMPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        Direction expected = net.industrialnexus.storage.item.QuartzWrenchItem.next(Direction.SOUTH);
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack wrench = new ItemStack(ASItems.QUARTZ_WRENCH.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, wrench);
        BlockPos absolute = helper.absolutePos(BUS);
        wrench.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
        helper.assertBlockProperty(BUS, BusBlock.FACING, expected);
        helper.succeed();
    }

    /** O barramento de exportação manda só o que está no filtro. */
    @GameTest(maxTicks = 100)
    public void exportBusSendsOnlyTheFilter(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(BUS, ASBlocks.EXPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        helper.setBlock(CHEST, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
        helper.getBlockEntity(BUS, BusBlockEntity.class).filterSlots().container().setItem(0, new ItemStack(Items.GOLD_INGOT));
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            if (network.insert(ItemVariant.of(Items.GOLD_INGOT), 20, false) != 20) helper.fail("o ouro deveria entrar na rede");
            if (network.insert(ItemVariant.of(Items.DIRT), 20, false) != 20) helper.fail("a terra deveria entrar na rede");
        });
        helper.succeedWhen(() -> {
            if (chest.countItem(Items.GOLD_INGOT) != 20) helper.fail("o baú deveria ter os 20 lingotes de ouro");
            if (chest.countItem(Items.DIRT) != 0) helper.fail("a terra não está no filtro");
            if (network(helper).contents().getOrDefault(ItemVariant.of(Items.DIRT), 0L) != 20) helper.fail("a terra deveria continuar na rede");
        });
    }

    /** Pela Porta de Rede, canos põem e tiram da rede; transação desfeita não muda nada. */
    @GameTest(maxTicks = 40)
    public void networkPortServesPipes(GameTestHelper helper) {
        build(helper, true);
        BlockPos port = BAY.above();
        helper.setBlock(port, ASBlocks.NETWORK_PORT.get());
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            ItemVariant stone = ItemVariant.of(Items.STONE);
            Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(port), Direction.UP);
            if (storage == null) helper.fail("a porta deveria oferecer a rede aos canos");
            try (Transaction transaction = Transaction.openOuter()) {
                if (storage.insert(stone, 50, transaction) != 50) helper.fail("deveriam entrar 50 pela porta");
                transaction.commit();
            }
            if (network.contents().getOrDefault(stone, 0L) != 50) helper.fail("os 50 deveriam estar na rede");
            try (Transaction transaction = Transaction.openOuter()) {
                if (storage.extract(stone, 20, transaction) != 20) helper.fail("deveriam sair 20 pela porta");
                if (storage.extract(stone, 40, transaction) != 30) helper.fail("depois dos 20, só há mais 30 para tirar");
            }
            if (network.contents().getOrDefault(stone, 0L) != 50) helper.fail("transação desfeita não tira nada da rede");
            try (Transaction transaction = Transaction.openOuter()) {
                storage.extract(stone, 20, transaction);
                transaction.commit();
            }
            if (network.contents().getOrDefault(stone, 0L) != 30) helper.fail("deveriam sobrar 30 na rede");
            int views = 0;
            for (StorageView<ItemVariant> view : storage) if (!view.isResourceBlank() && view.getAmount() == 30) views++;
            if (views != 1) helper.fail("os canos deveriam enxergar um tipo com 30 itens");
            try (Transaction transaction = Transaction.openOuter()) {
                if (storage.insert(stone, 100_000, transaction) != 8_192 - 30) helper.fail("a porta só aceita o que cabe nos discos");
            }
            helper.succeed();
        });
    }

    /** O Terminal de Fabricação fabrica, repõe a bancada com itens da rede e devolve o que sobrou ao fechar. */
    @GameTest(maxTicks = 40)
    public void craftingTerminalRefillsFromTheNetwork(GameTestHelper helper) {
        build(helper, true);
        BlockPos terminal = BAY.above();
        helper.setBlock(terminal, ASBlocks.CRAFTING_TERMINAL.get());
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            ItemVariant log = ItemVariant.of(Items.OAK_LOG);
            network.insert(log, 5, false);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            CraftingTerminalMenu menu = new CraftingTerminalMenu(1, player.getInventory(), helper.absolutePos(terminal));
            menu.grid().setItem(0, new ItemStack(Items.OAK_LOG));
            ItemStack result = menu.getSlot(CraftingTerminalMenu.RESULT).getItem();
            if (!result.is(Items.OAK_PLANKS) || result.getCount() != 4) helper.fail("um tronco na bancada deveria dar 4 tábuas");

            menu.clicked(CraftingTerminalMenu.RESULT, 0, ContainerInput.PICKUP, player);
            if (!menu.getCarried().is(Items.OAK_PLANKS) || menu.getCarried().getCount() != 4) helper.fail("o cursor deveria ter as 4 tábuas");
            if (!menu.grid().getItem(0).is(Items.OAK_LOG)) helper.fail("a bancada deveria ter pegado outro tronco na rede");
            if (network.contents().getOrDefault(log, 0L) != 4) helper.fail("a rede deveria ter 4 troncos depois de repor a bancada");

            menu.setCarried(ItemStack.EMPTY);
            menu.removed(player);
            if (network.contents().getOrDefault(log, 0L) != 5) helper.fail("ao fechar, o tronco da bancada volta para a rede");
            helper.succeed();
        });
    }

    /** O Terminal Sem Fio só abre vinculado, dentro do alcance e com a rede ligada; longe do ponto, o menu fecha. */
    @GameTest(maxTicks = 40)
    public void wirelessTerminalNeedsLinkAndRange(GameTestHelper helper) {
        build(helper, true);
        BlockPos point = BAY.above();
        helper.setBlock(point, ASBlocks.WIRELESS_ACCESS_POINT.get());
        helper.runAfterDelay(5, () -> {
            BlockPos absolute = helper.absolutePos(point);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.setPos(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 0.5);
            ItemStack terminal = new ItemStack(ASItems.WIRELESS_TERMINAL.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, terminal);
            if (WirelessTerminalItem.problem(player, terminal) == null) helper.fail("sem vínculo o terminal não deveria abrir");

            terminal.set(ASComponents.LINKED_POINT.get(), GlobalPos.of(helper.getLevel().dimension(), absolute));
            if (WirelessTerminalItem.problem(player, terminal) != null) helper.fail("vinculado e perto, o terminal deveria abrir");
            WirelessTerminalMenu menu = new WirelessTerminalMenu(1, player.getInventory(), absolute);
            if (!menu.stillValid(player)) helper.fail("o menu deveria valer com o terminal na mão e perto do ponto");
            menu.click(player, TerminalActionPayload.LEFT, ItemVariant.blank());
            network(helper).insert(ItemVariant.of(Items.STONE), 10, false);
            menu.click(player, TerminalActionPayload.LEFT, ItemVariant.of(Items.STONE));
            if (menu.getCarried().getCount() != 10) helper.fail("pelo terminal sem fio deveriam sair as 10 pedras");

            player.setPos(absolute.getX() + WirelessAccessPointBlock.RANGE + 2.5, absolute.getY() + 1, absolute.getZ() + 0.5);
            if (menu.stillValid(player)) helper.fail("fora do alcance o menu deveria fechar");
            if (WirelessTerminalItem.problem(player, terminal) == null) helper.fail("fora do alcance o terminal não deveria abrir");

            player.setPos(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 0.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (menu.stillValid(player)) helper.fail("sem o terminal na mão o menu deveria fechar");
            player.setItemInHand(InteractionHand.MAIN_HAND, terminal);
            helper.setBlock(CONTROLLER, Blocks.AIR);
            helper.runAfterDelay(2, () -> {
                if (WirelessTerminalItem.problem(player, terminal) == null) helper.fail("com a rede parada o terminal não deveria abrir");
                helper.succeed();
            });
        });
    }

    private static ItemStack pattern(ItemVariant output, long amount, ItemVariant... grid) {
        List<CraftPattern.Cell> cells = new ArrayList<>();
        for (int slot = 0; slot < grid.length; slot++) {
            if (!grid[slot].isBlank()) cells.add(new CraftPattern.Cell(slot, grid[slot]));
        }
        ItemStack stack = new ItemStack(ASItems.CRAFTING_PATTERN.get());
        stack.set(ASComponents.PATTERN.get(), new CraftPattern(cells, new DiskContents.Entry(output, amount)));
        return stack;
    }

    /** Pedido de gravetos com um tronco na rede: o montador faz as tábuas antes, e depois os gravetos. */
    @GameTest(maxTicks = 100)
    public void assemblerCraftsTheChain(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(CONTROLLER.above(), ASBlocks.CRAFTING_STORAGES.get(0).get());
        BlockPos assemblerPos = BAY.above();
        helper.setBlock(assemblerPos, ASBlocks.ASSEMBLER.get());
        ItemVariant log = ItemVariant.of(Items.OAK_LOG);
        ItemVariant planks = ItemVariant.of(Items.OAK_PLANKS);
        ItemVariant stick = ItemVariant.of(Items.STICK);
        ItemVariant none = ItemVariant.blank();
        AssemblerBlockEntity assembler = helper.getBlockEntity(assemblerPos, AssemblerBlockEntity.class);
        assembler.patternSlots().container().setItem(0, pattern(planks, 4, log));
        assembler.patternSlots().container().setItem(1, pattern(stick, 4, planks, none, none, planks));
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            if (network.patterns().size() != 2) helper.fail("a rede deveria conhecer os dois padrões");
            CraftPlanner.Plan refused = network.requestCraft(stick, 1);
            if (refused.ok() || !log.equals(refused.missing())) helper.fail("sem tronco o pedido deveria ser recusado por falta de tronco");
            network.insert(log, 1, false);
            CraftPlanner.Plan plan = network.requestCraft(stick, 1);
            if (!plan.ok() || plan.steps().size() != 2) helper.fail("o pedido deveria ter duas fabricações: tábuas e gravetos");
            NetworkControllerBlockEntity controller = helper.getBlockEntity(CONTROLLER, NetworkControllerBlockEntity.class);
            if (controller.queued() != 2) helper.fail("as duas fabricações deveriam estar na fila");
            helper.runAfterDelay(2 * NetworkControllerBlockEntity.CRAFT_INTERVAL + 5, () -> {
                Map<ItemVariant, Long> contents = network(helper).contents();
                if (contents.getOrDefault(stick, 0L) != 4) helper.fail("deveriam existir 4 gravetos, há " + contents.getOrDefault(stick, 0L));
                if (contents.getOrDefault(planks, 0L) != 2) helper.fail("deveriam sobrar 2 tábuas");
                if (contents.getOrDefault(log, 0L) != 0) helper.fail("o tronco deveria ter sido gasto");
                if (controller.queued() != 0) helper.fail("a fila deveria ter acabado");
                helper.succeed();
            });
        });
    }

    /** O pedido separa os ingredientes na hora: ninguém os leva no meio, e cancelar devolve tudo. */
    @GameTest(maxTicks = 80)
    public void requestReservesTheIngredients(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(CONTROLLER.above(), ASBlocks.CRAFTING_STORAGES.get(0).get());
        helper.setBlock(BAY.above(), ASBlocks.ASSEMBLER.get());
        ItemVariant log = ItemVariant.of(Items.OAK_LOG);
        ItemVariant planks = ItemVariant.of(Items.OAK_PLANKS);
        helper.getBlockEntity(BAY.above(), AssemblerBlockEntity.class).patternSlots().container().setItem(0, pattern(planks, 4, log));
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            NetworkControllerBlockEntity controller = helper.getBlockEntity(CONTROLLER, NetworkControllerBlockEntity.class);
            network.insert(log, 5, false);
            CraftPlanner.Plan plan = network.requestCraft(planks, 12);
            if (!plan.ok() || plan.uses().getOrDefault(log, 0L) != 3) helper.fail("o plano de 12 tábuas deveria gastar 3 troncos");
            if (network.count(log) != 2 || controller.heldTotal() != 3) helper.fail("3 troncos deveriam estar separados, e 2 na rede");
            if (network.extract(log, 5, false) != 2) helper.fail("só os 2 troncos livres deveriam sair da rede");
            controller.cancelQueue();
            if (controller.queued() != 0 || controller.heldTotal() != 0 || network.count(log) != 3) helper.fail("cancelar deveria devolver os 3 troncos");
            if (!network.requestCraft(planks, 12).ok()) helper.fail("o pedido deveria fechar de novo");
            helper.runAfterDelay(3 * NetworkControllerBlockEntity.CRAFT_INTERVAL + 5, () -> {
                if (controller.queued() != 0 || controller.heldTotal() != 0) helper.fail("a fila deveria ter acabado sem nada separado");
                if (network(helper).count(planks) != 12 || network(helper).count(log) != 0) helper.fail("deveriam existir 12 tábuas e nenhum tronco");
                helper.succeed();
            });
        });
    }

    /** Faltando o ingrediente na hora (fila posta sem reserva), a fila é largada e nada some. */
    @GameTest(maxTicks = 80)
    public void queueStopsWhenIngredientIsGone(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(BAY.above(), ASBlocks.ASSEMBLER.get());
        ItemVariant log = ItemVariant.of(Items.OAK_LOG);
        ItemVariant planks = ItemVariant.of(Items.OAK_PLANKS);
        helper.getBlockEntity(BAY.above(), AssemblerBlockEntity.class).patternSlots().container().setItem(0, pattern(planks, 4, log));
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            network.insert(log, 3, false);
            CraftPlanner.Plan plan = CraftPlanner.plan(network.contents(), network.patterns(), planks, 12);
            if (!plan.ok()) helper.fail("com 3 troncos o pedido de 12 tábuas deveria fechar");
            helper.getBlockEntity(CONTROLLER, NetworkControllerBlockEntity.class).enqueue(plan.steps());
            network.extract(log, 3, false);
            helper.runAfterDelay(NetworkControllerBlockEntity.CRAFT_INTERVAL + 5, () -> {
                if (helper.getBlockEntity(CONTROLLER, NetworkControllerBlockEntity.class).queued() != 0) helper.fail("sem ingrediente a fila deveria ser largada");
                if (!network(helper).contents().isEmpty()) helper.fail("nada deveria ter sido fabricado");
                helper.succeed();
            });
        });
    }

    /** O botão Gravar do Terminal de Fabricação troca um padrão em branco por um gravado com a receita da bancada. */
    @GameTest(maxTicks = 40)
    public void craftingTerminalEncodesPatterns(GameTestHelper helper) {
        build(helper, true);
        BlockPos terminal = BAY.above();
        helper.setBlock(terminal, ASBlocks.CRAFTING_TERMINAL.get());
        helper.runAfterDelay(5, () -> {
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            CraftingTerminalMenu menu = new CraftingTerminalMenu(1, player.getInventory(), helper.absolutePos(terminal));
            menu.grid().setItem(0, new ItemStack(Items.OAK_LOG));
            if (menu.clickMenuButton(player, CraftingTerminalMenu.BUTTON_ENCODE)) helper.fail("sem padrão em branco não deveria gravar");
            player.getInventory().add(new ItemStack(ASItems.BLANK_PATTERN.get(), 2));
            if (!menu.clickMenuButton(player, CraftingTerminalMenu.BUTTON_ENCODE)) helper.fail("com padrão em branco deveria gravar");
            CraftPattern found = null;
            int blanks = 0;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (PatternItem.pattern(stack) != null) found = PatternItem.pattern(stack);
                if (stack.is(ASItems.BLANK_PATTERN.get())) blanks += stack.getCount();
            }
            if (found == null) helper.fail("o jogador deveria ter recebido o padrão gravado");
            if (blanks != 1) helper.fail("um padrão em branco deveria ter sido gasto");
            if (!found.output().variant().equals(ItemVariant.of(Items.OAK_PLANKS)) || found.output().amount() != 4) helper.fail("o padrão deveria dar 4 tábuas");
            if (found.cells().size() != 1 || !found.cells().get(0).variant().equals(ItemVariant.of(Items.OAK_LOG))) helper.fail("o padrão deveria pedir um tronco");
            if (!Crafting.result(helper.getLevel(), found).is(Items.OAK_PLANKS)) helper.fail("a receita gravada deveria valer no jogo");
            menu.removed(player);
            helper.succeed();
        });
    }

    /** O baú à frente do barramento de armazenamento conta como parte da rede; com filtro, o item vai para lá primeiro. */
    @GameTest(maxTicks = 40)
    public void storageBusJoinsTheChest(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(CHEST, Blocks.CHEST);
        helper.setBlock(BUS, ASBlocks.STORAGE_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 40));
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
            ItemVariant dirt = ItemVariant.of(Items.DIRT);
            if (network.contents().getOrDefault(cobblestone, 0L) != 40) helper.fail("a rede deveria enxergar os 40 pedregulhos do baú");
            if (!network.diskContents().isEmpty()) helper.fail("nada deveria ter ido para os discos");
            if (network.extract(cobblestone, 10, false) != 10 || chest.getItem(0).getCount() != 30) helper.fail("tirar da rede deveria tirar do baú");
            // sem filtro, o que entra vai para os discos primeiro
            network.insert(dirt, 5, false);
            if (network.diskContents().getOrDefault(dirt, 0L) != 5) helper.fail("sem filtro, a terra deveria ir para o disco");
            // com o pedregulho no filtro, ele vai para o baú, e a terra não entra mais lá
            helper.getBlockEntity(BUS, StorageBusBlockEntity.class).filterSlots().container().setItem(0, new ItemStack(Items.COBBLESTONE));
            network.insert(cobblestone, 20, false);
            if (chest.countItem(Items.COBBLESTONE) != 50) helper.fail("com filtro, o pedregulho deveria ir para o baú; há " + chest.countItem(Items.COBBLESTONE));
            if (network.diskContents().containsKey(cobblestone)) helper.fail("o pedregulho não deveria ter ido para o disco");
            if (network.contents().getOrDefault(cobblestone, 0L) != 50) helper.fail("a rede deveria somar 50 pedregulhos");
            helper.succeed();
        });
    }

    /** O disco de fluidos guarda fluidos; a porta serve canos; o terminal enche e esvazia baldes. */
    @GameTest(maxTicks = 40)
    public void fluidsLiveOnFluidDisks(GameTestHelper helper) {
        DiskBayBlockEntity bay = build(helper, true);
        BlockPos port = BAY.above();
        helper.setBlock(port, ASBlocks.NETWORK_PORT.get());
        FluidVariant water = FluidVariant.of(Fluids.WATER);
        FluidVariant lava = FluidVariant.of(Fluids.LAVA);
        long bucket = FluidConstants.BUCKET;
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            if (network.insertFluid(water, bucket, false) != 0) helper.fail("sem disco de fluidos a rede não deveria aceitar água");
            bay.diskSlots().container().setItem(1, new ItemStack(ASItems.FLUID_DISK_1K.get()));
            if (network.insertFluid(water, 3 * bucket, false) != 3 * bucket) helper.fail("deveriam entrar 3 baldes de água");
            if (FluidDiskItem.contents(bay.diskSlots().getItem(1)).total() != 3 * bucket) helper.fail("o disco deveria guardar 3 baldes");
            if (network.diskCount() != 2) helper.fail("a rede deveria contar os dois discos");

            Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(port), Direction.UP);
            if (storage == null) helper.fail("a porta deveria servir fluidos");
            try (Transaction transaction = Transaction.openOuter()) {
                if (storage.insert(lava, bucket, transaction) != bucket) helper.fail("deveria entrar um balde de lava pela porta");
                if (storage.extract(water, 5 * bucket, transaction) != 3 * bucket) helper.fail("só há 3 baldes de água para tirar");
            }
            if (network.fluidContents().getOrDefault(water, 0L) != 3 * bucket || network.fluidContents().containsKey(lava)) {
                helper.fail("transação desfeita não muda os fluidos");
            }
            try (Transaction transaction = Transaction.openOuter()) {
                if (storage.insert(water, 100 * bucket, transaction) != 61 * bucket) helper.fail("o disco de 1k só leva 64 baldes");
            }

            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            TerminalMenu menu = new TerminalMenu(1, player.getInventory(), helper.absolutePos(BAY));
            menu.setCarried(new ItemStack(Items.LAVA_BUCKET));
            menu.click(player, TerminalActionPayload.RIGHT, ItemVariant.blank());
            if (!menu.getCarried().is(Items.BUCKET)) helper.fail("o balde de lava deveria ter sido despejado na rede");
            if (network.fluidContents().getOrDefault(lava, 0L) != bucket) helper.fail("a rede deveria ter um balde de lava");
            menu.clickFluid(player, water);
            if (!menu.getCarried().is(Items.WATER_BUCKET)) helper.fail("o balde deveria ter enchido de água");
            if (network.fluidContents().getOrDefault(water, 0L) != 2 * bucket) helper.fail("deveriam sobrar 2 baldes de água");
            if (!network.contents().isEmpty()) helper.fail("nenhum item deveria ter entrado nos discos");
            helper.succeed();
        });
    }

    /** O emissor de nível liga quando a rede chega ao limite e desliga quando ela cai abaixo dele. */
    @GameTest(maxTicks = 80)
    public void levelEmitterFollowsTheStock(GameTestHelper helper) {
        build(helper, true);
        BlockPos emitterPos = BAY.above();
        helper.setBlock(emitterPos, ASBlocks.LEVEL_EMITTER.get());
        LevelEmitterBlockEntity emitter = helper.getBlockEntity(emitterPos, LevelEmitterBlockEntity.class);
        emitter.filterSlots().container().setItem(0, new ItemStack(Items.COBBLESTONE));
        emitter.setThreshold(50);
        emitter.handleButton(4, null);
        if (emitter.threshold() != 114) helper.fail("o botão +64 deveria levar o limite a 114");
        emitter.setThreshold(50);
        ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
        helper.runAfterDelay(5, () -> {
            network(helper).insert(cobblestone, 40, false);
            helper.runAfterDelay(BusBlockEntity.INTERVAL + 2, () -> {
                if (helper.getBlockState(emitterPos).getValue(LevelEmitterBlock.POWERED)) helper.fail("com 40 o emissor deveria estar desligado");
                network(helper).insert(cobblestone, 10, false);
                helper.runAfterDelay(BusBlockEntity.INTERVAL + 2, () -> {
                    if (!helper.getBlockState(emitterPos).getValue(LevelEmitterBlock.POWERED)) helper.fail("com 50 o emissor deveria ligar");
                    network(helper).extract(cobblestone, 1, false);
                    helper.runAfterDelay(BusBlockEntity.INTERVAL + 2, () -> {
                        if (helper.getBlockState(emitterPos).getValue(LevelEmitterBlock.POWERED)) helper.fail("com 49 o emissor deveria desligar");
                        helper.succeed();
                    });
                });
            });
        });
    }

    /** O plano de quebra guarda o bloco na rede; o de colocação põe de volta no mundo. */
    @GameTest(maxTicks = 100)
    public void planesBreakAndPlace(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(CHEST, Blocks.COBBLESTONE);
        helper.setBlock(BUS, ASBlocks.BREAKING_PLANE.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        BlockPos placer = BAY.above();
        helper.setBlock(placer, ASBlocks.PLACEMENT_PLANE.get().defaultBlockState().setValue(BusBlock.FACING, Direction.UP));
        helper.getBlockEntity(placer, PlaneBlockEntity.class).filterSlots().container().setItem(0, new ItemStack(Items.COBBLESTONE));
        helper.runAfterDelay(2 * PlaneBlockEntity.PLANE_INTERVAL + 10, () -> {
            if (!helper.getBlockState(CHEST).isAir()) helper.fail("o plano de quebra deveria ter quebrado o pedregulho");
            if (!helper.getBlockState(placer.above()).is(Blocks.COBBLESTONE)) helper.fail("o plano de colocação deveria ter posto o pedregulho em cima dele");
            if (!network(helper).contents().isEmpty()) helper.fail("o pedregulho deveria ter saído da rede ao ser colocado");
            helper.succeed();
        });
    }

    /** As amostras do barramento de fluidos são baldes cheios; sem tanque à frente, ele não mexe em nada. */
    @GameTest(maxTicks = 60)
    public void fluidBusReadsBucketSamples(GameTestHelper helper) {
        DiskBayBlockEntity bay = build(helper, true);
        bay.diskSlots().container().setItem(1, new ItemStack(ASItems.FLUID_DISK_1K.get()));
        helper.setBlock(BUS, ASBlocks.FLUID_EXPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        FluidBusBlockEntity bus = helper.getBlockEntity(BUS, FluidBusBlockEntity.class);
        bus.filterSlots().container().setItem(0, new ItemStack(Items.WATER_BUCKET));
        bus.filterSlots().container().setItem(1, new ItemStack(Items.COBBLESTONE));
        List<FluidVariant> fluids = bus.fluidFilters();
        if (fluids.size() != 1 || !fluids.get(0).equals(FluidVariant.of(Fluids.WATER))) helper.fail("a amostra de balde de água deveria valer água, e o pedregulho nada");
        helper.runAfterDelay(BusBlockEntity.INTERVAL + 5, () -> {
            // sem tanque à frente, nada acontece e nada quebra
            network(helper).insertFluid(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, false);
            helper.runAfterDelay(BusBlockEntity.INTERVAL + 2, () -> {
                if (network(helper).fluidContents().getOrDefault(FluidVariant.of(Fluids.WATER), 0L) != FluidConstants.BUCKET) helper.fail("sem tanque à frente a água deveria ficar na rede");
                helper.succeed();
            });
        });
    }

    /** Sem energia no controlador, uma célula carregada mantém a rede ligada. */
    @GameTest(maxTicks = 40)
    public void energyCellKeepsTheNetworkOn(GameTestHelper helper) {
        build(helper, false);
        BlockPos cellPos = BAY.above();
        helper.setBlock(cellPos, ASBlocks.ENERGY_CELL.get());
        helper.runAfterDelay(5, () -> {
            if (network(helper).online()) helper.fail("sem energia nenhuma a rede deveria estar parada");
            EnergyCellBlockEntity cell = helper.getBlockEntity(cellPos, EnergyCellBlockEntity.class);
            cell.energy().setStored(EnergyCellBlockEntity.CAPACITY);
            helper.runAfterDelay(5, () -> {
                if (!network(helper).online()) helper.fail("com a célula carregada a rede deveria ligar");
                if (cell.energy().stored() >= EnergyCellBlockEntity.CAPACITY) helper.fail("a célula deveria estar pagando a rede");
                helper.succeed();
            });
        });
    }

    /** Dois cabos de cores diferentes, lado a lado, não se ligam; pintados da mesma cor, ligam. */
    @GameTest(maxTicks = 40)
    public void colouredCablesKeepNetworksApart(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ASBlocks.NETWORK_CONTROLLER.get());
        BlockPos second = CABLE.east();
        helper.setBlock(CABLE, ASBlocks.DATA_CABLE.get());
        helper.setBlock(second, ASBlocks.DATA_CABLE.get());
        helper.setBlock(second.east(), ASBlocks.DISK_BAY.get());
        DataCableBlock.paint(helper.getLevel(), helper.absolutePos(CABLE), CableColor.RED);
        DataCableBlock.paint(helper.getLevel(), helper.absolutePos(second), CableColor.BLUE);
        helper.runAfterDelay(3, () -> {
            if (helper.getBlockState(CABLE).getValue(DataCableBlock.CONNECTIONS.get(Direction.EAST))) helper.fail("o cabo vermelho não deveria mostrar ligação com o azul");
            StorageNetwork network = StorageNetworks.find(helper.getLevel(), helper.absolutePos(second.east()));
            if (network == null || !network.controllers().isEmpty()) helper.fail("a baia não deveria alcançar o controlador por cabos de cores diferentes");
            DataCableBlock.paint(helper.getLevel(), helper.absolutePos(second), CableColor.RED);
            helper.runAfterDelay(3, () -> {
                StorageNetwork joined = StorageNetworks.find(helper.getLevel(), helper.absolutePos(second.east()));
                if (joined == null || joined.controllers().size() != 1) helper.fail("com a mesma cor a baia deveria alcançar o controlador");
                if (!helper.getBlockState(CABLE).getValue(DataCableBlock.CONNECTIONS.get(Direction.EAST))) helper.fail("os cabos da mesma cor deveriam mostrar a ligação");
                DataCableBlock.paint(helper.getLevel(), helper.absolutePos(second), CableColor.NONE);
                StorageNetwork plain = StorageNetworks.find(helper.getLevel(), helper.absolutePos(second.east()));
                if (plain == null || plain.controllers().size() != 1) helper.fail("cabo sem cor liga com qualquer cor");
                helper.succeed();
            });
        });
    }

    /** O carregador energiza o quartzo; a prensa faz o processador comum e, com ele e um diamante, o avançado. */
    @GameTest(maxTicks = 200)
    public void materialMachinesMakeTheProcessors(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ASBlocks.QUARTZ_CHARGER.get());
        helper.setBlock(BAY, ASBlocks.CIRCUIT_PRESS.get());
        MaterialMachineBlockEntity charger = helper.getBlockEntity(CONTROLLER, MaterialMachineBlockEntity.class);
        MaterialMachineBlockEntity press = helper.getBlockEntity(BAY, MaterialMachineBlockEntity.class);
        if (charger.inputSlots().size() != 1 || press.inputSlots().size() != 3) helper.fail("o carregador tem uma entrada e a prensa, três");
        if (charger.inputSlots().canInsert(0, new ItemStack(Items.COBBLESTONE))) helper.fail("o carregador não deveria aceitar pedregulho");
        if (press.inputSlots().canInsert(0, new ItemStack(ASItems.SIGNAL_CRYSTAL.get()))) helper.fail("o cristal vai na segunda entrada da prensa, não na primeira");
        charger.energy().setStored(charger.energy().capacity());
        press.energy().setStored(press.energy().capacity());
        charger.inputSlots().container().setItem(0, new ItemStack(ASItems.RESONANT_QUARTZ.get(), 2));
        press.inputSlots().container().setItem(0, new ItemStack(Items.GOLD_INGOT));
        press.inputSlots().container().setItem(1, new ItemStack(ASItems.SIGNAL_CRYSTAL.get()));
        helper.runAfterDelay(70, () -> {
            ItemStack charged = charger.outputSlots().getItem(0);
            if (!charged.is(ASItems.CHARGED_RESONANT_QUARTZ.get()) || charged.getCount() != 2) helper.fail("o carregador deveria ter feito dois quartzos carregados, fez " + charged);
            ItemStack processor = press.outputSlots().getItem(0);
            if (!processor.is(ASItems.DATA_PROCESSOR.get()) || processor.getCount() != 1) helper.fail("a prensa deveria ter feito um processador, fez " + processor);
            if (!press.inputSlots().isEmpty()) helper.fail("a prensa deveria ter gasto o ouro e o cristal");
            press.outputSlots().container().setItem(0, ItemStack.EMPTY);
            press.inputSlots().container().setItem(0, new ItemStack(Items.DIAMOND));
            press.inputSlots().container().setItem(1, new ItemStack(ASItems.DATA_PROCESSOR.get()));
            press.inputSlots().container().setItem(2, new ItemStack(ASItems.SIGNAL_CRYSTAL.get()));
            helper.runAfterDelay(50, () -> {
                if (!press.outputSlots().getItem(0).is(ASItems.ADVANCED_PROCESSOR.get())) helper.fail("diamante, processador e cristal deveriam dar o processador avançado");
                helper.succeed();
            });
        });
    }

    /** A fila de fabricação é salva e volta com o controlador. */
    @GameTest
    public void craftQueueSurvivesSaving(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ASBlocks.NETWORK_CONTROLLER.get());
        helper.setBlock(CONTROLLER.above(), ASBlocks.CRAFTING_STORAGES.get(0).get());
        NetworkControllerBlockEntity controller = helper.getBlockEntity(CONTROLLER, NetworkControllerBlockEntity.class);
        ItemStack planks = pattern(ItemVariant.of(Items.OAK_PLANKS), 4, ItemVariant.of(Items.OAK_LOG));
        CraftPattern recipe = PatternItem.pattern(planks);
        controller.enqueue(List.of(recipe, recipe, recipe));
        net.minecraft.nbt.CompoundTag tag = controller.saveWithoutMetadata(helper.getLevel().registryAccess());
        NetworkControllerBlockEntity copy = new NetworkControllerBlockEntity(controller.getBlockPos(), controller.getBlockState());
        if (copy.queued() != 0) helper.fail("um controlador novo começa sem fila");
        copy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        if (copy.queued() != 3) helper.fail("as três fabricações deveriam voltar do disco, voltaram " + copy.queued());
        helper.succeed();
    }

    /** Um padrão de processamento manda o ingrediente para a máquina e a fila espera o resultado voltar à rede. */
    @GameTest(maxTicks = 100)
    public void processingPatternUsesTheMachine(GameTestHelper helper) {
        build(helper, true);
        helper.setBlock(CONTROLLER.above(), ASBlocks.CRAFTING_STORAGES.get(0).get());
        BlockPos providerPos = BAY.above();
        BlockPos machine = providerPos.south();
        helper.setBlock(machine, Blocks.CHEST);
        helper.setBlock(providerPos, ASBlocks.PATTERN_PROVIDER.get().defaultBlockState().setValue(BusBlock.FACING, Direction.SOUTH));
        ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
        ItemVariant stone = ItemVariant.of(Items.STONE);
        CraftPattern smelt = new CraftPattern(List.of(new CraftPattern.Cell(0, cobblestone)), new DiskContents.Entry(stone, 1), true);
        ItemStack stack = new ItemStack(ASItems.CRAFTING_PATTERN.get());
        stack.set(ASComponents.PATTERN.get(), smelt);
        PatternProviderBlockEntity provider = helper.getBlockEntity(providerPos, PatternProviderBlockEntity.class);
        if (provider.patternSlots().canInsert(0, pattern(stone, 1, cobblestone))) helper.fail("o provedor não deveria aceitar padrão de bancada");
        provider.patternSlots().container().setItem(0, stack);
        helper.runAfterDelay(5, () -> {
            network(helper).insert(cobblestone, 1, false);
            CraftPlanner.Plan plan = network(helper).requestCraft(stone, 1);
            if (!plan.ok() || plan.steps().size() != 1) helper.fail("o pedido de pedra deveria fechar com um passo");
            helper.runAfterDelay(2 * NetworkControllerBlockEntity.CRAFT_INTERVAL + 5, () -> {
                NetworkControllerBlockEntity controller = helper.getBlockEntity(CONTROLLER, NetworkControllerBlockEntity.class);
                ChestBlockEntity chest = helper.getBlockEntity(machine, ChestBlockEntity.class);
                if (!chest.getItem(0).is(Items.COBBLESTONE)) helper.fail("o pedregulho deveria ter ido para a máquina");
                if (network(helper).count(cobblestone) != 0) helper.fail("o pedregulho deveria ter saído da rede");
                if (controller.queued() != 1 || !controller.waiting()) helper.fail("a fila deveria estar esperando a máquina");
                network(helper).insert(stone, 1, false);
                helper.runAfterDelay(NetworkControllerBlockEntity.CRAFT_INTERVAL + 5, () -> {
                    if (controller.queued() != 0 || controller.waiting()) helper.fail("com a pedra de volta a fila deveria ter acabado");
                    helper.succeed();
                });
            });
        });
    }

    /** A porta de discos esvazia um disco avulso na rede e, trocado o modo, enche-o de volta. */
    @GameTest(maxTicks = 120)
    public void diskPortEmptiesAndFillsADisk(GameTestHelper helper) {
        build(helper, true);
        BlockPos pos = BAY.above();
        helper.setBlock(pos, ASBlocks.DISK_PORT.get());
        DiskPortBlockEntity port = helper.getBlockEntity(pos, DiskPortBlockEntity.class);
        ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
        ItemStack disk = new ItemStack(ASItems.STORAGE_DISK_1K.get());
        new DiskInventory(disk, () -> {}).insert(cobblestone, 100, false);
        port.inputSlots().container().setItem(0, disk);
        int wait = 3 * DiskPortBlockEntity.INTERVAL + 2;
        helper.runAfterDelay(5 + wait, () -> {
            if (network(helper).count(cobblestone) != 100) helper.fail("os 100 pedregulhos deveriam estar na rede, há " + network(helper).count(cobblestone));
            ItemStack out = port.outputSlots().getItem(0);
            if (!(out.getItem() instanceof DiskItem) || !port.inputSlots().isEmpty()) helper.fail("o disco vazio deveria ter passado para a saída");
            if (DiskItem.contents(out).total() != 0) helper.fail("o disco deveria ter saído vazio");
            port.setFilling(true);
            port.outputSlots().container().setItem(0, ItemStack.EMPTY);
            port.inputSlots().container().setItem(0, out);
            helper.runAfterDelay(wait, () -> {
                if (network(helper).count(cobblestone) != 0) helper.fail("a rede deveria ter ficado sem pedregulho");
                ItemStack full = port.outputSlots().getItem(0);
                if (!(full.getItem() instanceof DiskItem) || DiskItem.contents(full).total() != 100) helper.fail("o disco deveria ter saído com os 100");
                helper.succeed();
            });
        });
    }

    /** Duas pontes com cristais do mesmo par juntam dois pedaços de rede; tirado um cristal, eles se separam. */
    @GameTest(maxTicks = 60)
    public void bridgeJoinsTwoPiecesOfNetwork(GameTestHelper helper) {
        build(helper, true);
        BlockPos near = CONTROLLER.above();
        BlockPos farBay = new BlockPos(3, 2, 3);
        BlockPos far = farBay.above();
        helper.setBlock(near, ASBlocks.LONG_RANGE_BRIDGE.get());
        helper.setBlock(farBay, ASBlocks.DISK_BAY.get());
        helper.setBlock(far, ASBlocks.LONG_RANGE_BRIDGE.get());
        ItemVariant diamond = ItemVariant.of(Items.DIAMOND);
        ItemStack disk = new ItemStack(ASItems.STORAGE_DISK_1K.get());
        new DiskInventory(disk, () -> {}).insert(diamond, 7, false);
        helper.getBlockEntity(farBay, DiskBayBlockEntity.class).diskSlots().container().setItem(0, disk);

        // usar dois cristais juntos grava o par
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ASItems.LINKED_CRYSTAL.get(), 2));
        ASItems.LINKED_CRYSTAL.get().use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        ItemStack pair = player.getMainHandItem();
        if (LinkedCrystalItem.frequency(pair) == 0 || pair.getCount() != 2) helper.fail("os dois cristais deveriam ter virado um par");
        BridgeBlockEntity nearBridge = helper.getBlockEntity(near, BridgeBlockEntity.class);
        BridgeBlockEntity farBridge = helper.getBlockEntity(far, BridgeBlockEntity.class);
        if (nearBridge.crystalSlot().canInsert(0, new ItemStack(ASItems.LINKED_CRYSTAL.get()))) helper.fail("cristal sem par não deveria entrar na ponte");

        helper.runAfterDelay(5, () -> {
            if (network(helper).count(diamond) != 0) helper.fail("sem cristais, o lado de lá não deveria aparecer");
            nearBridge.crystalSlot().container().setItem(0, pair.copyWithCount(1));
            farBridge.crystalSlot().container().setItem(0, pair.copyWithCount(1));
            helper.runAfterDelay(3, () -> {
                StorageNetwork joined = network(helper);
                if (!joined.members().contains(helper.absolutePos(farBay))) helper.fail("a baia de lá deveria fazer parte da rede");
                if (joined.count(diamond) != 7) helper.fail("os 7 diamantes de lá deveriam aparecer, há " + joined.count(diamond));
                farBridge.crystalSlot().container().setItem(0, ItemStack.EMPTY);
                helper.runAfterDelay(3, () -> {
                    if (network(helper).count(diamond) != 0) helper.fail("tirado o cristal, os lados deveriam se separar");
                    helper.succeed();
                });
            });
        });
    }

    /** O que cai nas casas de retorno do provedor vai para a rede. */
    @GameTest(maxTicks = 60)
    public void providerReturnsGoToTheNetwork(GameTestHelper helper) {
        build(helper, true);
        BlockPos pos = BAY.above();
        helper.setBlock(pos, ASBlocks.PATTERN_PROVIDER.get());
        net.industrialnexus.storage.block.entity.PatternProviderBlockEntity provider =
                helper.getBlockEntity(pos, net.industrialnexus.storage.block.entity.PatternProviderBlockEntity.class);
        provider.returnSlots().container().setItem(3, new ItemStack(Items.IRON_INGOT, 20));
        helper.runAfterDelay(5 + 2 * 10 + 2, () -> {
            if (!provider.returnSlots().isEmpty()) helper.fail("as casas de retorno deveriam ter esvaziado");
            if (network(helper).count(ItemVariant.of(Items.IRON_INGOT)) != 20) helper.fail("os 20 lingotes deveriam estar na rede");
            helper.succeed();
        });
    }

    /** A interface mantém a amostra em estoque e manda para a rede o que não é amostra. */
    @GameTest(maxTicks = 60)
    public void interfaceKeepsStockAndEmptiesTheRest(GameTestHelper helper) {
        build(helper, true);
        BlockPos pos = BAY.above();
        helper.setBlock(pos, ASBlocks.NETWORK_INTERFACE.get());
        InterfaceBlockEntity face = helper.getBlockEntity(pos, InterfaceBlockEntity.class);
        ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
        face.configSlots().container().setItem(0, new ItemStack(Items.COBBLESTONE));
        face.bufferSlots().container().setItem(1, new ItemStack(Items.DIRT, 5));
        helper.runAfterDelay(5, () -> {
            network(helper).insert(cobblestone, 100, false);
            helper.runAfterDelay(2 * InterfaceBlockEntity.INTERVAL + 2, () -> {
                ItemStack kept = face.bufferSlots().getItem(0);
                if (!kept.is(Items.COBBLESTONE) || kept.getCount() != 64) helper.fail("a casa com amostra deveria ter 64 pedregulhos, tem " + kept);
                if (!face.bufferSlots().getItem(1).isEmpty()) helper.fail("a terra, sem amostra, deveria ter ido para a rede");
                if (network(helper).count(cobblestone) != 36 || network(helper).count(ItemVariant.of(Items.DIRT)) != 5) helper.fail("a rede deveria ter 36 pedregulhos e 5 terras");
                helper.succeed();
            });
        });
    }

    /** Os cliques do terminal: pegar uma pilha, devolver, meia pilha e shift direto para o inventário. */
    @GameTest(maxTicks = 40)
    public void terminalClicks(GameTestHelper helper) {
        build(helper, true);
        BlockPos terminal = BAY.above();
        helper.setBlock(terminal, ASBlocks.STORAGE_TERMINAL.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        helper.runAfterDelay(5, () -> {
            StorageNetwork network = network(helper);
            ItemVariant stone = ItemVariant.of(Items.STONE);
            network.insert(stone, 200, false);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            TerminalMenu menu = new TerminalMenu(1, player.getInventory(), helper.absolutePos(terminal));

            menu.click(player, TerminalActionPayload.LEFT, stone);
            if (menu.getCarried().getCount() != 64) helper.fail("o clique esquerdo deveria pegar uma pilha de 64");
            menu.click(player, TerminalActionPayload.RIGHT, ItemVariant.blank());
            if (menu.getCarried().getCount() != 63) helper.fail("o clique direito com item no cursor guarda um");
            menu.click(player, TerminalActionPayload.LEFT, ItemVariant.blank());
            if (!menu.getCarried().isEmpty()) helper.fail("o clique esquerdo com item no cursor guarda tudo");
            if (network.contents().getOrDefault(stone, 0L) != 200) helper.fail("a rede deveria ter os 200 de volta");

            menu.click(player, TerminalActionPayload.RIGHT, stone);
            if (menu.getCarried().getCount() != 32) helper.fail("o clique direito sem item pega meia pilha");
            menu.setCarried(ItemStack.EMPTY);
            menu.click(player, TerminalActionPayload.SHIFT, stone);
            if (player.getInventory().countItem(Items.STONE) != 64) helper.fail("o shift deveria mandar 64 para o inventário");
            if (network.contents().getOrDefault(stone, 0L) != 200 - 32 - 64) helper.fail("a conta da rede não fecha");
            helper.succeed();
        });
    }
}
