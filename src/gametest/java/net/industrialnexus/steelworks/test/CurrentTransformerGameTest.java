package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.block.MachineBlock;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.CurrentTransformerBlock;
import net.industrialnexus.steelworks.block.entity.CurrentTransformerBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bj do Steelworks: o transformador de corrente ({@code EnergyMeterBlock} do IE) tem dois blocos, fica de
 * frente para quem o pôs, sai inteiro quando uma metade quebra, prende um fio de energia em cada lado do alto (da
 * mesma categoria) e mede a potência que passa de um para o outro, com o comparador na base.
 */
public class CurrentTransformerGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    /** Clica com {@code stack} na face de cima do bloco {@code abs}, no ponto {@code x}, {@code z} dele. */
    private static void clickTop(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, double x, double z) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = new Vec3(abs.getX() + x, abs.getY() + 1.0, abs.getZ() + z);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, abs, false));
    }

    /** As duas metades em {@code rel}, viradas para {@code facing} (absoluto); devolve a de baixo, absoluta. */
    private static BlockPos meter(GameTestHelper helper, BlockPos rel, Direction facing) {
        BlockState state = SWBlocks.CURRENT_TRANSFORMER.get().defaultBlockState().setValue(CurrentTransformerBlock.FACING, facing);
        helper.setBlock(rel, state);
        helper.setBlock(rel.above(), state.setValue(CurrentTransformerBlock.DUMMY, true));
        return helper.absolutePos(rel);
    }

    /** Posto olhando para o sul, ele fica de frente para o norte, com a metade de cima por cima. */
    @GameTest(maxTicks = 20)
    public void itFacesWhoPlacedIt(GameTestHelper helper) {
        BlockPos floor = new BlockPos(2, 1, 2);
        helper.setBlock(floor, Blocks.STONE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setYRot(0); // olhando para o sul, no absoluto
        clickTop(helper, player, new ItemStack(SWBlocks.CURRENT_TRANSFORMER.get().asItem()), helper.absolutePos(floor), 0.5, 0.5);
        BlockPos lower = floor.above();
        helper.assertBlockPresent(SWBlocks.CURRENT_TRANSFORMER.get(), lower);
        helper.assertBlockPresent(SWBlocks.CURRENT_TRANSFORMER.get(), lower.above());
        helper.assertValueEqual(false, helper.getBlockState(lower).getValue(CurrentTransformerBlock.DUMMY), "a de baixo não é a de cima");
        helper.assertValueEqual(true, helper.getBlockState(lower.above()).getValue(CurrentTransformerBlock.DUMMY), "a de cima");
        helper.assertValueEqual(Direction.NORTH, helper.getBlockState(lower).getValue(CurrentTransformerBlock.FACING), "de frente para quem pôs");
        helper.assertValueEqual(Direction.NORTH, helper.getBlockState(lower.above()).getValue(CurrentTransformerBlock.FACING), "as duas metades iguais");
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(lower)) instanceof CurrentTransformerBlockEntity, "o bloco-entidade embaixo");
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(lower.above())) == null, "nenhum em cima");
        helper.succeed();
    }

    /** Quebrando a metade de cima, a de baixo sai junto, e cai um transformador só. */
    @GameTest(maxTicks = 40)
    public void breakingOneHalfTakesBoth(GameTestHelper helper) {
        BlockPos lower = new BlockPos(2, 1, 2);
        BlockPos abs = meter(helper, lower, Direction.NORTH);
        helper.getLevel().destroyBlock(abs.above(), true);
        helper.assertBlockNotPresent(SWBlocks.CURRENT_TRANSFORMER.get(), lower);
        helper.assertBlockNotPresent(SWBlocks.CURRENT_TRANSFORMER.get(), lower.above());
        helper.succeedWhen(() -> {
            var items = helper.getEntities(EntityTypes.ITEM, lower, 2);
            int count = items.stream().filter(item -> item.getItem().is(SWBlocks.CURRENT_TRANSFORMER.get().asItem()))
                    .mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertValueEqual(1, count, "transformadores caídos");
            items.forEach(ItemEntity::discard);
        });
    }

    /** O lado do alto em que se clica escolhe o ponto; com ele ocupado, vai para o outro; tudo da mesma categoria. */
    @GameTest(maxTicks = 20)
    public void eachSideTakesOneWireOfOneKind(GameTestHelper helper) {
        BlockPos lower = new BlockPos(3, 1, 3);
        BlockPos abs = meter(helper, lower, Direction.NORTH);
        CurrentTransformerBlockEntity meter = helper.getBlockEntity(lower, CurrentTransformerBlockEntity.class);
        // virado para o norte, o lado é o x
        helper.assertValueEqual(0, meter.targetPoint(abs.above(), new Vec3(0.75, 1, 0.5), WireType.COPPER).index(), "x alto");
        helper.assertValueEqual(1, meter.targetPoint(abs.above(), new Vec3(0.25, 1, 0.5), WireType.COPPER).index(), "x baixo");
        helper.assertTrue(!meter.canConnect(new ConnectionPoint(abs, 0), WireType.REDSTONE, 0), "fio de redstone não");
        BlockPos connector = new BlockPos(1, 2, 1);
        helper.setBlock(connector.below(), Blocks.STONE);
        helper.setBlock(connector, SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack copper = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER).get(), 4);
        clickTop(helper, player, copper, helper.absolutePos(connector), 0.5, 0.5);
        clickTop(helper, player, copper, abs.above(), 0.75, 0.5);
        WireNetwork wires = WireNetwork.get(helper.getLevel());
        helper.assertValueEqual(1, wires.at(new ConnectionPoint(abs, 0)).size(), "o cobre no ponto 0");
        helper.assertValueEqual(1, meter.targetPoint(abs.above(), new Vec3(0.75, 1, 0.5), WireType.COPPER).index(), "o 0 ocupado manda para o 1");
        helper.assertTrue(!meter.canConnect(new ConnectionPoint(abs, 1), WireType.ELECTRUM, 0), "eletro com cobre não");
        helper.assertTrue(meter.canConnect(new ConnectionPoint(abs, 1), WireType.COPPER, 0), "cobre com cobre sim");
        helper.assertTrue(!meter.canConnect(new ConnectionPoint(abs, 0), WireType.COPPER, 1), "o 0 já tem fio");
        helper.succeed();
    }

    /** Gerador → cobre → medidor → cobre → BatBox: a energia passa por ele, a média sobe e o comparador acende. */
    @GameTest(maxTicks = 300)
    public void itMeasuresWhatPassesThrough(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 1, 1);
        BlockPos batboxPos = new BlockPos(5, 1, 1);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        helper.setBlock(generator.above(), SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        helper.setBlock(batboxPos.above(), SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        BlockPos lower = new BlockPos(3, 1, 3);
        BlockPos abs = meter(helper, lower, Direction.NORTH);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack copper = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER).get(), 4);
        clickTop(helper, player, copper, helper.absolutePos(generator.above()), 0.5, 0.5);
        clickTop(helper, player, copper, abs.above(), 0.25, 0.5);
        clickTop(helper, player, copper, helper.absolutePos(batboxPos.above()), 0.5, 0.5);
        clickTop(helper, player, copper, abs.above(), 0.75, 0.5);
        WireNetwork wires = WireNetwork.get(helper.getLevel());
        helper.assertTrue(wires.at(new ConnectionPoint(abs, 0)).size() == 1 && wires.at(new ConnectionPoint(abs, 1)).size() == 1, "um fio de cada lado");
        CurrentTransformerBlockEntity meter = helper.getBlockEntity(lower, CurrentTransformerBlockEntity.class);
        helper.assertValueEqual(0.0, meter.averagePower(), "parado não passa nada");
        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        MachineBlockEntity batbox = helper.getBlockEntity(batboxPos, MachineBlockEntity.class);
        helper.succeedWhen(() -> {
            if (batbox.getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia");
            if (meter.averagePower() <= 0) helper.fail("o medidor não viu passar nada");
            helper.assertValueEqual(CurrentTransformerBlockEntity.SAMPLES, meter.sampleCount(), "a média cobre 20 tiques");
            int signal = helper.getBlockState(lower).getAnalogOutputSignal(helper.getLevel(), abs, Direction.NORTH);
            if (signal <= 0) helper.fail("o comparador ainda está apagado");
        });
    }
}
