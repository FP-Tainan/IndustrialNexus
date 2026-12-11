package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.conveyor.ConveyorTools;
import net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlock;
import net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlockEntity;
import net.industrialnexus.steelworks.block.conveyor.VerticalConveyorBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Esteiras: levam o item até o baú do fim (no plano e subindo a rampa); a de redstone para com sinal; a soltadora
 * larga no baú de baixo; as paredes somem do lado em que outra esteira entra; o martelo gira e faz rampa; o que um cano
 * põe vira item em cima; a vertical sobe até o baú de cima ou a esteira adiante e ganha o pedaço de baixo quando
 * outra entra nela; a divisora alterna os lados, ou manda tudo para o lado livre; a extratora puxa do baú de trás, um
 * por segundo, para com sinal, e o martelo e a chave de fenda mudam o braço e o tamanho. A arena gira ao acaso, por isso a
 * frente sai de {@code getAbsoluteDirection}.
 */
public class ConveyorGameTest {
    /** A frente das esteiras, relativa à arena: de x 1 para x 3. */
    private static final Direction FORWARD = Direction.EAST;

    private static BlockState conveyor(GameTestHelper helper, Block block) {
        return block.defaultBlockState().setValue(ConveyorBlock.FACING, helper.getAbsoluteDirection(FORWARD));
    }

