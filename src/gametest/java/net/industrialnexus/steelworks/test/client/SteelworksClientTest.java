package net.industrialnexus.steelworks.test.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.block.entity.CrudeBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * A coqueria e o alto-forno bruto montados no céu, acesos, fotografados de frente e de quina, e as duas telas no meio
 * do trabalho. As fotos vão para {@code build/run/clientGameTest/screenshots}.
 *
 * <p>Olhando para o sul, o leste fica à esquerda da foto: o alto-forno (x de 1 a 3) aparece à esquerda, a coqueria
 * (x de -3 a -1) à direita, e o bloco de ouro (x = -5) na ponta direita. As frentes olham para o norte, para a câmara.
 */
public class SteelworksClientTest implements FabricClientGameTest {
    private static final BlockPos OVEN = new BlockPos(-2, 201, 3);
    private static final BlockPos FURNACE = new BlockPos(2, 201, 3);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            singleplayer.getServer().runCommand("time set noon");
            context.runOnClient(minecraft -> {
                minecraft.getLanguageManager().setSelected("pt_br");
                minecraft.getLanguageManager().onResourceManagerReload(minecraft.getResourceManager());
            });
            // primeiro o chão e as caixas, depois o jogador, em criativo e voando: sem isso ele cai antes de haver
            // chão, a queda acumula e mata na foto seguinte
            singleplayer.getServer().runOnServer(SteelworksClientTest::build);
            singleplayer.getServer().runCommand("gamemode creative @a");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            singleplayer.getServer().runCommand("tp @a 0.5 201 -5.5 0 8");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_frente");

            singleplayer.getServer().runCommand("tp @a 7.5 205 -3.5 49 30");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_quina");

            singleplayer.getServer().runCommand("tp @a -6.5 204 9.5 225 25");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_costas");

            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            // a tela fecha sozinha a mais de 8 blocos do forno (stillValid): chega perto antes de abrir
            singleplayer.getServer().runCommand("tp @a 0.5 201 -1.5 0 10");
            context.waitTicks(5);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((CokeOvenBlockEntity) server.overworld().getBlockEntity(OVEN)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_coqueria");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((CrudeBlastFurnaceBlockEntity) server.overworld().getBlockEntity(FURNACE)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_alto_forno");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
        }
    }

    /** Chão de pedra, as duas caixas formadas com a frente para o norte e trabalho dentro das duas. */
    private static void build(MinecraftServer server) {
        ServerLevel level = server.overworld();
        for (int x = -7; x <= 7; x++) {
            for (int z = -6; z <= 10; z++) {
                level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        level.setBlock(new BlockPos(-5, 200, 3), Blocks.GOLD_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        box(level, OVEN, SWBlocks.COKE_BRICK.get());
        box(level, FURNACE, SWBlocks.BLAST_BRICK.get());
        SWMultiblocks.COKE_OVEN.tryForm(level, OVEN.north(), Direction.NORTH);
        SWMultiblocks.CRUDE_BLAST_FURNACE.tryForm(level, FURNACE.north(), Direction.NORTH);

        // um lote inteiro (16 coques, 8000 mB) e o segundo pela metade: a chama da tela fica no meio
        CokeOvenBlockEntity oven = (CokeOvenBlockEntity) level.getBlockEntity(OVEN);
        oven.inventory().setItem(CokeOvenBlockEntity.INPUT_SLOT, new ItemStack(Items.COAL, 32));
        for (int tick = 0; tick < 6002 + 3000; tick++) oven.serverTick();

        CrudeBlastFurnaceBlockEntity furnace = (CrudeBlastFurnaceBlockEntity) level.getBlockEntity(FURNACE);
        furnace.inventory().setItem(CrudeBlastFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_INGOT, 10));
        furnace.inventory().setItem(CrudeBlastFurnaceBlockEntity.FUEL_SLOT,
                new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", "coke")), 4));
        for (int tick = 0; tick < 700; tick++) furnace.serverTick();
    }

    private static void box(ServerLevel level, BlockPos center, Block brick) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlock(center.offset(dx, dy, dz), brick.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }
}
