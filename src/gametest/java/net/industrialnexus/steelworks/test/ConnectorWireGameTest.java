package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.EnergyNetworkManager;
import net.industrialnexus.energy.grid.EnergyNetwork;
import net.industrialnexus.energy.grid.GridVertex;
import net.industrialnexus.ic2.block.MachineBlock;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireConductor;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fatia 5a do Steelworks: conectores, relés, rolos de fio e a energia que passa pelos fios. */
public class ConnectorWireGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    /** Conector preso em cima do bloco {@code below} (relativo), virado para baixo, com o apoio de pedra se faltar. */
    private static BlockPos connector(GameTestHelper helper, ConnectorKind kind, BlockPos below) {
        if (helper.getBlockState(below).isAir()) helper.setBlock(below, Blocks.STONE);
        BlockPos rel = below.above();
        helper.setBlock(rel, SWBlocks.CONNECTORS.get(kind).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        return helper.absolutePos(rel);
    }

    /** Um jogador de mentira usa o rolo no conector em {@code abs}. */
    private static InteractionResult useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        return player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** Estica um fio entre os dois conectores com o rolo, como o jogador. */
    private static void wire(GameTestHelper helper, WireType type, BlockPos a, BlockPos b) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(type).get(), 4);
        useOn(helper, player, coil, a);
        useOn(helper, player, coil, b);
    }

    private static WireNetwork wires(GameTestHelper helper) {
        return WireNetwork.get(helper.getLevel());
    }

    /** Posto clicando na face de cima de uma pedra, fica virado para baixo; na face leste, virado para oeste. */
    @GameTest(maxTicks = 20)
    public void connectorFacesTheBlockItIsAttachedTo(GameTestHelper helper) {
        BlockPos stone = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlock(stone, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack item = new ItemStack(SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().asItem(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.gameMode.useItemOn(player, helper.getLevel(), item, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone).add(0, 0.5, 0), Direction.UP, stone, false));
        player.gameMode.useItemOn(player, helper.getLevel(), item, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone).add(0.5, 0, 0), Direction.EAST, stone, false));
        BlockState top = helper.getLevel().getBlockState(stone.above());
        BlockState side = helper.getLevel().getBlockState(stone.east());
        helper.assertTrue(top.is(SWBlocks.CONNECTORS.get(ConnectorKind.LV).get()) && top.getValue(ConnectorBlock.FACING) == Direction.DOWN,
                "em cima da pedra o conector deveria olhar para baixo: " + top);
        helper.assertTrue(side.is(SWBlocks.CONNECTORS.get(ConnectorKind.LV).get()) && side.getValue(ConnectorBlock.FACING) == Direction.WEST,
                "do lado leste o conector deveria olhar para oeste: " + side);
        helper.succeed();
    }

    /**
     * O primeiro clique guarda a ponta no rolo, o segundo estica o fio. O conector de energia aceita um fio só, e o
     * fio de cobre não prende no conector de MT.
     */
    @GameTest(maxTicks = 20)
    public void coilLinksTwoConnectorsOnce(GameTestHelper helper) {
        BlockPos a = connector(helper, ConnectorKind.LV, new BlockPos(1, 1, 1));
        BlockPos b = connector(helper, ConnectorKind.LV, new BlockPos(5, 1, 1));
        BlockPos c = connector(helper, ConnectorKind.LV, new BlockPos(1, 1, 5));
        BlockPos mv = connector(helper, ConnectorKind.MV, new BlockPos(5, 1, 5));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER).get(), 4);

        useOn(helper, player, coil, a);
        helper.assertTrue(coil.get(SWComponents.WIRE_LINK.get()) != null, "o primeiro clique deveria guardar a ponta no rolo");
        useOn(helper, player, coil, b);
        helper.assertTrue(coil.get(SWComponents.WIRE_LINK.get()) == null, "o segundo clique deveria esvaziar o rolo");
        List<Connection> atA = wires(helper).at(a);
        helper.assertTrue(atA.size() == 1 && atA.getFirst().touches(b) && atA.getFirst().type() == WireType.COPPER,
                "deveria haver um fio de cobre entre os dois conectores: " + atA);

        InteractionResult again = useOn(helper, player, coil, a);
        helper.assertTrue(again == InteractionResult.FAIL, "o conector com fio não aceita outro: " + again);
        useOn(helper, player, coil, c);
        InteractionResult wrong = useOn(helper, player, coil, mv);
        helper.assertTrue(wrong == InteractionResult.FAIL, "o fio de cobre não prende no conector de MT: " + wrong);
        helper.assertTrue(wires(helper).at(c).isEmpty() && wires(helper).at(mv).isEmpty(), "nem C nem o de MT deveriam ter fio");
        helper.succeed();
    }

    /** O relé aceita vários fios; uma pedra no caminho barra o fio; o conector estrutural só aceita corda e cabo. */
    @GameTest(maxTicks = 20)
    public void relaysTakeManyWiresAndBlocksBarThem(GameTestHelper helper) {
        BlockPos relay = connector(helper, ConnectorKind.LV_RELAY, new BlockPos(3, 1, 3));
        BlockPos a = connector(helper, ConnectorKind.LV, new BlockPos(0, 1, 3));
        BlockPos b = connector(helper, ConnectorKind.LV, new BlockPos(6, 1, 3));
        BlockPos c = connector(helper, ConnectorKind.LV, new BlockPos(3, 1, 0));
        BlockPos blocked = connector(helper, ConnectorKind.LV, new BlockPos(3, 1, 6));
        helper.setBlock(new BlockPos(3, 2, 5), Blocks.STONE); // na altura do fio, entre o relé e o último conector
        wire(helper, WireType.COPPER, a, relay);
        wire(helper, WireType.COPPER, relay, b);
        wire(helper, WireType.COPPER, c, relay);
        wire(helper, WireType.COPPER, relay, blocked);
        helper.assertTrue(wires(helper).at(relay).size() == 3, "o relé deveria ter três fios: " + wires(helper).at(relay));
        helper.assertTrue(wires(helper).at(blocked).isEmpty(), "a pedra no caminho deveria barrar o fio");

        BlockPos s1 = connector(helper, ConnectorKind.STRUCTURAL, new BlockPos(0, 4, 0));
        BlockPos s2 = connector(helper, ConnectorKind.STRUCTURAL, new BlockPos(6, 4, 0));
        wire(helper, WireType.COPPER, s1, s2);
        helper.assertTrue(wires(helper).at(s1).isEmpty(), "fio de cobre não prende no conector estrutural");
        wire(helper, WireType.ROPE, s1, s2);
        helper.assertTrue(wires(helper).at(s1).size() == 1, "a corda prende no conector estrutural");
        helper.succeed();
    }

    /**
     * Gerador → conector BT → fio → relé → fio → conector BT → BatBox: uma rede só, com os dois fios nela, e a BatBox
     * carrega. Os fios têm a resistência do comprimento (a perda do IE com o conector cheio).
     */
    @GameTest(maxTicks = 300)
    public void generatorChargesBatboxThroughWires(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 1, 1);
        BlockPos batboxPos = new BlockPos(5, 1, 1);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        BlockPos from = connector(helper, ConnectorKind.LV, generator);
        BlockPos to = connector(helper, ConnectorKind.LV, batboxPos);
        BlockPos relay = connector(helper, ConnectorKind.LV_RELAY, new BlockPos(3, 1, 4));
        wire(helper, WireType.COPPER, from, relay);
        wire(helper, WireType.COPPER_INSULATED, relay, to);
        helper.assertTrue(wires(helper).at(relay).size() == 2, "o relé deveria ter os dois fios");

        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        MachineBlockEntity batbox = helper.getBlockEntity(batboxPos, MachineBlockEntity.class);
        BlockPos generatorAbs = helper.absolutePos(generator), batboxAbs = helper.absolutePos(batboxPos);
        helper.succeedWhen(() -> {
            List<EnergyNetwork<Long>> networks = EnergyNetworkManager.get(helper.getLevel()).networksAt(generatorAbs);
            helper.assertTrue(networks.size() == 1, "o gerador deveria estar numa rede: " + networks.size());
            EnergyNetwork<Long> network = networks.getFirst();
            helper.assertTrue(network.positions().contains(batboxAbs.asLong()), "a BatBox deveria estar na mesma rede do gerador");
            long wiresInNetwork = network.vertices().stream().map(GridVertex::node).filter(WireConductor.class::isInstance).count();
            helper.assertTrue(wiresInNetwork == 2, "os dois fios deveriam estar na rede: " + wiresInNetwork);
            if (batbox.getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia");
        });
    }

    /** Quebrar um conector solta o fio: cai um rolo e o próprio conector, e a outra ponta fica livre. */
    @GameTest(maxTicks = 20)
    public void breakingAConnectorDropsTheCoil(GameTestHelper helper) {
        BlockPos a = connector(helper, ConnectorKind.MV, new BlockPos(1, 1, 1));
        BlockPos b = connector(helper, ConnectorKind.MV, new BlockPos(5, 1, 1));
        wire(helper, WireType.ELECTRUM, a, b);
        helper.assertTrue(wires(helper).at(a).size() == 1, "deveria haver um fio");
        helper.getLevel().destroyBlock(a, true);
        helper.assertTrue(wires(helper).at(b).isEmpty(), "a outra ponta deveria ficar sem fio");
        helper.assertItemEntityPresent(SWItems.WIRE_COILS.get(WireType.ELECTRUM).get(), helper.relativePos(a), 2.0);
        helper.assertItemEntityPresent(SWBlocks.CONNECTORS.get(ConnectorKind.MV).get().asItem(), helper.relativePos(a), 2.0);
        helper.succeed();
    }

    /** O conector de energia cai quando o bloco em que está preso some; o estrutural fica. */
    @GameTest(maxTicks = 20)
    public void connectorFallsWithoutItsBlock(GameTestHelper helper) {
        BlockPos energy = connector(helper, ConnectorKind.HV, new BlockPos(1, 1, 1));
        BlockPos structural = connector(helper, ConnectorKind.STRUCTURAL, new BlockPos(4, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
        helper.setBlock(new BlockPos(4, 1, 1), Blocks.AIR);
        helper.assertTrue(helper.getLevel().getBlockState(energy).isAir(), "o conector de AT deveria cair");
        helper.assertItemEntityPresent(SWBlocks.CONNECTORS.get(ConnectorKind.HV).get().asItem(), helper.relativePos(energy), 2.0);
        helper.assertTrue(helper.getLevel().getBlockState(structural).is(SWBlocks.CONNECTORS.get(ConnectorKind.STRUCTURAL).get()),
                "o conector estrutural não cai");
        helper.succeed();
    }

    /** O cortador do Nexus num conector solta todos os fios dele e devolve os rolos no jogador. */
    @GameTest(maxTicks = 20)
    public void cutterReleasesTheWires(GameTestHelper helper) {
        BlockPos relay = connector(helper, ConnectorKind.HV_RELAY, new BlockPos(3, 1, 3));
        BlockPos a = connector(helper, ConnectorKind.HV, new BlockPos(0, 1, 3));
        BlockPos b = connector(helper, ConnectorKind.HV, new BlockPos(6, 1, 3));
        wire(helper, WireType.STEEL, a, relay);
        wire(helper, WireType.STEEL, relay, b);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        useOn(helper, player, new ItemStack(CEItems.CUTTER.get()), relay);
        helper.assertTrue(wires(helper).at(relay).isEmpty() && wires(helper).at(a).isEmpty() && wires(helper).at(b).isEmpty(),
                "o cortador deveria soltar os dois fios do relé");
        int coils = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.position(), player.position()).inflate(1.0),
                drop -> drop.getItem().is(SWItems.WIRE_COILS.get(WireType.STEEL).get())).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(coils == 2, "os dois rolos deveriam cair no jogador: " + coils);
        helper.succeed();
    }

    /** O fio que queima some sem devolver o rolo, e a rede se refaz sem ele. */
    @GameTest(maxTicks = 20)
    public void burnedWireVanishes(GameTestHelper helper) {
        BlockPos a = connector(helper, ConnectorKind.LV, new BlockPos(1, 1, 1));
        BlockPos b = connector(helper, ConnectorKind.LV, new BlockPos(5, 1, 1));
        wire(helper, WireType.COPPER, a, b);
        Connection connection = wires(helper).at(a).getFirst();
        wires(helper).conductor(connection).burn();
        helper.assertTrue(!wires(helper).contains(connection), "o fio queimado deveria sumir");
        helper.assertItemEntityNotPresent(SWItems.WIRE_COILS.get(WireType.COPPER).get(), helper.relativePos(a).east(2), 4.0);
        helper.succeed();
    }
}
