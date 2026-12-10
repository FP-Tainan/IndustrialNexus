package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.block.MachineBlock;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.BreakerBlock;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.entity.BreakerBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Fatia 5b do Steelworks: os disjuntores cortando e deixando passar a energia entre dois fios. */
public class BreakerGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    /** Gerador → fio → ponto 0 do disjuntor; ponto 1 → fio → BatBox. O disjuntor fica no chão, sobre {@code support}. */
    private record Scene(BlockPos breaker, BlockPos breakerRel, MachineBlockEntity batbox) {}

    private static BlockPos connector(GameTestHelper helper, BlockPos below) {
        if (helper.getBlockState(below).isAir()) helper.setBlock(below, Blocks.STONE);
        BlockPos rel = below.above();
        helper.setBlock(rel, SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        return helper.absolutePos(rel);
    }

    private static BlockPos breaker(GameTestHelper helper, BreakerBlock block, BlockPos rel, Block support) {
        helper.setBlock(rel.below(), support);
        helper.setBlock(rel, block.defaultBlockState().setValue(BreakerBlock.FACING, Direction.DOWN));
        return helper.absolutePos(rel);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Vec3 hit) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, abs, false));
    }

    /** O contato do ponto {@code index} do disjuntor, em coordenadas do mundo: é ali que o jogador clica com o rolo. */
    private static Vec3 contact(GameTestHelper helper, BlockPos breaker, int index) {
        BreakerBlockEntity entity = (BreakerBlockEntity) helper.getLevel().getBlockEntity(breaker);
        ConnectionPoint point = new ConnectionPoint(breaker, index);
        return Vec3.atLowerCornerOf(breaker).add(entity.connectionOffset(point, point, WireType.COPPER));
    }

    private static void wire(GameTestHelper helper, WireType type, BlockPos connector, BlockPos breaker, int index) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(type).get(), 4);
        click(helper, player, coil, connector, Vec3.atCenterOf(connector));
        click(helper, player, coil, breaker, contact(helper, breaker, index));
    }

    private static WireNetwork wires(GameTestHelper helper) {
        return WireNetwork.get(helper.getLevel());
    }

    private static Scene scene(GameTestHelper helper, BreakerBlock block, Block support) {
        BlockPos generator = new BlockPos(1, 1, 1);
        BlockPos batboxPos = new BlockPos(7, 1, 1);
        BlockPos breakerRel = new BlockPos(4, 2, 1);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        BlockPos from = connector(helper, generator);
        BlockPos to = connector(helper, batboxPos);
        BlockPos breaker = breaker(helper, block, breakerRel, support);
        wire(helper, WireType.COPPER, from, breaker, 0);
        wire(helper, WireType.COPPER, to, breaker, 1);
        for (int i = 0; i < 2; i++) {
            int count = wires(helper).at(new ConnectionPoint(breaker, i)).size();
            helper.assertTrue(count == 1, "o ponto " + i + " do disjuntor deveria ter um fio: " + count);
        }
        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        return new Scene(breaker, breakerRel, helper.getBlockEntity(batboxPos, MachineBlockEntity.class));
    }

    private static boolean active(GameTestHelper helper, BlockPos breaker) {
        return helper.getLevel().getBlockState(breaker).getValue(BreakerBlock.ACTIVE);
    }

    /** Desligado, a BatBox fica vazia e não há sinal; a mão vazia liga a alavanca, sai sinal e a energia passa. */
    @GameTest(maxTicks = 300)
    public void breakerSwitchPassesOnlyWhenOn(GameTestHelper helper) {
        Scene scene = scene(helper, SWBlocks.BREAKER_SWITCH.get(), Blocks.STONE);
        AtomicBoolean on = new AtomicBoolean();
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(scene.batbox().getStoredEnergy() == 0, "desligado, a BatBox não deveria carregar: " + scene.batbox().getStoredEnergy());
            helper.assertFalse(helper.getLevel().hasNeighborSignal(scene.breaker().above()), "desligado, o disjuntor não deveria dar sinal");
            click(helper, helper.makeMockServerPlayerInLevel(), ItemStack.EMPTY, scene.breaker(), Vec3.atCenterOf(scene.breaker()));
            helper.assertTrue(active(helper, scene.breaker()), "a mão vazia deveria ligar o disjuntor");
            helper.assertTrue(helper.getLevel().hasNeighborSignal(scene.breaker().above()), "ligado, o disjuntor deveria dar sinal");
            on.set(true);
        });
        helper.succeedWhen(() -> {
            if (!on.get() || scene.batbox().getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia");
        });
    }

    /** Sobre um bloco de redstone o disjuntor corta; tirado o sinal, a energia passa. */
    @GameTest(maxTicks = 300)
    public void redstoneBreakerCutsWhilePowered(GameTestHelper helper) {
        Scene scene = scene(helper, SWBlocks.REDSTONE_BREAKER.get(), Blocks.REDSTONE_BLOCK);
        AtomicBoolean released = new AtomicBoolean();
        helper.runAtTickTime(60, () -> {
            helper.assertFalse(active(helper, scene.breaker()), "com sinal, o disjuntor deveria estar cortando");
            helper.assertTrue(scene.batbox().getStoredEnergy() == 0, "com sinal, a BatBox não deveria carregar: " + scene.batbox().getStoredEnergy());
            helper.setBlock(scene.breakerRel().below(), Blocks.STONE);
            released.set(true);
        });
        helper.succeedWhen(() -> {
            if (!released.get() || scene.batbox().getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia");
            helper.assertTrue(active(helper, scene.breaker()), "sem sinal, o disjuntor deveria deixar passar");
        });
    }

    /** Um fio por ponto, todos da mesma categoria; alta tensão só no de redstone. */
    @GameTest(maxTicks = 20)
    public void breakerTakesOneWirePerPointOfOneCategory(GameTestHelper helper) {
        BlockPos lever = breaker(helper, SWBlocks.BREAKER_SWITCH.get(), new BlockPos(1, 2, 3), Blocks.STONE);
        BlockPos redstone = breaker(helper, SWBlocks.REDSTONE_BREAKER.get(), new BlockPos(5, 2, 3), Blocks.STONE);
        BreakerBlockEntity leverEntity = (BreakerBlockEntity) helper.getLevel().getBlockEntity(lever);
        BreakerBlockEntity redstoneEntity = (BreakerBlockEntity) helper.getLevel().getBlockEntity(redstone);
        ConnectionPoint lever0 = new ConnectionPoint(lever, 0), lever1 = new ConnectionPoint(lever, 1);
        helper.assertFalse(leverEntity.canConnect(lever0, WireType.STEEL, 0), "o de alavanca não deveria aceitar alta tensão");
        helper.assertTrue(redstoneEntity.canConnect(new ConnectionPoint(redstone, 0), WireType.STEEL, 0), "o de redstone deveria aceitar alta tensão");

        BlockPos from = connector(helper, new BlockPos(1, 1, 7));
        wire(helper, WireType.COPPER, from, lever, 0);
        helper.assertTrue(wires(helper).at(lever0).size() == 1, "o ponto 0 deveria ter o fio de cobre");
        helper.assertFalse(leverEntity.canConnect(lever0, WireType.COPPER, 1), "o ponto 0 já tem fio");
        helper.assertFalse(leverEntity.canConnect(lever1, WireType.ELECTRUM, 0), "o ponto 1 não deveria aceitar outra categoria");
        helper.assertTrue(leverEntity.canConnect(lever1, WireType.COPPER_INSULATED, 0), "o ponto 1 deveria aceitar fio de baixa tensão");
        helper.succeed();
    }

    /** O martelo gira o disjuntor um quarto de volta, e o fio passa a prender no contato novo. */
    @GameTest(maxTicks = 20)
    public void hammerTurnsTheBreakerAndTheWireFollows(GameTestHelper helper) {
        BlockPos breaker = breaker(helper, SWBlocks.BREAKER_SWITCH.get(), new BlockPos(4, 2, 4), Blocks.STONE);
        BlockPos from = connector(helper, new BlockPos(1, 1, 4));
        wire(helper, WireType.COPPER, from, breaker, 0);
        ConnectionPoint point = new ConnectionPoint(breaker, 0);
        Vec3 before = offsetAt(helper, point);

        click(helper, helper.makeMockServerPlayerInLevel(), new ItemStack(CEItems.HAMMER.get()), breaker, Vec3.atCenterOf(breaker));
        int rotation = helper.getLevel().getBlockState(breaker).getValue(BreakerBlock.ROTATION);
        helper.assertTrue(rotation == 3, "o martelo deveria girar para trás um quarto de volta: " + rotation);
        helper.assertFalse(active(helper, breaker), "o martelo não deveria ligar o disjuntor");
        Vec3 after = offsetAt(helper, point);
        Vec3 expected = ((BreakerBlockEntity) helper.getLevel().getBlockEntity(breaker)).connectionOffset(point, point, WireType.COPPER);
        helper.assertTrue(after.distanceTo(expected) < 1.0E-6, "o fio deveria prender no contato girado: " + after + " ≠ " + expected);
        helper.assertTrue(after.distanceTo(before) > 0.1, "o contato deveria ter mudado de lugar: " + before + " → " + after);
        helper.succeed();
    }

    private static Vec3 offsetAt(GameTestHelper helper, ConnectionPoint point) {
        List<Connection> list = wires(helper).at(point);
        helper.assertTrue(list.size() == 1, "o ponto deveria ter um fio: " + list.size());
        Connection connection = list.getFirst();
        return connection.endA().equals(point) ? connection.offsetA() : connection.offsetB();
    }
}
