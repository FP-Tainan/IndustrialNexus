package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.ElectricLanternBlock;
import net.industrialnexus.steelworks.block.entity.ElectricLanternBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fatia 7as: a lanterna elétrica do IE. */
public class ElectricLanternGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    private static ElectricLanternBlockEntity lantern(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel, SWBlocks.ELECTRIC_LANTERN.get());
        return helper.getBlockEntity(rel, ElectricLanternBlockEntity.class);
    }

    private static boolean lit(ElectricLanternBlockEntity lantern) {
        return lantern.getBlockState().getValue(ElectricLanternBlock.ACTIVE);
    }

    /** Um jogador de mentira usa o item no bloco em {@code abs}, de perto. */
    private static void useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs) {
        player.setPos(Vec3.atCenterOf(abs).add(1.5, 0.0, 0.0));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    private static void wire(GameTestHelper helper, BlockPos a, BlockPos b) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER).get(), 4);
        useOn(helper, player, coil, a);
        useOn(helper, player, coil, b);
    }

    /** O gerador acende duas lanternas em fila: a energia passa pela primeira até a segunda. */
    @GameTest(maxTicks = 200)
    public void generatorLightsLanternsInARow(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 1, 1);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(generator.above(), SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        ElectricLanternBlockEntity first = lantern(helper, new BlockPos(3, 3, 1));
        ElectricLanternBlockEntity second = lantern(helper, new BlockPos(5, 3, 1));
        wire(helper, helper.absolutePos(generator.above()), first.getBlockPos());
        wire(helper, first.getBlockPos(), second.getBlockPos());
        WireNetwork wires = WireNetwork.get(helper.getLevel());
        helper.assertTrue(wires.at(first.getBlockPos()).size() == 2, "a primeira lanterna deveria segurar os dois fios");
        helper.assertFalse(lit(first) || lit(second), "sem energia, nenhuma deveria acender");
        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        helper.succeedWhen(() -> {
            helper.assertTrue(lit(first), "a primeira lanterna deveria acender");
            helper.assertTrue(lit(second), "a segunda deveria acender com a energia que passa pela primeira");
            helper.assertTrue(helper.getLevel().getLightEmission(first.getBlockPos()) == 15, "acesa, deveria dar luz 15");
        });
    }

    /** {@code tickServer}: gasta 1 Flux por tique; sem, apaga. Cheia, guarda só 10. */
    @GameTest(maxTicks = 40)
    public void burnsOneFluxPerTickThenGoesDark(GameTestHelper helper) {
        ElectricLanternBlockEntity lantern = lantern(helper, new BlockPos(2, 2, 2));
        lantern.setStoredEnergy(Voltages.energy(50));
        helper.assertTrue(lantern.storedEnergy() == ElectricLanternBlockEntity.CAPACITY, "deveria guardar só 10 Flux: " + lantern.storedEnergy());
        lantern.setStoredEnergy(Voltages.energy(3));
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(lit(lantern), "com energia, deveria acender no primeiro tique");
            helper.assertTrue(lantern.storedEnergy() == Voltages.energy(2), "deveria ter gasto 1 Flux: " + lantern.storedEnergy());
        });
        helper.runAfterDelay(6, () -> {
            helper.assertFalse(lit(lantern), "sem energia, deveria apagar");
            helper.assertTrue(lantern.storedEnergy() == 0, "não deveria sobrar nada: " + lantern.storedEnergy());
            helper.assertTrue(helper.getLevel().getLightEmission(lantern.getBlockPos()) == 0, "apagada, não dá luz");
            helper.succeed();
        });
    }

    /** {@code shouldCancel}: acesa, monstro não nasce a 32 blocos; bicho manso nasce; longe, também. */
    @GameTest(maxTicks = 40)
    public void keepsMonstersFromSpawningNearby(GameTestHelper helper) {
        ElectricLanternBlockEntity lantern = lantern(helper, new BlockPos(2, 2, 2));
        Vec3 center = Vec3.atCenterOf(lantern.getBlockPos());
        Mob zombie = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.NATURAL);
        Mob pig = EntityTypes.PIG.create(helper.getLevel(), EntitySpawnReason.NATURAL);
        helper.assertTrue(zombie != null && pig != null, "deveria criar o zumbi e o porco");
        helper.assertTrue(lantern.interdictionRangeSquared() == 0.0, "apagada, não deveria proteger nada");
        lantern.setStoredEnergy(ElectricLanternBlockEntity.CAPACITY);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(lit(lantern), "deveria ter acendido");
            zombie.setPos(center.add(20.0, 0.0, 20.0));
            helper.assertTrue(SpawnInterdiction.blocked(helper.getLevel(), zombie), "a 28 blocos, o zumbi não deveria nascer");
            pig.setPos(center.add(3.0, 0.0, 0.0));
            helper.assertFalse(SpawnInterdiction.blocked(helper.getLevel(), pig), "o porco não é monstro e deveria nascer");
            // bem acima de todas as arenas, longe de qualquer lanterna das outras provas
            zombie.setPos(center.add(0.0, 120.0, 0.0));
            helper.assertFalse(SpawnInterdiction.blocked(helper.getLevel(), zombie), "a 120 blocos, o zumbi deveria nascer");
            helper.succeed();
        });
    }

    /** O martelo vira de cabeça para baixo e o fio passa a prender em cima; o alicate tira o fio, que cai como rolo. */
    @GameTest(maxTicks = 40)
    public void hammerFlipsAndCutterFreesWires(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 2, 1), SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        ElectricLanternBlockEntity lantern = lantern(helper, new BlockPos(4, 3, 1));
        BlockPos pos = lantern.getBlockPos();
        wire(helper, helper.absolutePos(new BlockPos(1, 2, 1)), pos);
        WireNetwork wires = WireNetwork.get(helper.getLevel());
        helper.assertTrue(wires.at(pos).size() == 1, "deveria ter o fio");
        helper.assertTrue(lantern.getBlockState().getValue(ElectricLanternBlock.FACING) == Direction.DOWN, "posta, fica virada para baixo");
        helper.assertTrue(Math.abs(offsetAt(wires.at(pos).getFirst(), pos).y - 0.0625) < 1e-6, "pendurada, o fio prende embaixo");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        useOn(helper, player, new ItemStack(CEItems.HAMMER.get()), pos);
        helper.assertTrue(helper.getLevel().getBlockState(pos).getValue(ElectricLanternBlock.FACING) == Direction.UP, "o martelo deveria virá-la");
        helper.assertTrue(Math.abs(offsetAt(wires.at(pos).getFirst(), pos).y - 0.9375) < 1e-6, "virada, o fio deveria prender em cima");
        useOn(helper, player, new ItemStack(CEItems.CUTTER.get()), pos);
        helper.assertTrue(wires.at(pos).isEmpty(), "o alicate deveria tirar o fio");
        helper.succeed();
    }

    private static Vec3 offsetAt(Connection connection, BlockPos pos) {
        return connection.endA().pos().equals(pos) ? connection.offsetA() : connection.offsetB();
    }

    /** {@code canConnectCable}: fio de baixa tensão, quantos forem; outro não. */
    @GameTest
    public void acceptsOnlyLowVoltageWires(GameTestHelper helper) {
        ElectricLanternBlockEntity lantern = lantern(helper, new BlockPos(2, 2, 2));
        ConnectionPoint point = lantern.point();
        helper.assertTrue(lantern.canConnect(point, WireType.COPPER, 3), "fio de cobre, mesmo com outros, deveria prender");
        helper.assertTrue(lantern.canConnect(point, WireType.COPPER_INSULATED, 0), "fio de cobre isolado deveria prender");
        for (WireType other : List.of(WireType.ELECTRUM, WireType.STEEL, WireType.REDSTONE)) {
            helper.assertFalse(lantern.canConnect(point, other, 0), "não deveria aceitar " + other);
        }
        helper.succeed();
    }
}
