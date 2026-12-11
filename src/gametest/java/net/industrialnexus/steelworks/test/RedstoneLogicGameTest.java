package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.block.RedstoneSwitchboardBlock;
import net.industrialnexus.steelworks.block.entity.RedstoneStateCellBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity.Setting;
import net.industrialnexus.steelworks.block.entity.RedstoneTimerBlockEntity;
import net.industrialnexus.steelworks.network.RedstoneConfigPayload;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatias 7w e 7x do Steelworks: a célula de estado (gravar, apagar, alternar), o temporizador (pulso, sinal de
 * controle) e o quadro de interruptores (de uma rede para outra, trocando e invertendo canais). Cada peça fica de pé sobre uma pedra (frente para baixo) e fala com conectores pelo fio de redstone.
 */
public class RedstoneLogicGameTest {
    private static RedstoneConnectorBlockEntity connector(GameTestHelper helper, BlockPos rel, boolean output, DyeColor channel) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.DOWN)
                .setValue(RedstoneConnectorBlock.OUTPUT, output).setValue(RedstoneConnectorBlock.CHANNEL, channel));
        return helper.getBlockEntity(rel, RedstoneConnectorBlockEntity.class);
    }

    private static <T extends RedstoneConnectorBlockEntity> T device(GameTestHelper helper, BlockPos rel, Block block, Class<T> type) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, block.defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.DOWN));
        return helper.getBlockEntity(rel, type);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
    }

    /** Liga dois pontos com o rolo de redstone, clicando como o jogador. */
    private static void wire(GameTestHelper helper, RedstoneConnectorBlockEntity a, RedstoneConnectorBlockEntity b) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.REDSTONE).get(), 4);
        click(helper, player, coil, a.getBlockPos());
        click(helper, player, coil, b.getBlockPos());
        helper.assertTrue(WireNetwork.get(helper.getLevel()).connected(a.point(), b.point()), "o rolo de redstone deveria ligar " + a.getBlockPos() + " a " + b.getBlockPos());
    }

    /** Liga um conector a um borne do quadro, clicando no quadro em {@code hit} (relativo à casa). */
    private static void wire(GameTestHelper helper, RedstoneConnectorBlockEntity a, RedstoneSwitchboardBlockEntity board, Vec3 hit, int index) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.REDSTONE).get(), 4);
        click(helper, player, coil, a.getBlockPos());
        BlockPos abs = board.getBlockPos();
        player.setItemInHand(InteractionHand.MAIN_HAND, coil);
        player.gameMode.useItemOn(player, helper.getLevel(), coil, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atLowerCornerOf(abs).add(hit), Direction.UP, abs, false));
        helper.assertTrue(WireNetwork.get(helper.getLevel()).connected(a.point(), board.point(index)),
                "o rolo deveria ligar " + a.getBlockPos() + " ao borne " + index + " do quadro");
    }

    private static String overlayKey(RedstoneSwitchboardBlockEntity board, Vec3 hit) {
        java.util.List<net.minecraft.network.chat.Component> lines = board.overlay(hit);
        return lines.size() == 1 && lines.getFirst().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text ? text.getKey() : "";
    }

    private static RedstoneSwitchboardBlockEntity board(GameTestHelper helper, BlockPos rel, Direction facing) {
        helper.setBlock(rel, SWBlocks.REDSTONE_SWITCHBOARD.get().defaultBlockState().setValue(RedstoneSwitchboardBlock.FACING, facing));
        return helper.getBlockEntity(rel, RedstoneSwitchboardBlockEntity.class);
    }

    /**
     * O vermelho da rede da esquerda vai ao verde-limão da direita, e o amarelo (parado) vai invertido ao azul. Tirada a
     * ligação do verde-limão, o canal dele volta a zero (no IE o valor ficava preso).
     */
    @GameTest(maxTicks = 100)
    public void switchboardRoutesAndInverts(GameTestHelper helper) {
        RedstoneSwitchboardBlockEntity board = board(helper, new BlockPos(4, 2, 3), Direction.NORTH);
        RedstoneConnectorBlockEntity in = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.RED);
        RedstoneConnectorBlockEntity lime = connector(helper, new BlockPos(7, 2, 1), true, DyeColor.LIME);
        RedstoneConnectorBlockEntity blue = connector(helper, new BlockPos(7, 2, 5), true, DyeColor.BLUE);
        // virado para o norte, a esquerda de quem olha de frente é o oeste
        wire(helper, in, board, new Vec3(0.25, 0.9, 0.2), RedstoneSwitchboardBlockEntity.LEFT);
        wire(helper, lime, board, new Vec3(0.75, 0.9, 0.2), RedstoneSwitchboardBlockEntity.RIGHT);
        wire(helper, blue, board, new Vec3(0.75, 0.9, 0.2), RedstoneSwitchboardBlockEntity.RIGHT);
        board.configure("addSetting", new Setting(DyeColor.RED, false, DyeColor.LIME).encode());
        board.configure("addSetting", new Setting(DyeColor.YELLOW, true, DyeColor.BLUE).encode());
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(lime.output() == 0, "sem sinal no vermelho, o verde-limão deveria estar em zero: " + lime.output());
            helper.assertTrue(blue.output() == 15, "o amarelo parado, invertido, deveria dar 15 no azul: " + blue.output());
            helper.setBlock(new BlockPos(0, 2, 1), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(lime.output() == 15, "o vermelho deveria passar ao verde-limão: " + lime.output());
            board.configure("removeSetting", DyeColor.LIME.getId());
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(lime.output() == 0, "tirada a ligação, o verde-limão deveria voltar a zero: " + lime.output());
            helper.assertTrue(blue.output() == 15, "a outra ligação deveria continuar: " + blue.output());
            helper.succeed();
        });
    }

    /**
     * Uma entrada vai a uma saída só, e cada saída recebe de uma só; a ligação passa pelo pacote numa chave; o rolo pega o
     * borne do lado clicado, ou o lado ainda vazio.
     */
    @GameTest
    public void switchboardSettingsAndTargets(GameTestHelper helper) {
        RedstoneSwitchboardBlockEntity board = board(helper, new BlockPos(2, 2, 2), Direction.NORTH);
        board.addSetting(new Setting(DyeColor.RED, false, DyeColor.LIME));
        board.addSetting(new Setting(DyeColor.RED, false, DyeColor.BLUE));
        helper.assertTrue(board.settings().equals(java.util.List.of(new Setting(DyeColor.RED, false, DyeColor.BLUE))),
                "a mesma entrada deveria trocar de saída: " + board.settings());
        board.addSetting(new Setting(DyeColor.WHITE, true, DyeColor.BLUE));
        helper.assertTrue(board.settings().equals(java.util.List.of(new Setting(DyeColor.WHITE, true, DyeColor.BLUE))),
                "a mesma saída deveria trocar de entrada: " + board.settings());
        Setting odd = new Setting(DyeColor.BLACK, true, DyeColor.PINK);
        helper.assertTrue(Setting.decode(odd.encode()).equals(odd), "a ligação deveria passar inteira pelo pacote");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atCenterOf(board.getBlockPos()).add(1.5, 0.0, 0.0));
        new RedstoneConfigPayload(board.getBlockPos(), "addSetting", odd.encode()).apply(player);
        helper.assertTrue(board.settings().contains(odd), "o pacote da tela deveria pôr a ligação");
        new RedstoneConfigPayload(board.getBlockPos(), "removeSetting", DyeColor.PINK.getId()).apply(player);
        helper.assertFalse(board.settings().contains(odd), "o pacote da tela deveria tirar a ligação");
        BlockPos abs = board.getBlockPos();
        helper.assertTrue(board.targetPoint(abs, new Vec3(0.25, 0.9, 0.2), WireType.REDSTONE).index() == RedstoneSwitchboardBlockEntity.LEFT,
                "virado para o norte, o lado oeste deveria ser a entrada");
        helper.assertTrue(board.targetPoint(abs, new Vec3(0.75, 0.9, 0.2), WireType.REDSTONE).index() == RedstoneSwitchboardBlockEntity.RIGHT,
                "virado para o norte, o lado leste deveria ser a saída");
        helper.assertTrue(overlayKey(board, new Vec3(0.25, 0.9, 0.2)).endsWith("io.input") && overlayKey(board, new Vec3(0.75, 0.9, 0.2)).endsWith("io.output")
                && board.overlay(new Vec3(0.5, 0.4, 0.2)).isEmpty(), "a mira com a chave de fenda deveria dizer a entrada e a saída só em cima do quadro");
        RedstoneSwitchboardBlockEntity east = board(helper, new BlockPos(5, 2, 2), Direction.EAST);
        helper.assertTrue(east.targetPoint(east.getBlockPos(), new Vec3(0.8, 0.9, 0.25), WireType.REDSTONE).index() == RedstoneSwitchboardBlockEntity.LEFT,
                "virado para o leste, o lado norte deveria ser a entrada");
        RedstoneConnectorBlockEntity in = connector(helper, new BlockPos(5, 2, 5), false, DyeColor.WHITE);
        wire(helper, in, east, new Vec3(0.8, 0.9, 0.75), RedstoneSwitchboardBlockEntity.RIGHT);
        helper.assertTrue(east.targetPoint(east.getBlockPos(), new Vec3(0.8, 0.9, 0.75), WireType.REDSTONE).index() == RedstoneSwitchboardBlockEntity.LEFT,
                "com fio só na saída, o rolo deveria ir à entrada vazia");
        helper.succeed();
    }

    /** Canais diferentes: o vermelho grava, o valor fica depois que o sinal some, e o azul apaga. */
    @GameTest(maxTicks = 120)
    public void stateCellKeepsTheValueUntilReset(GameTestHelper helper) {
        RedstoneConnectorBlockEntity set = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.RED);
        RedstoneConnectorBlockEntity reset = connector(helper, new BlockPos(1, 2, 5), false, DyeColor.BLUE);
        RedstoneStateCellBlockEntity cell = device(helper, new BlockPos(4, 2, 3), SWBlocks.REDSTONE_STATE_CELL.get(), RedstoneStateCellBlockEntity.class);
        RedstoneConnectorBlockEntity out = connector(helper, new BlockPos(7, 2, 3), true, DyeColor.LIME);
        cell.configure("redstoneChannelSet", DyeColor.RED.getId());
        cell.configure("redstoneChannelReset", DyeColor.BLUE.getId());
        cell.configure("redstoneChannel", DyeColor.LIME.getId());
        wire(helper, set, cell);
        wire(helper, reset, cell);
        wire(helper, cell, out);
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(out.output() == 0, "sem gravar, a saída deveria estar em zero: " + out.output());
            helper.setBlock(new BlockPos(0, 2, 1), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(out.output() == 15, "o sinal de gravar deveria chegar à saída: " + out.output());
            helper.setBlock(new BlockPos(0, 2, 1), Blocks.AIR);
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(cell.output() == 15 && out.output() == 15, "tirado o sinal de gravar, a célula deveria guardar o 15: " + out.output());
            helper.setBlock(new BlockPos(0, 2, 5), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(cell.output() == 0 && out.output() == 0, "o sinal de apagar deveria zerar a célula: " + out.output());
            helper.succeed();
        });
    }

    /** Gravar e apagar no mesmo canal: cada pulso liga ou desliga, e o sinal parado não vira de novo. */
    @GameTest(maxTicks = 120)
    public void stateCellTogglesWhenSetAndResetMatch(GameTestHelper helper) {
        RedstoneConnectorBlockEntity in = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.RED);
        RedstoneStateCellBlockEntity cell = device(helper, new BlockPos(4, 2, 3), SWBlocks.REDSTONE_STATE_CELL.get(), RedstoneStateCellBlockEntity.class);
        RedstoneConnectorBlockEntity out = connector(helper, new BlockPos(7, 2, 3), true, DyeColor.LIME);
        cell.configure("redstoneChannelSet", DyeColor.RED.getId());
        cell.configure("redstoneChannelReset", DyeColor.RED.getId());
        cell.configure("redstoneChannel", DyeColor.LIME.getId());
        wire(helper, in, cell);
        wire(helper, cell, out);
        BlockPos lever = new BlockPos(0, 2, 1);
        helper.runAtTickTime(5, () -> helper.setBlock(lever, Blocks.REDSTONE_BLOCK));
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(out.output() == 15, "o primeiro pulso deveria ligar: " + out.output());
            helper.setBlock(lever, Blocks.AIR);
        });
        helper.runAtTickTime(35, () -> {
            helper.assertTrue(out.output() == 15, "o fim do pulso não deveria desligar: " + out.output());
            helper.setBlock(lever, Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(out.output() == 0, "o segundo pulso deveria desligar: " + out.output());
            helper.setBlock(lever, Blocks.AIR);
        });
        helper.runAtTickTime(65, () -> {
            helper.assertTrue(out.output() == 0, "e continuar desligado: " + out.output());
            helper.succeed();
        });
    }

    /**
     * Intervalo de 10 batidas: em 100 batidas, 10 pulsos de duas batidas (como no IE: depois de recomeçar, a contagem
     * está em zero e o pulso só cai na batida seguinte); e nada sai para o mundo.
     */
    @GameTest(maxTicks = 160)
    public void timerPulsesOnEveryInterval(GameTestHelper helper) {
        RedstoneTimerBlockEntity timer = device(helper, new BlockPos(2, 2, 2), SWBlocks.REDSTONE_TIMER.get(), RedstoneTimerBlockEntity.class);
        RedstoneConnectorBlockEntity out = connector(helper, new BlockPos(6, 2, 2), true, DyeColor.RED);
        timer.configure("timerSetting", 10);
        timer.configure("redstoneChannel", DyeColor.RED.getId());
        wire(helper, timer, out);
        BlockPos abs = timer.getBlockPos();
        int[] pulses = {0};
        int[] run = {0};
        int[] worldSignal = {0};
        helper.onEachTick(() -> {
            long tick = helper.getTick();
            if (tick < 20 || tick >= 120) return;
            for (Direction side : Direction.values()) worldSignal[0] = Math.max(worldSignal[0], helper.getLevel().getSignal(abs, side));
            if (out.output() != 15) {
                run[0] = 0;
                return;
            }
            if (run[0]++ == 0) pulses[0]++;
            helper.assertTrue(run[0] <= 2, "o pulso deveria durar duas batidas (na batida " + tick + ")");
        });
        helper.runAtTickTime(125, () -> {
            helper.assertTrue(pulses[0] >= 9 && pulses[0] <= 11, "em 100 batidas, deveria pulsar 10 vezes: " + pulses[0]);
            helper.assertTrue(worldSignal[0] == 0, "o temporizador não deveria soltar sinal no mundo: " + worldSignal[0]);
            helper.succeed();
        });
    }

    /** Exigindo controle, parado sem sinal no azul; com o sinal, volta a pulsar. */
    @GameTest(maxTicks = 140)
    public void timerWaitsForTheControlSignal(GameTestHelper helper) {
        RedstoneConnectorBlockEntity control = connector(helper, new BlockPos(1, 2, 5), false, DyeColor.BLUE);
        RedstoneTimerBlockEntity timer = device(helper, new BlockPos(4, 2, 2), SWBlocks.REDSTONE_TIMER.get(), RedstoneTimerBlockEntity.class);
        RedstoneConnectorBlockEntity out = connector(helper, new BlockPos(7, 2, 2), true, DyeColor.RED);
        timer.configure("timerSetting", 8);
        timer.configure("redstoneChannel", DyeColor.RED.getId());
        timer.configure("redstoneChannelControl", DyeColor.BLUE.getId());
        timer.configure("requireControlSignal", 1);
        wire(helper, control, timer);
        wire(helper, timer, out);
        int[] before = {0};
        int[] after = {0};
        boolean[] high = {false};
        helper.onEachTick(() -> {
            boolean now = out.output() == 15;
            if (now && !high[0]) {
                if (helper.getTick() < 50) before[0]++;
                else after[0]++;
            }
            high[0] = now;
        });
        helper.runAtTickTime(50, () -> helper.setBlock(new BlockPos(0, 2, 5), Blocks.REDSTONE_BLOCK));
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(before[0] == 0, "sem o sinal de controle, não deveria pulsar: " + before[0]);
            helper.assertTrue(after[0] >= 4, "com o sinal de controle, deveria pulsar a cada 8 batidas: " + after[0]);
            helper.succeed();
        });
    }

    /** As telas: os canais da célula e o intervalo, o canal e a caixa do temporizador; o intervalo fica entre 8 e 200. */
    @GameTest
    public void configurationPacketsReachTheDevices(GameTestHelper helper) {
        RedstoneStateCellBlockEntity cell = device(helper, new BlockPos(1, 2, 1), SWBlocks.REDSTONE_STATE_CELL.get(), RedstoneStateCellBlockEntity.class);
        RedstoneTimerBlockEntity timer = device(helper, new BlockPos(3, 2, 1), SWBlocks.REDSTONE_TIMER.get(), RedstoneTimerBlockEntity.class);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atCenterOf(cell.getBlockPos()).add(1.0, 0.0, 1.5));
        new RedstoneConfigPayload(cell.getBlockPos(), "redstoneChannelSet", DyeColor.ORANGE.getId()).apply(player);
        new RedstoneConfigPayload(cell.getBlockPos(), "redstoneChannelReset", DyeColor.CYAN.getId()).apply(player);
        new RedstoneConfigPayload(cell.getBlockPos(), "redstoneChannel", DyeColor.PINK.getId()).apply(player);
        helper.assertTrue(cell.setChannel() == DyeColor.ORANGE && cell.resetChannel() == DyeColor.CYAN && cell.channel() == DyeColor.PINK,
                "a célula deveria guardar os três canais: " + cell.setChannel() + " " + cell.resetChannel() + " " + cell.channel());
        new RedstoneConfigPayload(timer.getBlockPos(), "timerSetting", 40).apply(player);
        new RedstoneConfigPayload(timer.getBlockPos(), "redstoneChannelControl", DyeColor.GREEN.getId()).apply(player);
        new RedstoneConfigPayload(timer.getBlockPos(), "requireControlSignal", 1).apply(player);
        new RedstoneConfigPayload(timer.getBlockPos(), "redstoneChannel", DyeColor.PURPLE.getId()).apply(player);
        helper.assertTrue(timer.timerSetting() == 40 && timer.controlChannel() == DyeColor.GREEN && timer.requireControlSignal()
                && timer.channel() == DyeColor.PURPLE, "o temporizador deveria guardar o intervalo, os canais e a caixa");
        new RedstoneConfigPayload(timer.getBlockPos(), "timerSetting", 5000).apply(player);
        helper.assertTrue(timer.timerSetting() == RedstoneTimerBlockEntity.TIMER_MAX, "o intervalo não deveria passar de 200: " + timer.timerSetting());
        helper.assertTrue(RedstoneTimerBlockEntity.timeFormatted(8).getString().contains("8")
                && RedstoneTimerBlockEntity.timeFormatted(40).getString().contains("2"), "o texto do intervalo deveria vir em tiques e em segundos");
        helper.succeed();
    }
}
