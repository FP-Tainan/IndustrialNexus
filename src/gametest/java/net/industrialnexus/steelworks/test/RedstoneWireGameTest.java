package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.BreakerBlock;
import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.block.RedstoneProbeBlock;
import net.industrialnexus.steelworks.block.entity.BreakerBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneProbeBlockEntity;
import net.industrialnexus.steelworks.network.RedstoneConfigPayload;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7v do Steelworks: o fio de redstone, o conector (entrada e saída, 16 canais) e a sonda de comparador. Cada
 * conector fica de pé sobre uma pedra (frente para baixo).
 */
public class RedstoneWireGameTest {
    /** Põe um conector de redstone em {@code rel}, preso à pedra de baixo. */
    private static RedstoneConnectorBlockEntity connector(GameTestHelper helper, BlockPos rel, boolean output, DyeColor channel) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.DOWN)
                .setValue(RedstoneConnectorBlock.OUTPUT, output).setValue(RedstoneConnectorBlock.CHANNEL, channel));
        return helper.getBlockEntity(rel, RedstoneConnectorBlockEntity.class);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Vec3 hit) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, abs, false));
    }

    /** Liga dois pontos com o rolo de redstone, clicando como o jogador. */
    private static void wire(GameTestHelper helper, BlockPos absA, Vec3 hitA, BlockPos absB, Vec3 hitB) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.REDSTONE).get(), 4);
        click(helper, player, coil, absA, hitA);
        click(helper, player, coil, absB, hitB);
    }

    private static void wire(GameTestHelper helper, RedstoneConnectorBlockEntity a, RedstoneConnectorBlockEntity b) {
        wire(helper, a.getBlockPos(), Vec3.atCenterOf(a.getBlockPos()), b.getBlockPos(), Vec3.atCenterOf(b.getBlockPos()));
        helper.assertTrue(WireNetwork.get(helper.getLevel()).connected(a.point(), b.point()), "o rolo de redstone deveria ligar " + a.getBlockPos() + " a " + b.getBlockPos());
    }

    private static boolean lit(GameTestHelper helper, BlockPos rel) {
        return helper.getBlockState(rel).getValue(RedstoneLampBlock.LIT);
    }

    /** A entrada leva o sinal pelo fio; a saída prende forte no bloco de apoio e fraco dos lados, e solta quando ele some. */
    @GameTest(maxTicks = 120)
    public void inputReachesOutputOnTheSameChannel(GameTestHelper helper) {
        RedstoneConnectorBlockEntity input = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.WHITE);
        RedstoneConnectorBlockEntity output = connector(helper, new BlockPos(5, 2, 1), true, DyeColor.WHITE);
        wire(helper, input, output);
        helper.setBlock(new BlockPos(6, 1, 1), Blocks.REDSTONE_LAMP); // ao lado da pedra de apoio da saída
        helper.setBlock(new BlockPos(5, 2, 2), Blocks.REDSTONE_LAMP); // ao lado da própria saída
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(output.output() == 0, "sem sinal na entrada, a saída deveria estar em zero: " + output.output());
            helper.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(output.output() == 15, "o bloco de redstone deveria chegar à saída com 15: " + output.output());
            BlockPos support = helper.absolutePos(new BlockPos(5, 1, 1));
            helper.assertTrue(helper.getLevel().getDirectSignalTo(support) == 15, "a saída deveria prender forte na pedra de apoio");
            helper.assertTrue(lit(helper, new BlockPos(6, 1, 1)), "a lâmpada ao lado da pedra deveria acender");
            helper.assertTrue(lit(helper, new BlockPos(5, 2, 2)), "a lâmpada ao lado da saída deveria acender");
            helper.setBlock(new BlockPos(1, 2, 2), Blocks.AIR);
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(output.output() == 0, "tirado o bloco, a saída deveria voltar a zero: " + output.output());
            helper.assertFalse(lit(helper, new BlockPos(6, 1, 1)), "a lâmpada deveria apagar");
            helper.succeed();
        });
    }

    /** Cada canal é uma linha à parte: a saída branca não vê o vermelho. */
    @GameTest(maxTicks = 60)
    public void channelsKeepSignalsApart(GameTestHelper helper) {
        RedstoneConnectorBlockEntity input = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.RED);
        RedstoneConnectorBlockEntity white = connector(helper, new BlockPos(5, 2, 1), true, DyeColor.WHITE);
        RedstoneConnectorBlockEntity red = connector(helper, new BlockPos(5, 2, 4), true, DyeColor.RED);
        wire(helper, input, white);
        wire(helper, input, red);
        // do lado de fora: bloco posto no caminho de um fio corta o fio, como no IE
        helper.setBlock(new BlockPos(0, 2, 1), Blocks.REDSTONE_BLOCK);
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(red.output() == 15, "a saída vermelha deveria ver o sinal: " + red.output());
            helper.assertTrue(white.output() == 0, "a saída branca não deveria ver o vermelho: " + white.output());
            helper.succeed();
        });
    }

    /** Duas entradas no mesmo canal: vale a mais forte; tirada ela, sobra a outra. */
    @GameTest(maxTicks = 80)
    public void strongestInputWins(GameTestHelper helper) {
        RedstoneConnectorBlockEntity strong = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.WHITE);
        RedstoneConnectorBlockEntity weak = connector(helper, new BlockPos(5, 1, 4), false, DyeColor.WHITE);
        RedstoneConnectorBlockEntity output = connector(helper, new BlockPos(5, 2, 1), true, DyeColor.WHITE);
        wire(helper, strong, output);
        wire(helper, weak, output);
        // bloco de redstone e três de pó: o pó encostado na entrada fraca tem força 13
        helper.setBlock(new BlockPos(1, 1, 4), Blocks.REDSTONE_BLOCK);
        for (int x = 2; x <= 4; x++) {
            helper.setBlock(new BlockPos(x, 0, 4), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 1, 4), Blocks.REDSTONE_WIRE);
        }
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(output.output() == 15, "com as duas, deveria valer a mais forte: " + output.output());
            helper.setBlock(new BlockPos(1, 2, 2), Blocks.AIR);
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(output.output() == 13, "sem a forte, deveria sobrar o pó com 13: " + output.output());
            helper.succeed();
        });
    }

    /**
     * Uma saída encostada numa entrada da mesma rede e do mesmo canal: a entrada não lê a vizinha
     * ({@code acceptSignalFrom}); senão, a rede ficaria presa no 15 depois de tirado o sinal.
     */
    @GameTest(maxTicks = 80)
    public void neighbourOnTheSameNetIsIgnored(GameTestHelper helper) {
        RedstoneConnectorBlockEntity input = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.WHITE);
        RedstoneConnectorBlockEntity output = connector(helper, new BlockPos(2, 2, 1), true, DyeColor.WHITE);
        RedstoneConnectorBlockEntity source = connector(helper, new BlockPos(5, 2, 5), false, DyeColor.WHITE);
        wire(helper, input, output);
        wire(helper, source, input);
        helper.setBlock(new BlockPos(6, 2, 5), Blocks.REDSTONE_BLOCK);
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(output.output() == 15, "a fonte deveria chegar à saída: " + output.output());
            helper.setBlock(new BlockPos(6, 2, 5), Blocks.AIR);
        });
        helper.runAtTickTime(35, () -> {
            helper.assertTrue(output.output() == 0, "sem a fonte, a saída vizinha não deveria se prender: " + output.output());
            helper.succeed();
        });
    }

    /** Quebrada a entrada, os fios caem como rolos e a saída volta a zero. */
    @GameTest(maxTicks = 60)
    public void breakingTheInputClearsTheNet(GameTestHelper helper) {
        RedstoneConnectorBlockEntity input = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.WHITE);
        RedstoneConnectorBlockEntity output = connector(helper, new BlockPos(5, 2, 1), true, DyeColor.WHITE);
        wire(helper, input, output);
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(output.output() == 15, "a saída deveria estar ligada: " + output.output());
            helper.destroyBlock(new BlockPos(1, 2, 1));
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(WireNetwork.get(helper.getLevel()).at(output.point()).isEmpty(), "o fio deveria ter saído com a entrada");
            helper.assertItemEntityPresent(SWItems.WIRE_COILS.get(WireType.REDSTONE).get(), new BlockPos(1, 2, 1), 2.0);
            helper.assertTrue(output.output() == 0, "sem a entrada, a saída deveria voltar a zero: " + output.output());
            helper.succeed();
        });
    }

    /** O disjuntor aceita fio de redstone; ligado, une as duas redes; desligado, separa. */
    @GameTest(maxTicks = 80)
    public void breakerJoinsRedstoneNets(GameTestHelper helper) {
        RedstoneConnectorBlockEntity input = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.WHITE);
        RedstoneConnectorBlockEntity output = connector(helper, new BlockPos(7, 2, 1), true, DyeColor.WHITE);
        BlockPos breakerRel = new BlockPos(4, 2, 3);
        helper.setBlock(breakerRel.below(), Blocks.STONE);
        helper.setBlock(breakerRel, SWBlocks.BREAKER_SWITCH.get().defaultBlockState().setValue(BreakerBlock.FACING, Direction.DOWN));
        BlockPos breaker = helper.absolutePos(breakerRel);
        BreakerBlockEntity entity = (BreakerBlockEntity) helper.getLevel().getBlockEntity(breaker);
        for (int index = 0; index < 2; index++) {
            ConnectionPoint point = new ConnectionPoint(breaker, index);
            Vec3 contact = Vec3.atLowerCornerOf(breaker).add(entity.connectionOffset(point, point, WireType.REDSTONE));
            RedstoneConnectorBlockEntity end = index == 0 ? input : output;
            wire(helper, end.getBlockPos(), Vec3.atCenterOf(end.getBlockPos()), breaker, contact);
            helper.assertTrue(WireNetwork.get(helper.getLevel()).at(point).size() == 1, "o ponto " + index + " do disjuntor deveria ter o fio de redstone");
        }
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(output.output() == 0, "desligado, o disjuntor deveria separar as redes: " + output.output());
            click(helper, helper.makeMockServerPlayerInLevel(), ItemStack.EMPTY, breaker, Vec3.atCenterOf(breaker));
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(output.output() == 15, "ligado, o disjuntor deveria juntar as redes: " + output.output());
            helper.succeed();
        });
    }

    /** A sonda lê o comparador do baú em que está presa; abaixo do limiar, manda zero. */
    @GameTest(maxTicks = 100)
    public void probeSendsTheComparatorSignal(GameTestHelper helper) {
        BlockPos chestRel = new BlockPos(1, 1, 1);
        helper.setBlock(chestRel, Blocks.CHEST);
        Container chest = helper.getBlockEntity(chestRel, net.minecraft.world.level.block.entity.ChestBlockEntity.class);
        for (int slot = 0; slot < 14; slot++) chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64)); // 14/27 cheio: força 8
        BlockPos probeRel = chestRel.above();
        helper.setBlock(probeRel, SWBlocks.CONNECTOR_PROBE.get().defaultBlockState().setValue(RedstoneProbeBlock.FACING, Direction.DOWN)
                .setValue(RedstoneProbeBlock.SENDING, DyeColor.BLUE).setValue(RedstoneProbeBlock.CHANNEL, DyeColor.WHITE));
        RedstoneProbeBlockEntity probe = helper.getBlockEntity(probeRel, RedstoneProbeBlockEntity.class);
        RedstoneConnectorBlockEntity output = connector(helper, new BlockPos(5, 2, 1), true, DyeColor.BLUE);
        wire(helper, probe, output);
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(probe.sent() == 8, "a sonda deveria ler 8 no baú: " + probe.sent());
            helper.assertTrue(output.output() == 8, "a saída azul deveria receber o 8 da sonda: " + output.output());
            probe.configure("outputThreshold", 9);
        });
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(probe.sent() == 0, "abaixo do limiar, a sonda deveria mandar zero: " + probe.sent());
            helper.assertTrue(output.output() == 0, "a saída azul deveria voltar a zero: " + output.output());
            helper.succeed();
        });
    }

    /** O pacote da tela (o botão de modo e o de canal) muda o estado do conector ao alcance do jogador. */
    @GameTest(maxTicks = 20)
    public void configurationPacketChangesModeAndChannel(GameTestHelper helper) {
        RedstoneConnectorBlockEntity connector = connector(helper, new BlockPos(3, 2, 3), false, DyeColor.WHITE);
        BlockPos pos = connector.getBlockPos();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atCenterOf(pos).add(1.5, 0.0, 0.0));
        new RedstoneConfigPayload(pos, "ioMode", 1).apply(player);
        new RedstoneConfigPayload(pos, "redstoneChannel", DyeColor.LIME.getId()).apply(player);
        helper.assertTrue(connector.isRSOutput(), "o botão de modo deveria pôr o conector na saída");
        helper.assertTrue(connector.channel() == DyeColor.LIME, "o botão de canal deveria pôr o verde-limão: " + connector.channel());
        player.setPos(Vec3.atCenterOf(pos).add(40.0, 0.0, 0.0));
        new RedstoneConfigPayload(pos, "redstoneChannel", DyeColor.RED.getId()).apply(player);
        helper.assertTrue(connector.channel() == DyeColor.LIME, "longe do conector, o pacote não deveria valer");
        helper.succeed();
    }
}
