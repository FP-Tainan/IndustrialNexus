package net.industrialnexus.steelworks.test;

import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.block.MachineBlock;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.FeedthroughBlock;
import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.block.entity.FeedthroughBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.Feedthroughs;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Fatia 7af do Steelworks: o isolador de passagem. Fica de pé, para não depender do giro da arena: o conector de baixo
 * ({@code BELOW}, preso para cima), o bloco do meio ({@code MIDDLE}) e o de cima ({@code ABOVE}, preso para baixo). Os
 * fios vão a conectores sobre pedras do lado de fora.
 */
public class FeedthroughGameTest {
    private static final BlockPos BELOW = new BlockPos(3, 2, 3), MIDDLE = new BlockPos(3, 3, 3), ABOVE = new BlockPos(3, 4, 3);
    private static final BlockPos FAR_BELOW = new BlockPos(1, 2, 1), FAR_ABOVE = new BlockPos(6, 2, 1);
    private static final int GENERATOR_FUEL_SLOT = 1;

    private static Block connector(ConnectorKind kind) {
        return SWBlocks.CONNECTORS.get(kind).get();
    }

    /** O par de conectores {@code block} em volta de {@code middle}. */
    private static void wall(GameTestHelper helper, Block below, BlockState middle, Block above) {
        helper.setBlock(MIDDLE, middle);
        helper.setBlock(BELOW, below.defaultBlockState().setValue(ConnectorBlock.FACING, Direction.UP));
        helper.setBlock(ABOVE, above.defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
    }

    /** Um conector de pé sobre uma pedra (ou sobre {@code support}), do lado de fora. */
    private static BlockPos outside(GameTestHelper helper, BlockPos rel, BlockState state, Block support) {
        helper.setBlock(rel.below(), support);
        helper.setBlock(rel, state);
        return helper.absolutePos(rel);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false));
    }

    private static void wire(GameTestHelper helper, WireType type, BlockPos absA, BlockPos absB) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(type).get(), 4);
        click(helper, player, coil, absA);
        click(helper, player, coil, absB);
        helper.assertTrue(wires(helper).at(absA).size() == 1, "o rolo deveria ligar " + absA + " a " + absB);
    }

    /** O martelo no conector de baixo, clicado como o jogador. */
    private static void hammer(GameTestHelper helper) {
        click(helper, helper.makeMockServerPlayerInLevel(), new ItemStack(CEItems.HAMMER.get()), helper.absolutePos(BELOW));
    }

    private static WireNetwork wires(GameTestHelper helper) {
        return WireNetwork.get(helper.getLevel());
    }

    private static FeedthroughBlockEntity master(GameTestHelper helper) {
        return helper.getBlockEntity(MIDDLE, FeedthroughBlockEntity.class);
    }

    private static boolean dropped(GameTestHelper helper, Predicate<ItemStack> what) {
        AABB box = new AABB(helper.absolutePos(MIDDLE)).inflate(4);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream().map(ItemEntity::getItem).anyMatch(what);
    }

    private static boolean droppedItem(GameTestHelper helper, Item item) {
        return dropped(helper, stack -> stack.is(item));
    }

    /**
     * O martelo junta os conectores em volta da pedra: as três casas viram o isolador, a pedra fica guardada, e os dois
     * fios passam ao mestre (o de cima no ponto 0). A energia do gerador atravessa e enche a BatBox.
     */
    @GameTest(maxTicks = 300)
    public void energyPassesThroughTheWall(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), IC2AutoBlocks.GENERATOR.get());
        BlockPos batboxPos = new BlockPos(6, 1, 1);
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        BlockState lv = connector(ConnectorKind.LV).defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN);
        BlockPos from = helper.absolutePos(FAR_BELOW);
        BlockPos to = helper.absolutePos(FAR_ABOVE);
        helper.setBlock(FAR_BELOW, lv);
        helper.setBlock(FAR_ABOVE, lv);
        wall(helper, connector(ConnectorKind.LV), Blocks.STONE.defaultBlockState(), connector(ConnectorKind.LV));
        wire(helper, WireType.COPPER, from, helper.absolutePos(BELOW));
        wire(helper, WireType.COPPER, helper.absolutePos(ABOVE), to);
        hammer(helper);

        for (BlockPos part : new BlockPos[]{BELOW, MIDDLE, ABOVE}) helper.assertBlockPresent(SWBlocks.FEEDTHROUGH.get(), part);
        FeedthroughBlockEntity master = master(helper);
        helper.assertTrue(master.middle().is(Blocks.STONE), "a pedra deveria ficar guardada no mestre: " + master.middle());
        helper.assertTrue(master.reference() == WireType.COPPER && master.offset() == 0, "o mestre deveria ser de BT, no meio");
        helper.assertTrue(helper.getBlockEntity(BELOW, FeedthroughBlockEntity.class).offset() == -1
                && helper.getBlockEntity(ABOVE, FeedthroughBlockEntity.class).offset() == 1, "embaixo −1, em cima 1");
        helper.assertTrue(wires(helper).connected(master.positivePoint(), new ConnectionPoint(to, 0)), "o fio de cima deveria ir ao ponto 0");
        helper.assertTrue(wires(helper).connected(master.negativePoint(), new ConnectionPoint(from, 0)), "o fio de baixo deveria ir ao ponto 1");
        helper.assertTrue(wires(helper).at(helper.absolutePos(BELOW)).isEmpty() && wires(helper).at(helper.absolutePos(ABOVE)).isEmpty(),
                "nenhum fio deveria ficar nas casas dos lados");
        helper.assertFalse(droppedItem(helper, SWItems.WIRE_COILS.get(WireType.COPPER).get()), "nenhum rolo deveria cair na montagem");

        helper.getBlockEntity(new BlockPos(1, 1, 1), MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        MachineBlockEntity batbox = helper.getBlockEntity(batboxPos, MachineBlockEntity.class);
        helper.succeedWhen(() -> {
            if (batbox.getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia");
        });
    }

    /**
     * Não forma: no meio uma laje, um baú ou nada; do outro lado um conector de outra tensão ou um relé; os dois já
     * ligados um ao outro; ou os dois ligados ao mesmo ponto (fecharia um laço).
     */
    @GameTest(maxTicks = 20)
    public void refusesWhatIsNotAWall(GameTestHelper helper) {
        Block lv = connector(ConnectorKind.LV);
        Object[][] cases = {
                {Blocks.STONE_SLAB.defaultBlockState(), lv, "uma laje no meio"},
                {Blocks.CHEST.defaultBlockState(), lv, "um baú no meio"},
                {Blocks.AIR.defaultBlockState(), lv, "nada no meio"},
                {Blocks.STONE.defaultBlockState(), connector(ConnectorKind.MV), "um conector de MT do outro lado"},
                {Blocks.STONE.defaultBlockState(), connector(ConnectorKind.LV_RELAY), "um relé do outro lado"},
        };
        for (Object[] refusal : cases) {
            wall(helper, lv, (BlockState) refusal[0], (Block) refusal[1]);
            helper.assertFalse(Feedthroughs.tryForm(helper.getLevel(), helper.absolutePos(BELOW)), "não deveria formar com " + refusal[2]);
            helper.assertBlockPresent(lv, BELOW);
        }
        wall(helper, lv, Blocks.STONE.defaultBlockState(), lv);
        BlockPos below = helper.absolutePos(BELOW), above = helper.absolutePos(ABOVE);
        Connection direct = new Connection(WireType.COPPER, new ConnectionPoint(below, 0), new ConnectionPoint(above, 0), Vec3.ZERO, Vec3.ZERO);
        wires(helper).add(direct);
        helper.assertFalse(Feedthroughs.tryForm(helper.getLevel(), below), "não deveria formar com os dois já ligados");
        wires(helper).remove(direct);
        BlockPos relay = outside(helper, FAR_BELOW, connector(ConnectorKind.LV_RELAY).defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN),
                Blocks.STONE);
        for (BlockPos end : new BlockPos[]{below, above}) {
            wires(helper).add(new Connection(WireType.COPPER, new ConnectionPoint(end, 0), new ConnectionPoint(relay, 0), Vec3.ZERO, Vec3.ZERO));
        }
        helper.assertFalse(Feedthroughs.tryForm(helper.getLevel(), below), "não deveria formar com os dois ligados ao mesmo relé");
        for (Connection connection : wires(helper).at(relay)) wires(helper).remove(connection);
        helper.assertTrue(Feedthroughs.tryForm(helper.getLevel(), below), "sem os fios de laço, deveria formar");
        helper.succeed();
    }

    /**
     * Formado, o rolo prende nas casas dos lados (no ponto do lado clicado) e não na do meio; cada ponto leva um fio só,
     * da categoria dos conectores. As casas dos lados têm a forma do conector; a do meio, um cubo.
     */
    @GameTest(maxTicks = 20)
    public void sidesTakeOneWireEach(GameTestHelper helper) {
        wall(helper, connector(ConnectorKind.HV), Blocks.BRICKS.defaultBlockState(), connector(ConnectorKind.HV));
        hammer(helper);
        FeedthroughBlockEntity master = master(helper);
        BlockPos below = helper.absolutePos(BELOW), middle = helper.absolutePos(MIDDLE), above = helper.absolutePos(ABOVE);
        helper.assertTrue(WireConnectable.find(helper.getLevel(), below) == master, "a casa de baixo deveria levar ao mestre");
        helper.assertTrue(master.negativePoint().equals(master.targetPoint(below, Vec3.ZERO, WireType.STEEL)), "embaixo, o ponto 1");
        helper.assertTrue(master.positivePoint().equals(master.targetPoint(above, Vec3.ZERO, WireType.STEEL)), "em cima, o ponto 0");
        helper.assertTrue(master.targetPoint(middle, Vec3.ZERO, WireType.STEEL) == null, "no meio, nenhum ponto");
        helper.assertTrue(master.canConnect(master.negativePoint(), WireType.STEEL, 0), "fio de AT deveria prender");
        helper.assertFalse(master.canConnect(master.negativePoint(), WireType.COPPER, 0), "fio de BT não deveria prender no de AT");
        helper.assertFalse(master.canConnect(master.negativePoint(), WireType.STEEL, 1), "um fio só por ponto");
        helper.assertTrue(helper.getLevel().getBlockState(middle).getShape(helper.getLevel(), middle) == Shapes.block(), "no meio, um cubo");
        helper.assertTrue(helper.getLevel().getBlockState(below).getShape(helper.getLevel(), below).bounds().getXsize() < 0.5,
                "embaixo, a forma do conector");
        helper.succeed();
    }

    /**
     * Quebrar a casa de baixo: a de cima volta a ser o conector com o fio dela, a pedra volta ao meio, o fio de baixo cai
     * como rolo e a casa quebrada dá o conector.
     */
    @GameTest(maxTicks = 20)
    public void breakingASideRestoresTheRest(GameTestHelper helper) {
        BlockState lvDown = connector(ConnectorKind.LV_RELAY).defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN);
        BlockPos farBelow = outside(helper, FAR_BELOW, lvDown, Blocks.STONE);
        BlockPos farAbove = outside(helper, FAR_ABOVE, lvDown, Blocks.STONE);
        wall(helper, connector(ConnectorKind.LV), Blocks.STONE.defaultBlockState(), connector(ConnectorKind.LV));
        wire(helper, WireType.COPPER, farBelow, helper.absolutePos(BELOW));
        wire(helper, WireType.COPPER, helper.absolutePos(ABOVE), farAbove);
        hammer(helper);
        helper.assertBlockPresent(SWBlocks.FEEDTHROUGH.get(), MIDDLE);

        helper.getLevel().destroyBlock(helper.absolutePos(BELOW), true);
        BlockState above = helper.getBlockState(ABOVE);
        helper.assertTrue(above.is(connector(ConnectorKind.LV)) && above.getValue(ConnectorBlock.FACING) == Direction.DOWN,
                "em cima deveria voltar o conector, preso para baixo: " + above);
        helper.assertBlockPresent(Blocks.STONE, MIDDLE);
        helper.assertBlockPresent(Blocks.AIR, BELOW);
        helper.assertTrue(wires(helper).connected(new ConnectionPoint(helper.absolutePos(ABOVE), 0), new ConnectionPoint(farAbove, 0)),
                "o fio de cima deveria voltar ao conector");
        helper.assertTrue(wires(helper).at(farBelow).isEmpty(), "o fio de baixo deveria sair");
        helper.assertTrue(droppedItem(helper, SWItems.WIRE_COILS.get(WireType.COPPER).get()), "o fio de baixo deveria cair como rolo");
        helper.assertTrue(droppedItem(helper, connector(ConnectorKind.LV).asItem()), "a casa quebrada deveria dar o conector");
        helper.succeed();
    }

    /**
     * Quebrar o meio dá o que a pedra daria (pedregulho). Os conectores voltam presos ao nada e caem, como no IE, com os
     * fios como rolos.
     */
    @GameTest(maxTicks = 20)
    public void breakingTheMiddleGivesItsDrops(GameTestHelper helper) {
        BlockState relay = connector(ConnectorKind.LV_RELAY).defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN);
        BlockPos farBelow = outside(helper, FAR_BELOW, relay, Blocks.STONE);
        wall(helper, connector(ConnectorKind.LV), Blocks.STONE.defaultBlockState(), connector(ConnectorKind.LV));
        wire(helper, WireType.COPPER, farBelow, helper.absolutePos(BELOW));
        hammer(helper);
        helper.getLevel().destroyBlock(helper.absolutePos(MIDDLE), true);
        helper.assertTrue(droppedItem(helper, Items.COBBLESTONE), "o meio deveria dar pedregulho");
        for (BlockPos part : new BlockPos[]{BELOW, MIDDLE, ABOVE}) helper.assertBlockPresent(Blocks.AIR, part);
        helper.assertTrue(wires(helper).at(farBelow).isEmpty(), "o fio deveria sair com o conector");
        helper.assertTrue(droppedItem(helper, connector(ConnectorKind.LV).asItem()), "os conectores deveriam cair");
        helper.assertTrue(droppedItem(helper, SWItems.WIRE_COILS.get(WireType.COPPER).get()), "o fio deveria cair como rolo");
        helper.succeed();
    }

    /** Com conectores de redstone, o sinal atravessa: o bloco de redstone na entrada de fora acende a saída do outro lado. */
    @GameTest(maxTicks = 80)
    public void redstoneCrossesTheWall(GameTestHelper helper) {
        BlockState redstone = SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.DOWN)
                .setValue(RedstoneConnectorBlock.CHANNEL, DyeColor.WHITE);
        BlockPos input = outside(helper, FAR_BELOW, redstone.setValue(RedstoneConnectorBlock.OUTPUT, false), Blocks.STONE);
        BlockPos output = outside(helper, FAR_ABOVE, redstone.setValue(RedstoneConnectorBlock.OUTPUT, true), Blocks.STONE);
        Block wallConnector = SWBlocks.CONNECTOR_REDSTONE.get();
        helper.setBlock(MIDDLE, Blocks.STONE_BRICKS);
        helper.setBlock(BELOW, wallConnector.defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.UP));
        helper.setBlock(ABOVE, wallConnector.defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.DOWN));
        wire(helper, WireType.REDSTONE, input, helper.absolutePos(BELOW));
        wire(helper, WireType.REDSTONE, helper.absolutePos(ABOVE), output);
        hammer(helper);
        helper.assertBlockPresent(SWBlocks.FEEDTHROUGH.get(), MIDDLE);
        Set<ConnectionPoint> network = RedstoneWires.network(helper.getLevel(), new ConnectionPoint(input, 0));
        helper.assertTrue(network.contains(new ConnectionPoint(output, 0)), "a saída deveria estar na rede da entrada: " + network);
        // do lado de fora da entrada: um bloco no caminho do fio o cortaria, como no IE
        helper.setBlock(FAR_BELOW.offset(-1, 0, 0), Blocks.REDSTONE_BLOCK);
        RedstoneConnectorBlockEntity out = helper.getBlockEntity(FAR_ABOVE, RedstoneConnectorBlockEntity.class);
        RedstoneConnectorBlockEntity in = helper.getBlockEntity(FAR_BELOW, RedstoneConnectorBlockEntity.class);
        helper.succeedWhen(() -> {
            if (out.output() != 15) helper.fail("a saída deveria dar 15: " + out.output() + "; a entrada vê " + in.output());
        });
    }
}