    private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.CHEST);
        return helper.getBlockEntity(pos, ChestBlockEntity.class);
    }

    private static int count(ChestBlockEntity chest, Item item) {
        int total = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            if (chest.getItem(slot).is(item)) total += chest.getItem(slot).getCount();
        }
        return total;
    }

    private static void drop(GameTestHelper helper, BlockPos pos, Item item) {
        helper.spawnItem(item, new Vec3(pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5));
    }

    @GameTest(maxTicks = 100)
    public void conveyorCarriesIntoTheChest(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.setBlock(new BlockPos(2, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        ChestBlockEntity chest = chest(helper, new BlockPos(3, 1, 2));
        drop(helper, new BlockPos(1, 1, 2), Items.IRON_INGOT);
        helper.succeedWhen(() -> helper.assertTrue(count(chest, Items.IRON_INGOT) == 1, "o lingote devia chegar ao baú no fim da esteira"));
    }

    /**
     * Como no IE, a rampa sobe o item que entra por trás dela, vindo de outra esteira; largado no meio da rampa, ele
     * sobe mais devagar do que avança e empaca debaixo da esteira de cima.
     */
    @GameTest(maxTicks = 120)
    public void rampCarriesUpward(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.setBlock(new BlockPos(2, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()).setValue(ConveyorBlock.SLOPE, ConveyorBlock.Slope.UP));
        helper.setBlock(new BlockPos(3, 2, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        ChestBlockEntity chest = chest(helper, new BlockPos(4, 2, 2));
        drop(helper, new BlockPos(1, 1, 2), Items.COPPER_INGOT);
        helper.succeedWhen(() -> helper.assertTrue(count(chest, Items.COPPER_INGOT) == 1, "a rampa devia subir o lingote até a esteira de cima e o baú"));
    }

    @GameTest(maxTicks = 120)
    public void redstoneConveyorStopsWithSignal(GameTestHelper helper) {
        BlockPos belt = new BlockPos(2, 1, 2);
        helper.setBlock(belt, conveyor(helper, SWBlocks.CONVEYOR_REDSTONE.get()));
        ChestBlockEntity chest = chest(helper, new BlockPos(3, 1, 2));
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(belt, ConveyorBlock.POWERED, true);
        drop(helper, belt, Items.GOLD_INGOT);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(count(chest, Items.GOLD_INGOT) == 0, "com sinal a esteira de redstone não devia andar");
            helper.setBlock(new BlockPos(2, 1, 1), Blocks.AIR);
            helper.succeedWhen(() -> helper.assertTrue(count(chest, Items.GOLD_INGOT) == 1, "sem sinal o lingote devia seguir até o baú"));
        });
    }

    @GameTest(maxTicks = 100)
    public void dropperDropsIntoTheChestBelow(GameTestHelper helper) {
        BlockPos belt = new BlockPos(2, 2, 2);
        helper.setBlock(new BlockPos(1, 2, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.setBlock(belt, conveyor(helper, SWBlocks.CONVEYOR_DROPPER.get()));
        ChestBlockEntity below = chest(helper, new BlockPos(2, 1, 2));
        ChestBlockEntity ahead = chest(helper, new BlockPos(3, 2, 2));
        drop(helper, new BlockPos(1, 2, 2), Items.EMERALD);
        helper.succeedWhen(() -> {
            helper.assertTrue(count(below, Items.EMERALD) == 1, "a soltadora devia largar a esmeralda no baú de baixo");
            helper.assertTrue(count(ahead, Items.EMERALD) == 0, "nada devia passar para o baú da frente");
        });
    }

    @GameTest(maxTicks = 20)
    public void wallsOpenWhereAConveyorFeeds(GameTestHelper helper) {
        BlockPos main = new BlockPos(2, 1, 2);
        helper.setBlock(main, conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.assertBlockProperty(main, ConveyorBlock.WALL_LEFT, true);
        // à esquerda da frente (o norte, para quem vai a leste), uma esteira que despeja nesta
        helper.setBlock(new BlockPos(2, 1, 1), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(ConveyorBlock.FACING, helper.getAbsoluteDirection(Direction.SOUTH)));
        helper.assertBlockProperty(main, ConveyorBlock.WALL_LEFT, false);
        helper.assertBlockProperty(main, ConveyorBlock.WALL_RIGHT, true);
        // à direita, uma que corre ao lado sem despejar: a parede fica
        helper.setBlock(new BlockPos(2, 1, 3), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.assertBlockProperty(main, ConveyorBlock.WALL_RIGHT, true);
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void hammerTurnsAndMakesRamps(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        ConveyorBlock block = SWBlocks.CONVEYOR_BASIC.get();
        BlockPos world = helper.absolutePos(pos);
        BlockState state = helper.getBlockState(pos);
        for (ConveyorBlock.Slope expected : new ConveyorBlock.Slope[] {ConveyorBlock.Slope.UP, ConveyorBlock.Slope.DOWN, ConveyorBlock.Slope.HORIZONTAL}) {
            state = ConveyorTools.hammer(block, state, helper.getLevel(), world, true);
            helper.assertValueEqual(expected, state.getValue(ConveyorBlock.SLOPE), "rampa depois do martelo com shift");
        }
        state = ConveyorTools.hammer(block, state, helper.getLevel(), world, false);
        helper.assertValueEqual(helper.getAbsoluteDirection(FORWARD).getClockWise(), state.getValue(ConveyorBlock.FACING), "frente depois do martelo");
        BlockState redstone = conveyor(helper, SWBlocks.CONVEYOR_REDSTONE.get());
        redstone = ConveyorTools.hammer(SWBlocks.CONVEYOR_REDSTONE.get(), redstone, helper.getLevel(), world, true);
        helper.assertValueEqual(false, redstone.getValue(ConveyorBlock.PANEL_RIGHT), "o martelo com shift passa o painel para a esquerda");
        helper.assertValueEqual(ConveyorBlock.Slope.HORIZONTAL, redstone.getValue(ConveyorBlock.SLOPE), "a de redstone não vira rampa");
        helper.succeed();
    }

    @GameTest(maxTicks = 160)
    public void verticalLiftsIntoTheChestAbove(GameTestHelper helper) {
        BlockPos lift = new BlockPos(2, 1, 2);
        helper.setBlock(new BlockPos(1, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.setBlock(lift, conveyor(helper, SWBlocks.CONVEYOR_VERTICAL.get()));
        helper.assertBlockProperty(lift, VerticalConveyorBlock.BOTTOM, true);
        ChestBlockEntity above = chest(helper, new BlockPos(2, 2, 2));
        drop(helper, new BlockPos(1, 1, 2), Items.IRON_INGOT);
        helper.succeedWhen(() -> helper.assertTrue(count(above, Items.IRON_INGOT) == 1, "a vertical devia pôr o lingote no baú de cima"));
    }

    /** Sem nada em cima, a vertical joga o item por cima da borda, na esteira adiante e um acima. */
    @GameTest(maxTicks = 200)
    public void verticalTossesOntoTheBeltAhead(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.setBlock(new BlockPos(2, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_VERTICAL.get()));
        helper.setBlock(new BlockPos(3, 2, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        ChestBlockEntity chest = chest(helper, new BlockPos(4, 2, 2));
        drop(helper, new BlockPos(1, 1, 2), Items.COPPER_INGOT);
        helper.succeedWhen(() -> helper.assertTrue(count(chest, Items.COPPER_INGOT) == 1, "o lingote devia subir e cair na esteira de cima, até o baú"));
    }

    @GameTest(maxTicks = 20)
    public void verticalGrowsABottomBeltWhenFed(GameTestHelper helper) {
        BlockPos lift = new BlockPos(2, 2, 2);
        helper.setBlock(lift, conveyor(helper, SWBlocks.CONVEYOR_VERTICAL.get()));
        helper.assertBlockProperty(lift, VerticalConveyorBlock.BOTTOM, false);
        // à esquerda da frente, uma esteira que entra: aparece o pedaço de baixo, sem a parede desse lado
        helper.setBlock(new BlockPos(2, 2, 1), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(ConveyorBlock.FACING, helper.getAbsoluteDirection(Direction.SOUTH)));
        helper.assertBlockProperty(lift, VerticalConveyorBlock.BOTTOM, true);
        helper.assertBlockProperty(lift, ConveyorBlock.WALL_LEFT, false);
        helper.assertBlockProperty(lift, ConveyorBlock.WALL_RIGHT, true);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
        helper.assertBlockProperty(lift, VerticalConveyorBlock.BOTTOM, false);
        // uma rampa que sobe para dentro dela, vindo de trás e de um abaixo, também conta
        helper.setBlock(new BlockPos(1, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()).setValue(ConveyorBlock.SLOPE, ConveyorBlock.Slope.UP));
        helper.assertBlockProperty(lift, VerticalConveyorBlock.BOTTOM, true);
        // em cima de outra vertical, nunca: o que chega vem de baixo
        BlockPos upper = new BlockPos(2, 3, 2);
        helper.setBlock(upper, conveyor(helper, SWBlocks.CONVEYOR_VERTICAL.get()));
        helper.setBlock(new BlockPos(2, 3, 1), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(ConveyorBlock.FACING, helper.getAbsoluteDirection(Direction.SOUTH)));
        helper.assertBlockProperty(upper, VerticalConveyorBlock.BOTTOM, false);
        // o martelo gira, mas nenhuma das duas vira rampa
        BlockState turned = ConveyorTools.hammer(SWBlocks.CONVEYOR_VERTICAL.get(), helper.getBlockState(lift), helper.getLevel(), helper.absolutePos(lift), true);
        helper.assertValueEqual(ConveyorBlock.Slope.HORIZONTAL, turned.getValue(ConveyorBlock.SLOPE), "a vertical não vira rampa");
        BlockState splitter = ConveyorTools.hammer(SWBlocks.CONVEYOR_SPLITTER.get(), conveyor(helper, SWBlocks.CONVEYOR_SPLITTER.get()), helper.getLevel(),
                helper.absolutePos(new BlockPos(4, 1, 4)), true);
        helper.assertValueEqual(ConveyorBlock.Slope.HORIZONTAL, splitter.getValue(ConveyorBlock.SLOPE), "a divisora não vira rampa");
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void splitterAlternatesSides(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.setBlock(new BlockPos(2, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_SPLITTER.get()));
        ChestBlockEntity left = chest(helper, new BlockPos(2, 1, 1));
        ChestBlockEntity right = chest(helper, new BlockPos(2, 1, 3));
        for (int i = 0; i < 4; i++) helper.runAfterDelay(1 + i * 25, () -> drop(helper, new BlockPos(1, 1, 2), Items.GOLD_INGOT));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(left, Items.GOLD_INGOT) == 2, "dois lingotes deviam ir para a esquerda, veio " + count(left, Items.GOLD_INGOT));
            helper.assertTrue(count(right, Items.GOLD_INGOT) == 2, "dois lingotes deviam ir para a direita, veio " + count(right, Items.GOLD_INGOT));
        });
    }

    /** Com uma esteira entrando pela esquerda, a divisora para de alternar: daí em diante tudo vai para a direita. */
    @GameTest(maxTicks = 240)
    public void splitterAvoidsAFeedingBelt(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.setBlock(new BlockPos(2, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_SPLITTER.get()));
        helper.setBlock(new BlockPos(2, 1, 1), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(ConveyorBlock.FACING, helper.getAbsoluteDirection(Direction.SOUTH)));
        ChestBlockEntity right = chest(helper, new BlockPos(2, 1, 3));
        for (int i = 0; i < 3; i++) helper.runAfterDelay(1 + i * 30, () -> drop(helper, new BlockPos(1, 1, 2), Items.EMERALD));
        helper.succeedWhen(() -> helper.assertTrue(count(right, Items.EMERALD) == 3, "as três esmeraldas deviam ir para a direita, veio " + count(right, Items.EMERALD)));
    }

    /** A extratora puxa do baú de trás, um por segundo, e leva até o baú da frente; com sinal, para de puxar. */
    @GameTest(maxTicks = 200)
    public void extractorPullsFromTheChestBehind(GameTestHelper helper) {
        ChestBlockEntity source = chest(helper, new BlockPos(1, 1, 2));
        source.setItem(0, new net.minecraft.world.item.ItemStack(Items.IRON_INGOT, 3));
        BlockPos belt = new BlockPos(2, 1, 2);
        helper.setBlock(belt, conveyor(helper, SWBlocks.CONVEYOR_EXTRACT.get()));
        helper.assertBlockProperty(belt, ExtractConveyorBlock.EXTENSION, 1);
        ChestBlockEntity target = chest(helper, new BlockPos(3, 1, 2));
        helper.runAfterDelay(30, () -> helper.assertTrue(count(target, Items.IRON_INGOT) <= 2, "um por segundo: em 30 tiques não dá para três"));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(target, Items.IRON_INGOT) == 3, "os três lingotes deviam chegar ao baú da frente");
            helper.assertTrue(source.isEmpty(), "o baú de trás devia ficar vazio");
        });
    }

    @GameTest(maxTicks = 80)
    public void extractorStopsWithSignal(GameTestHelper helper) {
        ChestBlockEntity source = chest(helper, new BlockPos(1, 1, 2));
        source.setItem(0, new net.minecraft.world.item.ItemStack(Items.IRON_INGOT, 3));
        helper.setBlock(new BlockPos(2, 1, 2), conveyor(helper, SWBlocks.CONVEYOR_EXTRACT.get()));
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(count(source, Items.IRON_INGOT) == 3, "com sinal a extratora não devia puxar nada");
            helper.succeed();
        });
    }

    /** O martelo agachado passa o braço para a esquerda, depois para a direita; a chave de fenda puxa 2, 4, 8, 16 e volta a 1. */
    @GameTest(maxTicks = 120)
    public void extractorArmAndSizeChange(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, conveyor(helper, SWBlocks.CONVEYOR_EXTRACT.get()));
        ExtractConveyorBlock block = SWBlocks.CONVEYOR_EXTRACT.get();
        BlockState state = helper.getBlockState(pos);
        Direction forward = helper.getAbsoluteDirection(FORWARD);
        helper.assertValueEqual(forward.getOpposite(), ExtractConveyorBlock.extractDirection(state), "puxa de trás");
        state = ConveyorTools.hammer(block, state, helper.getLevel(), helper.absolutePos(pos), true);
        helper.assertValueEqual(forward.getCounterClockWise(), ExtractConveyorBlock.extractDirection(state), "depois do martelo, da esquerda");
        helper.assertValueEqual(false, state.getValue(ConveyorBlock.WALL_LEFT), "sem parede do lado do braço");
        state = ConveyorTools.hammer(block, state, helper.getLevel(), helper.absolutePos(pos), true);
        helper.assertValueEqual(forward.getClockWise(), ExtractConveyorBlock.extractDirection(state), "depois, da direita");
        helper.setBlock(pos, state);
        // da direita, com 8 por vez: um baú com 20 dá 8 de uma vez
        ChestBlockEntity source = chest(helper, new BlockPos(2, 1, 3));
        source.setItem(0, new net.minecraft.world.item.ItemStack(Items.GOLD_NUGGET, 20));
        var extractor = helper.getBlockEntity(pos, ExtractConveyorBlockEntity.class);
        helper.assertValueEqual(2, extractor.cycleSize(), "tamanho depois da chave");
        extractor.cycleSize();
        helper.assertValueEqual(8, extractor.cycleSize(), "tamanho depois de três voltas");
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.STONE);
        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(12, count(source, Items.GOLD_NUGGET), "a primeira puxada leva 8");
            helper.assertValueEqual(16, extractor.cycleSize(), "tamanho depois de quatro voltas");
            helper.assertValueEqual(1, extractor.cycleSize(), "depois do 16 volta ao 1");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 20)
    public void pipesPutItemsOnTheBelt(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, conveyor(helper, SWBlocks.CONVEYOR_BASIC.get()));
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.STONE);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(storage != null, "a esteira devia aceitar itens de canos e funis");
        long inserted;
        try (Transaction transaction = Transaction.openOuter()) {
            inserted = storage.insert(ItemVariant.of(Items.IRON_NUGGET), 5, transaction);
            transaction.commit();
        }
        helper.assertValueEqual(5L, inserted, "itens aceitos");
        helper.runAfterDelay(1, () -> {
            var items = helper.getEntities(EntityTypes.ITEM, pos, 1.0);
            helper.assertTrue(items.size() == 1 && items.getFirst().getItem().getCount() == 5, "devia aparecer um item com as 5 pepitas em cima");
            helper.succeed();
        });
    }
}
