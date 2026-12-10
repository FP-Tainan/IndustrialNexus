package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.block.MachineBlock;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.TransformerBlock;
import net.industrialnexus.steelworks.block.entity.TransformerBlockEntity;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fatia 5b do Steelworks: os transformadores de fios ligando redes de tensões diferentes. */
public class TransformerGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    /** Conector preso em cima do bloco {@code below} (relativo), virado para baixo. */
    private static BlockPos connector(GameTestHelper helper, ConnectorKind kind, BlockPos below) {
        if (helper.getBlockState(below).isAir()) helper.setBlock(below, Blocks.STONE);
        BlockPos rel = below.above();
        helper.setBlock(rel, SWBlocks.CONNECTORS.get(kind).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        return helper.absolutePos(rel);
    }

    /** Transformador de três casas a partir de {@code rel}; devolve a casa de baixo, em coordenadas absolutas. */
    private static BlockPos transformer(GameTestHelper helper, TransformerBlock block, BlockPos rel) {
        BlockState state = block.defaultBlockState().setValue(TransformerBlock.FACING, Direction.NORTH);
        for (int i = 0; i < 3; i++) helper.setBlock(rel.above(i), state.setValue(TransformerBlock.PART, i));
        return helper.absolutePos(rel);
    }

    private static InteractionResult useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        return player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** Estica um fio com o rolo, como o jogador; no transformador, clica no topo ({@code master} + 2). */
    private static void wire(GameTestHelper helper, WireType type, BlockPos a, BlockPos b) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(type).get(), 4);
        useOn(helper, player, coil, a);
        useOn(helper, player, coil, b);
    }

    private static WireNetwork wires(GameTestHelper helper) {
        return WireNetwork.get(helper.getLevel());
    }

    /** O ponto do transformador em que está o fio do tipo pedido. */
    private static int pointWith(GameTestHelper helper, BlockPos master, WireType type) {
        for (int i = 0; i < 2; i++) {
            for (Connection connection : wires(helper).at(new ConnectionPoint(master, i))) if (connection.type() == type) return i;
        }
        helper.fail("nenhum fio " + type + " no transformador");
        return -1;
    }

    /** Gerador de BT → fio de cobre → transformador → fio de eletro → MFE (2.400 MV): a energia sobe de tensão. */
    @GameTest(maxTicks = 200)
    public void transformerStepsUpToTheMfe(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 1, 1);
        BlockPos mfePos = new BlockPos(5, 1, 1);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(mfePos, IC2AutoBlocks.MFE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        BlockPos from = connector(helper, ConnectorKind.LV, generator);
        BlockPos to = connector(helper, ConnectorKind.MV, mfePos);
        BlockPos master = transformer(helper, SWBlocks.TRANSFORMER.get(), new BlockPos(3, 1, 4));
        wire(helper, WireType.COPPER, from, master.above(2));
        wire(helper, WireType.ELECTRUM, to, master.above(2));
        helper.assertTrue(wires(helper).at(master).size() == 2, "o transformador deveria ter os dois fios: " + wires(helper).at(master).size());
        int lowSide = pointWith(helper, master, WireType.COPPER);

        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        MachineBlockEntity mfe = helper.getBlockEntity(mfePos, MachineBlockEntity.class);
        TransformerBlockEntity transformer = (TransformerBlockEntity) helper.getLevel().getBlockEntity(master);
        helper.succeedWhen(() -> {
            helper.assertTrue(transformer.inputPoint() == lowSide, "a energia deveria entrar pelo lado do cobre: " + transformer.inputPoint());
            if (mfe.getStoredEnergy() <= 0) helper.fail("a MFE ainda está vazia");
        });
    }

    /** MFE carregada → fio de eletro → transformador → fio de cobre → BatBox: a energia desce de tensão. */
    @GameTest(maxTicks = 200)
    public void transformerStepsDownToTheBatbox(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // a MFE olha para o norte, e o transformador fica ao norte dela: o fio sai da frente sem passar por cima dela
        BlockPos mfePos = new BlockPos(1, 1, 5);
        BlockPos batboxPos = new BlockPos(5, 1, 5);
        helper.setBlock(mfePos, IC2AutoBlocks.MFE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        // a saída da MFE é a frente; o conector prende nela, em coordenadas absolutas (a arena pode estar girada)
        BlockPos mfeAbs = helper.absolutePos(mfePos);
        Direction front = level.getBlockState(mfeAbs).getValue(MachineBlock.FACING);
        BlockPos from = mfeAbs.relative(front);
        level.setBlock(from, SWBlocks.CONNECTORS.get(ConnectorKind.MV).get().defaultBlockState()
                .setValue(ConnectorBlock.FACING, front.getOpposite()), Block.UPDATE_ALL);
        BlockPos to = connector(helper, ConnectorKind.LV, batboxPos);
        BlockPos master = transformer(helper, SWBlocks.TRANSFORMER.get(), new BlockPos(3, 1, 1));
        wire(helper, WireType.ELECTRUM, from, master.above(2));
        wire(helper, WireType.COPPER, to, master.above(2));
        helper.assertTrue(wires(helper).at(master).size() == 2, "o transformador deveria ter os dois fios: " + wires(helper).at(master).size());
        int highSide = pointWith(helper, master, WireType.ELECTRUM);

        MachineBlockEntity mfe = helper.getBlockEntity(mfePos, MachineBlockEntity.class);
        mfe.setStoredEnergy(Long.MAX_VALUE / 4); // limitada à capacidade
        MachineBlockEntity batbox = helper.getBlockEntity(batboxPos, MachineBlockEntity.class);
        TransformerBlockEntity transformer = (TransformerBlockEntity) level.getBlockEntity(master);
        helper.succeedWhen(() -> {
            helper.assertTrue(transformer.inputPoint() == highSide, "a energia deveria entrar pelo lado do eletro: " + transformer.inputPoint());
            if (batbox.getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia");
        });
    }

    /** Gerador → sobe para MT → fio de eletro entre dois transformadores → desce para BT → BatBox. */
    @GameTest(maxTicks = 300)
    public void twoTransformersCarryPowerAcrossMediumVoltage(GameTestHelper helper) {
        BlockPos generator = new BlockPos(0, 1, 1);
        BlockPos batboxPos = new BlockPos(6, 1, 1);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        BlockPos from = connector(helper, ConnectorKind.LV, generator);
        BlockPos to = connector(helper, ConnectorKind.LV, batboxPos);
        BlockPos up = transformer(helper, SWBlocks.TRANSFORMER.get(), new BlockPos(2, 1, 4));
        BlockPos down = transformer(helper, SWBlocks.TRANSFORMER.get(), new BlockPos(4, 1, 4));
        wire(helper, WireType.COPPER, from, up.above(2));
        wire(helper, WireType.ELECTRUM, up.above(2), down.above(2));
        wire(helper, WireType.COPPER, to, down.above(2));
        helper.assertTrue(wires(helper).at(up).size() == 2 && wires(helper).at(down).size() == 2,
                "cada transformador deveria ter dois fios: " + wires(helper).at(up).size() + " e " + wires(helper).at(down).size());

        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        MachineBlockEntity batbox = helper.getBlockEntity(batboxPos, MachineBlockEntity.class);
        helper.succeedWhen(() -> {
            if (batbox.getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia");
        });
    }

    /** Um fio por ponto, um de cada lado: dois de BT no transformador de MT não entram; no de AT, MT e AT servem. */
    @GameTest(maxTicks = 20)
    public void transformerTakesOneHigherAndOneLowerWire(GameTestHelper helper) {
        BlockPos lvA = connector(helper, ConnectorKind.LV, new BlockPos(0, 1, 0));
        BlockPos lvB = connector(helper, ConnectorKind.LV, new BlockPos(0, 1, 4));
        BlockPos mv = connector(helper, ConnectorKind.MV, new BlockPos(4, 1, 0));
        BlockPos master = transformer(helper, SWBlocks.TRANSFORMER.get(), new BlockPos(2, 1, 2));
        wire(helper, WireType.COPPER, lvA, master.above(2));
        wire(helper, WireType.COPPER, lvB, master.above(2));
        helper.assertTrue(wires(helper).at(master).size() == 1, "o segundo fio de BT não deveria entrar: " + wires(helper).at(master).size());
        wire(helper, WireType.ELECTRUM, mv, master.above(2));
        helper.assertTrue(wires(helper).at(master).size() == 2, "o fio de MT deveria entrar no outro ponto: " + wires(helper).at(master).size());
        helper.assertTrue(pointWith(helper, master, WireType.COPPER) != pointWith(helper, master, WireType.ELECTRUM), "cada fio num ponto");
        // o isolador alto fica do lado do fio de MT
        boolean mirrored = helper.getLevel().getBlockState(master.above(2)).getValue(TransformerBlock.MIRRORED);
        helper.assertTrue(mirrored == (pointWith(helper, master, WireType.ELECTRUM) == 0), "o modelo deveria virar para o lado do fio alto");

        BlockPos hv = connector(helper, ConnectorKind.HV, new BlockPos(6, 1, 6));
        BlockPos mvB = connector(helper, ConnectorKind.MV, new BlockPos(6, 1, 2));
        BlockPos masterHv = transformer(helper, SWBlocks.TRANSFORMER_HV.get(), new BlockPos(4, 1, 6));
        wire(helper, WireType.ELECTRUM, mvB, masterHv.above(2));
        wire(helper, WireType.STEEL, hv, masterHv.above(2));
        helper.assertTrue(wires(helper).at(masterHv).size() == 2, "o de AT deveria aceitar MT e AT: " + wires(helper).at(masterHv).size());
        helper.succeed();
    }

    /** Quebrar a casa do meio leva as três e solta um rolo por fio. */
    @GameTest(maxTicks = 20)
    public void breakingTheTransformerDropsTheCoils(GameTestHelper helper) {
        BlockPos lv = connector(helper, ConnectorKind.LV, new BlockPos(0, 1, 0));
        BlockPos mv = connector(helper, ConnectorKind.MV, new BlockPos(4, 1, 0));
        BlockPos master = transformer(helper, SWBlocks.TRANSFORMER.get(), new BlockPos(2, 1, 3));
        wire(helper, WireType.COPPER, lv, master.above(2));
        wire(helper, WireType.ELECTRUM, mv, master.above(2));
        helper.assertTrue(wires(helper).at(master).size() == 2, "deveria haver dois fios");

        helper.getLevel().destroyBlock(master.above(), true);
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(helper.getLevel().getBlockState(master.above(i)).isAir(), "a casa " + i + " deveria ter saído");
        }
        helper.assertTrue(wires(helper).at(master).isEmpty(), "os fios deveriam ter saído");
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(master).inflate(2.0));
        long coils = drops.stream().filter(e -> e.getItem().is(SWItems.WIRE_COILS.get(WireType.COPPER).get())
                || e.getItem().is(SWItems.WIRE_COILS.get(WireType.ELECTRUM).get())).count();
        helper.assertTrue(coils == 2, "deveriam cair os dois rolos: " + coils);
        helper.succeed();
    }
}
