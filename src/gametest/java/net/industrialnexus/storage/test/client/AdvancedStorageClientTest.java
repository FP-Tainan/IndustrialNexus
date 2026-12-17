package net.industrialnexus.storage.test.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.block.entity.DiskBayBlockEntity;
import net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity;
import java.util.List;
import net.industrialnexus.storage.disk.DiskInventory;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.disk.FluidDiskInventory;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.block.entity.AssemblerBlockEntity;
import net.industrialnexus.storage.registry.ASComponents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.Fluids;
import net.industrialnexus.storage.menu.CraftingTerminalMenu;
import net.industrialnexus.storage.registry.ASBlocks;
import net.industrialnexus.storage.registry.ASItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Monta uma rede pequena e tira retrato dela no mundo e das telas (terminal, baia e controlador), para se ver os
 * modelos, as texturas e o desenho das telas. As fotos vão para {@code build/run/clientGameTest/screenshots}.
 */
public class AdvancedStorageClientTest implements FabricClientGameTest {
    private static final BlockPos CONTROLLER = new BlockPos(-2, 200, 3);
    private static final BlockPos CABLE = new BlockPos(-1, 200, 3);
    private static final BlockPos BAY = new BlockPos(0, 200, 3);
    private static final BlockPos TERMINAL = new BlockPos(1, 200, 3);
    private static final BlockPos IMPORT = new BlockPos(2, 200, 3);
    private static final BlockPos EXPORT = new BlockPos(0, 201, 3);
    private static final BlockPos CRAFTING = new BlockPos(1, 201, 3);
    private static final BlockPos PORT = new BlockPos(2, 201, 3);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            singleplayer.getServer().runCommand("time set noon");
            context.runOnClient(minecraft -> {
                minecraft.getLanguageManager().setSelected("pt_br");
                minecraft.getLanguageManager().onResourceManagerReload(minecraft.getResourceManager());
            });
            // primeiro o chão, depois o jogador, em criativo e voando (senão ele cai antes de haver chão)
            singleplayer.getServer().runOnServer(AdvancedStorageClientTest::build);
            singleplayer.getServer().runCommand("gamemode creative @a");
            singleplayer.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            singleplayer.getServer().runCommand("tp @a 0.5 200.6 -0.5 0 12");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_rede");
            // as máquinas de modelo 3D ficam fora do primeiro quadro: uma foto de perto, de lado
            singleplayer.getServer().runCommand("tp @a 3.5 200.9 0.8 -35 8");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_maquinas");
            singleplayer.getServer().runCommand("tp @a 10.5 202.0 -2.5 0 0");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_blocos");
            singleplayer.getServer().runCommand("tp @a -7.5 201.3 -0.5 0 10");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_quartzo_brotando");
            singleplayer.getServer().runCommand("tp @a -4.5 199.9 0.2 0 0");
            context.waitTicks(30);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_monitor");
            singleplayer.getServer().runCommand("tp @a -19.5 202.0 -6.5 0 0");
            context.waitTicks(30);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_meteorito");
            singleplayer.getServer().runCommand("tp @a -30.0 200.8 -2.0 0 0");
            context.waitTicks(30);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_vidros_e_luminaria");
            singleplayer.getServer().runCommand("tp @a -37.5 201.3 0.0 0 20");
            context.waitTicks(30);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_bau_e_tanque");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(new BlockPos(-36, 201, 3))));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_tela_bau_meteorico");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runCommand("tp @a -46.5 201.0 -2.5 0 0");
            context.waitTicks(30);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_pecas_de_fabricacao");
            singleplayer.getServer().runOnServer(server -> {
                net.minecraft.server.level.ServerPlayer opener = server.getPlayerList().getPlayers().getFirst();
                BlockPos terminal = new BlockPos(-44, 201, 3);
                server.overworld().getBlockState(terminal).useWithoutItem(server.overworld(), opener,
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(terminal), net.minecraft.core.Direction.NORTH, terminal, false));
            });
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_acesso_a_padroes");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // o ponto de acesso é pequeno e fica do lado de trás: uma foto por trás
            singleplayer.getServer().runCommand("tp @a 4.5 202.4 5.0 180 5");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("armazenamento_ponto_de_acesso");
            singleplayer.getServer().runCommand("tp @a 0.5 200.6 -0.5 0 12");
            context.waitTicks(10);
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });

            singleplayer.getServer().runOnServer(server -> {
                charge(server);
                ServerLevel level = server.overworld();
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                level.getBlockState(TERMINAL).useWithoutItem(level, player,
                        new BlockHitResult(Vec3.atCenterOf(TERMINAL), Direction.NORTH, TERMINAL, false));
            });
            context.waitTicks(10);
            context.takeScreenshot("armazenamento_terminal");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> {
                charge(server);
                ServerLevel level = server.overworld();
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                level.getBlockState(CRAFTING).useWithoutItem(level, player,
                        new BlockHitResult(Vec3.atCenterOf(CRAFTING), Direction.NORTH, CRAFTING, false));
                if (player.containerMenu instanceof CraftingTerminalMenu menu) {
                    menu.grid().setItem(0, new ItemStack(Items.OAK_LOG));
                    menu.grid().setItem(4, new ItemStack(Items.IRON_INGOT));
                }
            });
            context.waitTicks(10);
            context.takeScreenshot("armazenamento_terminal_fabricacao");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(EXPORT.above())));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_emissor");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                net.industrialnexus.machines.machine.MachineBlockEntity press =
                        (net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.east(4));
                server.getPlayerList().getPlayers().getFirst().openMenu(press);
            });
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_prensa");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                net.industrialnexus.machines.machine.MachineBlockEntity face =
                        (net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.east(2));
                server.getPlayerList().getPlayers().getFirst().openMenu(face);
            });
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_interface");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.east().above())));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_porta_discos");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // o disco portátil na mão, com coisa dentro, abrindo o terminal dele
            singleplayer.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                ItemStack portable = new ItemStack(ASItems.PORTABLE_DISK_4K.get());
                net.industrialnexus.storage.disk.DiskInventory inside = new net.industrialnexus.storage.disk.DiskInventory(portable, () -> {});
                inside.insert(ItemVariant.of(Items.DIAMOND), 300, false);
                inside.insert(ItemVariant.of(Items.OAK_LOG), 1200, false);
                inside.insert(ItemVariant.of(Items.TORCH), 64, false);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, portable);
                portable.use(player.level(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
            });
            context.waitTicks(8);
            context.takeScreenshot("armazenamento_disco_portatil");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.east(2).above())));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_provedor");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                net.industrialnexus.storage.block.entity.DiskWorkbenchBlockEntity bench =
                        (net.industrialnexus.storage.block.entity.DiskWorkbenchBlockEntity) server.overworld().getBlockEntity(PORT.east(3).above(2));
                bench.diskSlot().container().setItem(0, new ItemStack(ASItems.VIEW_DISK.get()));
                bench.sampleSlots().container().setItem(0, new ItemStack(Items.DIAMOND));
                bench.sampleSlots().container().setItem(1, new ItemStack(Items.OAK_LOG));
                bench.write();
                server.getPlayerList().getPlayers().getFirst().openMenu(bench);
            });
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_bancada_discos");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.above(3))));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_tunel");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.east(4).above(2))));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_porta_espacial");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            // estas duas ficam longe: a tela só fica aberta com o jogador perto
            singleplayer.getServer().runCommand("tp @a 6.5 201.0 0.5 0 0");
            context.waitTicks(10);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.east(5).above(2))));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_camara_vibracao");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.east(5).above(1))));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_condensador");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> ASBlocks.DISK_CHEST.get().open(server.getPlayerList().getPlayers().getFirst(),
                    (net.industrialnexus.storage.block.entity.DiskChestBlockEntity) server.overworld().getBlockEntity(PORT.east(5))));
            context.waitTicks(8);
            context.takeScreenshot("armazenamento_bau_de_disco");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            singleplayer.getServer().runCommand("tp @a 0.5 200.6 -0.5 0 12");
            context.waitTicks(10);
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(CONTROLLER)));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_controlador_canais");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(PORT.east().above(2))));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_ponte");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.machines.machine.MachineBlockEntity) server.overworld().getBlockEntity(IMPORT)));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_barramento");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((AssemblerBlockEntity) server.overworld().getBlockEntity(CRAFTING.above())));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_montador");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((DiskBayBlockEntity) server.overworld().getBlockEntity(BAY)));
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_baia");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> {
                charge(server);
                server.getPlayerList().getPlayers().getFirst()
                        .openMenu((NetworkControllerBlockEntity) server.overworld().getBlockEntity(CONTROLLER));
            });
            context.waitTicks(5);
            context.takeScreenshot("armazenamento_controlador");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
        }
    }

    private static void charge(MinecraftServer server) {
        ((NetworkControllerBlockEntity) server.overworld().getBlockEntity(CONTROLLER)).energy().setStored(NetworkControllerBlockEntity.CAPACITY);
    }

    /** Chão de pedra, a rede em fila e dois discos já com coisa dentro (o segundo com muitos tipos, para haver rolagem). */
    private static void build(MinecraftServer server) {
        ServerLevel level = server.overworld();
        for (int x = -5; x <= 5; x++) {
            for (int z = -3; z <= 5; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(CONTROLLER, ASBlocks.NETWORK_CONTROLLER.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(CABLE, ASBlocks.DENSE_CABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(BAY, ASBlocks.DISK_BAY.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(TERMINAL, ASBlocks.STORAGE_TERMINAL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(IMPORT, ASBlocks.IMPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(EXPORT, ASBlocks.EXPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(CRAFTING, ASBlocks.CRAFTING_TERMINAL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT, ASBlocks.NETWORK_PORT.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(CRAFTING.above(), ASBlocks.ASSEMBLER.get().defaultBlockState(), Block.UPDATE_ALL);
        // num canto livre: em cima da porta fica o plano de colocação
        level.setBlock(PORT.east(2).above(2), ASBlocks.WIRELESS_ACCESS_POINT.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(EXPORT.above(), ASBlocks.LEVEL_EMITTER.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(IMPORT.above(2), ASBlocks.PLACEMENT_PLANE.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(EXPORT.above(2), ASBlocks.BREAKING_PLANE.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(CRAFTING.above(2), ASBlocks.FLUID_IMPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(PORT.above(2), ASBlocks.FLUID_EXPORT_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(PORT.east(), ASBlocks.ENERGY_CELL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(2), ASBlocks.NETWORK_INTERFACE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east().above(), ASBlocks.DISK_PORT.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east().above(2), ASBlocks.LONG_RANGE_BRIDGE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(2).above(), ASBlocks.PATTERN_PROVIDER.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(PORT.east(3).above(2), ASBlocks.DISK_WORKBENCH.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(5).above(2), ASBlocks.VIBRATION_CHAMBER.get().defaultBlockState(), Block.UPDATE_ALL);
        ((net.industrialnexus.storage.block.entity.VibrationChamberBlockEntity) level.getBlockEntity(PORT.east(5).above(2)))
                .fuelSlot().container().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 8));
        level.setBlock(PORT.east(5).above(1), ASBlocks.MATTER_CONDENSER.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 0).above(0), ASBlocks.RESONANT_QUARTZ_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 1).above(0), ASBlocks.CUT_RESONANT_QUARTZ.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 2).above(0), ASBlocks.SMOOTH_RESONANT_QUARTZ.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 3).above(0), ASBlocks.RESONANT_QUARTZ_BRICKS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 4).above(0), ASBlocks.CHISELED_RESONANT_QUARTZ.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 0).above(1), ASBlocks.RESONANT_QUARTZ_PILLAR.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 1).above(1), ASBlocks.SIGNAL_CRYSTAL_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 2).above(1), ASBlocks.METEORIC_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 3).above(1), ASBlocks.SMOOTH_METEORIC_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 4).above(1), ASBlocks.METEORIC_STONE_BRICKS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 0).above(2), ASBlocks.SMALL_METEORIC_STONE_BRICKS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 1).above(2), ASBlocks.DENSE_ENERGY_CELL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 2).above(2), ASBlocks.TOGGLE_LINK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7 + 3).above(2), ASBlocks.INVERTED_TOGGLE_LINK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(5), ASBlocks.DISK_CHEST.get().defaultBlockState(), Block.UPDATE_ALL);
        {
            net.minecraft.world.item.ItemStack chestDisk = new net.minecraft.world.item.ItemStack(net.industrialnexus.storage.registry.ASItems.STORAGE_DISK_4K.get());
            net.industrialnexus.storage.disk.DiskInventory inside = new net.industrialnexus.storage.disk.DiskInventory(chestDisk, () -> {});
            inside.insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(net.minecraft.world.item.Items.IRON_INGOT), 300, false);
            inside.insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(net.minecraft.world.item.Items.REDSTONE), 120, false);
            ((net.industrialnexus.storage.block.entity.DiskChestBlockEntity) level.getBlockEntity(PORT.east(5))).setDisk(chestDisk);
        }
        level.setBlock(PORT.east(7).above(3), ASBlocks.SHAPES.get("resonant_quartz_slab").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(8).above(3), ASBlocks.SHAPES.get("resonant_quartz_stairs").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(9).above(3), ASBlocks.SHAPES.get("resonant_quartz_wall").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(10).above(3), ASBlocks.SHAPES.get("meteoric_stone_brick_slab").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(11).above(3), ASBlocks.SHAPES.get("meteoric_stone_brick_stairs").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(7).above(4), ASBlocks.SHAPES.get("meteoric_stone_brick_wall").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(8).above(4), ASBlocks.SHAPES.get("signal_crystal_slab").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(9).above(4), ASBlocks.SHAPES.get("chiseled_resonant_quartz_stairs").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(10).above(4), ASBlocks.SHAPES.get("resonant_quartz_pillar_wall").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(11).above(4), ASBlocks.SHAPES.get("cut_resonant_quartz_wall").get().defaultBlockState(), Block.UPDATE_ALL);
        {
            BlockPos bed = new BlockPos(-8, 201, 3);
            level.setBlock(bed, ASBlocks.BUDDING_QUARTZ.get().defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(bed.below(), ASBlocks.GROWTH_ACCELERATOR.get().defaultBlockState(), Block.UPDATE_ALL);
            var facing = net.minecraft.world.level.block.AmethystClusterBlock.FACING;
            level.setBlock(bed.above(), ASBlocks.QUARTZ_CLUSTER.get().defaultBlockState().setValue(facing, Direction.UP), Block.UPDATE_ALL);
            level.setBlock(bed.north(), ASBlocks.LARGE_QUARTZ_BUD.get().defaultBlockState().setValue(facing, Direction.NORTH), Block.UPDATE_ALL);
            level.setBlock(bed.east(), ASBlocks.MEDIUM_QUARTZ_BUD.get().defaultBlockState().setValue(facing, Direction.EAST), Block.UPDATE_ALL);
            level.setBlock(bed.west(), ASBlocks.SMALL_QUARTZ_BUD.get().defaultBlockState().setValue(facing, Direction.WEST), Block.UPDATE_ALL);
        }
        level.setBlock(CONTROLLER.west(), ASBlocks.SMART_CABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(CONTROLLER.west(2), ASBlocks.DENSE_SMART_CABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(CONTROLLER.west(3), ASBlocks.STORAGE_MONITOR.get().defaultBlockState(), Block.UPDATE_ALL);
        ((net.industrialnexus.storage.block.entity.StorageMonitorBlockEntity) level.getBlockEntity(CONTROLLER.west(3)))
                .setSample(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));
        level.setBlock(CONTROLLER.west(3).above(), ASBlocks.CRAFTING_COPROCESSOR.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(CONTROLLER.west(4), ASBlocks.SPATIAL_ANCHOR.get().defaultBlockState(), Block.UPDATE_ALL);
        {
            BlockPos top = new BlockPos(-20, 206, 3);
            new net.industrialnexus.storage.world.MeteoriteFeature().build(level, net.minecraft.util.RandomSource.create(7), top);
            // corta a metade da frente (norte) para a foto mostrar o miolo
            for (BlockPos pos : BlockPos.betweenClosed(top.offset(-6, -10, -6), top.offset(6, 2, -1))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(-30, 201, 3), ASBlocks.QUARTZ_GLASS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-30, 202, 3), ASBlocks.QUARTZ_FIXTURE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-29, 201, 3), ASBlocks.QUARTZ_GLASS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-29, 201, 2), ASBlocks.QUARTZ_FIXTURE.get().defaultBlockState()
                .setValue(net.industrialnexus.storage.block.QuartzFixtureBlock.FACING, net.minecraft.core.Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-28, 201, 3), ASBlocks.VIBRANT_QUARTZ_GLASS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-27, 201, 3), ASBlocks.CREATIVE_ENERGY_CELL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-26, 201, 3), ASBlocks.ENERGY_ACCEPTOR.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-31, 201, 3), ASBlocks.CONVERSION_MONITOR.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-32, 201, 3), ASBlocks.METEORIC_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-32, 202, 3), ASBlocks.LIGHT_DETECTOR.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-34, 201, 3), ASBlocks.METEORIC_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-34, 202, 3), ASBlocks.TINY_TNT.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-36, 201, 3), ASBlocks.METEORIC_CHEST.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-37, 201, 3), ASBlocks.SMOOTH_METEORIC_CHEST.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-38, 201, 3), ASBlocks.METEORIC_TANK.get().defaultBlockState(), Block.UPDATE_ALL);
        ((net.industrialnexus.storage.block.entity.MeteoricChestBlockEntity) level.getBlockEntity(new BlockPos(-36, 201, 3))).items()
                .insert(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 12), false);
        level.setBlock(new BlockPos(-40, 201, 3), ASBlocks.QUARTZ_CHARGER.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-40, 202, 3), ASBlocks.CRANK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-40, 201, 2), ASBlocks.CRANK.get().defaultBlockState()
                .setValue(net.industrialnexus.storage.block.QuartzFixtureBlock.FACING, net.minecraft.core.Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-42, 201, 3), ASBlocks.CRAFTING_UNIT.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-43, 201, 3), ASBlocks.CRAFTING_MONITOR.get().defaultBlockState(), Block.UPDATE_ALL);
        for (int i = 0; i < 5; i++) level.setBlock(new BlockPos(-42 - i, 202, 3), ASBlocks.CRAFTING_STORAGES.get(i).get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-44, 201, 3), ASBlocks.PATTERN_ACCESS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-45, 201, 3), ASBlocks.SPATIAL_PYLON.get().defaultBlockState(), Block.UPDATE_ALL);
        for (int i = 0; i < 3; i++) {
            BlockPos cable = new BlockPos(-46 - i, 201, 3);
            level.setBlock(cable, ASBlocks.DATA_CABLE.get().defaultBlockState(), Block.UPDATE_ALL);
            if (i > 0 && level.getBlockEntity(cable) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity facades) {
                facades.attach(net.minecraft.core.Direction.NORTH, (i == 1 ? net.minecraft.world.level.block.Blocks.BRICKS : net.minecraft.world.level.block.Blocks.OAK_PLANKS).defaultBlockState());
                if (i == 2) facades.attach(net.minecraft.core.Direction.UP, net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState());
            }
        }
        BlockPos partCable = new BlockPos(-49, 201, 3);
        level.setBlock(partCable, ASBlocks.DATA_CABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(partCable) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity host) {
            host.attachPart(net.minecraft.core.Direction.NORTH, net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.partState(ASBlocks.STORAGE_TERMINAL.get(), net.minecraft.core.Direction.NORTH));
            host.attachPart(net.minecraft.core.Direction.UP, net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.partState(ASBlocks.IMPORT_BUS.get(), net.minecraft.core.Direction.UP));
            host.attachPart(net.minecraft.core.Direction.WEST, net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.partState(ASBlocks.EXPORT_BUS.get(), net.minecraft.core.Direction.WEST));
        }
        level.setBlock(PORT.above(3), ASBlocks.P2P_TUNNEL.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(PORT.east(4).above(2), ASBlocks.SPATIAL_PORT.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(CONTROLLER.above(), ASBlocks.COVERED_CABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(3), ASBlocks.QUARTZ_CHARGER.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(4), ASBlocks.CIRCUIT_PRESS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(3).above(), ASBlocks.RESONANT_QUARTZ_ORE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(PORT.east(4).above(), ASBlocks.DEEPSLATE_RESONANT_QUARTZ_ORE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(IMPORT.above(), ASBlocks.STORAGE_BUS.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        // um padrão de tábuas no montador (a rede passa a saber fabricar) e um disco de fluidos com água e lava
        List<CraftPattern.Cell> cells = List.of(new CraftPattern.Cell(0, ItemVariant.of(Items.OAK_LOG)));
        ItemStack pattern = new ItemStack(ASItems.CRAFTING_PATTERN.get());
        pattern.set(ASComponents.PATTERN.get(), new CraftPattern(cells, new DiskContents.Entry(ItemVariant.of(Items.OAK_PLANKS), 4)));
        ((AssemblerBlockEntity) level.getBlockEntity(CRAFTING.above())).patternSlots().container().setItem(0, pattern);
        ItemStack fluidDisk = new ItemStack(ASItems.FLUID_DISK_4K.get());
        FluidDiskInventory fluids = new FluidDiskInventory(fluidDisk, () -> {});
        fluids.insert(FluidVariant.of(Fluids.WATER), 150 * FluidConstants.BUCKET, false);
        fluids.insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET / 2, false);
        ((DiskBayBlockEntity) level.getBlockEntity(BAY)).diskSlots().container().setItem(5, fluidDisk);
        // um cabo solto em cruz, para ver os braços
        level.setBlock(CABLE.above(), ASBlocks.DATA_CABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(CABLE.above(2), ASBlocks.DATA_CABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        net.industrialnexus.storage.block.DataCableBlock.paint(level, CABLE.above(2), net.industrialnexus.storage.block.CableColor.RED);

        ItemStack big = new ItemStack(ASItems.STORAGE_DISK_64K.get());
        DiskInventory first = new DiskInventory(big, () -> {});
        first.insert(ItemVariant.of(Items.COBBLESTONE), 123_456, false);
        first.insert(ItemVariant.of(Items.OAK_LOG), 2_048, false);
        first.insert(ItemVariant.of(Items.IRON_INGOT), 640, false);
        first.insert(ItemVariant.of(Items.DIAMOND), 37, false);
        first.insert(ItemVariant.of(Items.ENDER_PEARL), 1, false);
        ItemStack many = new ItemStack(ASItems.STORAGE_DISK_4K.get());
        DiskInventory second = new DiskInventory(many, () -> {});
        int types = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR || types >= 60) continue;
            if (second.insert(ItemVariant.of(item), 5 + types, false) > 0) types++;
        }
        DiskBayBlockEntity bay = (DiskBayBlockEntity) level.getBlockEntity(BAY);
        bay.diskSlots().container().setItem(0, big);
        bay.diskSlots().container().setItem(1, many);
        bay.diskSlots().container().setItem(7, new ItemStack(ASItems.STORAGE_DISK_256K.get()));
        charge(server);
    }
}
