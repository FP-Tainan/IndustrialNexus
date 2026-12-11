package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.BarrelBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.FluidPumpBlock;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.industrialnexus.steelworks.block.entity.FluidPlacerBlockEntity;
import net.industrialnexus.steelworks.block.entity.FluidPumpBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** Fatia 7n do Steelworks: a bomba de pressão (bomba de fluido do IE) e a saída de fluido. */
public class FluidPumpGameTest {
    private static final long BUCKET = FluidConstants.BUCKET;
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

    /** Põe a bomba e a coluna, com as faces dadas em direções da arena (as outras sem nada). */
    private static FluidPumpBlockEntity pump(GameTestHelper helper, BlockPos rel, Map<Direction, SideConfig> sides) {
        BlockState state = SWBlocks.PRESSURE_PUMP.get().defaultBlockState();
        for (Direction side : FluidPumpBlock.CONFIGURABLE) state = state.setValue(CapacitorBlock.SIDES.get(side), SideConfig.NONE);
        for (Map.Entry<Direction, SideConfig> entry : sides.entrySet()) {
            Direction abs = entry.getKey().getAxis().isHorizontal() ? helper.getAbsoluteDirection(entry.getKey()) : entry.getKey();
            state = state.setValue(CapacitorBlock.SIDES.get(abs), entry.getValue());
        }
        BlockPos abs = helper.absolutePos(rel);
        helper.getLevel().setBlock(abs, state, 3);
        helper.getLevel().setBlock(abs.above(), state.setValue(FluidPumpBlock.DUMMY, true), 3);
        return (FluidPumpBlockEntity) helper.getLevel().getBlockEntity(abs);
    }

    private static FluidPumpBlockEntity pumpAt(GameTestHelper helper, BlockPos rel) {
        return (FluidPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rel));
    }

    private static boolean fullWaterCauldron(GameTestHelper helper, BlockPos rel) {
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(rel));
        return state.is(Blocks.WATER_CAULDRON) && state.getValue(LayeredCauldronBlock.LEVEL) == 3;
    }

    private static void waterCauldron(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
    }

    /** Põe a bomba com a mão: a coluna aparece em cima; quebrar a coluna leva a bomba junto e dá um item só. */
    @GameTest(maxTicks = 20)
    public void pumpStandsTwoTallAndBreaksWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockState state = SWBlocks.PRESSURE_PUMP.get().defaultBlockState();
        level.setBlock(abs, state, 3);
        state.getBlock().setPlacedBy(level, abs, state, null, ItemStack.EMPTY);
        BlockState top = level.getBlockState(abs.above());
        helper.assertTrue(top.is(SWBlocks.PRESSURE_PUMP.get()) && top.getValue(FluidPumpBlock.DUMMY), "a coluna deveria estar em cima da bomba");
        helper.assertTrue(FluidPumpBlock.config(state, Direction.DOWN) == SideConfig.INPUT, "de fábrica a bomba puxa por baixo");
        level.destroyBlock(abs.above(), true);
        helper.assertTrue(level.getBlockState(abs).isAir(), "a bomba deveria sair junto com a coluna");
        helper.runAfterDelay(2, () -> {
            long pumps = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2)).stream()
                    .filter(item -> item.getItem().is(SWBlocks.PRESSURE_PUMP.get().asItem())).mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertTrue(pumps == 1, "deveria cair uma bomba só: " + pumps);
            helper.succeed();
        });
    }

    /**
     * Sem sinal de redstone a bomba não puxa; com ele, puxa pelo cano o caldeirão do outro lado (a rede dá o tanque) e
     * enche o caldeirão vazio da saída.
     */
    @GameTest(maxTicks = 100)
    public void pumpPullsThroughThePipeWithRedstone(GameTestHelper helper) {
        waterCauldron(helper, new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(2, 1, 1), SWBlocks.FLUID_PIPE.get());
        FluidPumpBlockEntity pump = pump(helper, new BlockPos(3, 1, 1), Map.of(Direction.WEST, SideConfig.INPUT, Direction.EAST, SideConfig.OUTPUT));
        pump.setStoredEnergy(FluidPumpBlockEntity.CAPACITY);
        helper.setBlock(new BlockPos(4, 1, 1), Blocks.CAULDRON);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(fullWaterCauldron(helper, new BlockPos(1, 1, 1)), "sem redstone a bomba não deveria puxar");
            helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(4, 1, 1))).is(Blocks.CAULDRON), "a saída deveria seguir vazia");
            helper.setBlock(new BlockPos(3, 1, 2), Blocks.REDSTONE_BLOCK);
            helper.succeedWhen(() -> {
                helper.assertTrue(fullWaterCauldron(helper, new BlockPos(4, 1, 1)), "o caldeirão da saída deveria encher");
                helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(1, 1, 1))).is(Blocks.CAULDRON),
                        "o caldeirão do outro lado do cano deveria esvaziar");
            });
        });
    }

    /**
     * O tanque da bomba sai sempre pelas faces de saída, com ou sem redstone. Num cano, com energia, vai sob pressão: um
     * balde por tique chega ao barril e cada vez custa 5 Flux; sem energia, só 50 mB por tique.
     */
    @GameTest(maxTicks = 40)
    public void pressureNeedsEnergy(GameTestHelper helper) {
        BarrelBlockEntity[] barrels = new BarrelBlockEntity[2];
        FluidPumpBlockEntity[] pumps = new FluidPumpBlockEntity[2];
        for (int i = 0; i < 2; i++) {
            int z = 1 + 2 * i;
            pumps[i] = pump(helper, new BlockPos(1, 1, z), Map.of(Direction.EAST, SideConfig.OUTPUT));
            pumps[i].setFluid(WATER, 4 * BUCKET);
            helper.setBlock(new BlockPos(2, 1, z), SWBlocks.FLUID_PIPE.get());
            helper.setBlock(new BlockPos(3, 1, z), SWBlocks.FLUID_PIPE.get());
            helper.setBlock(new BlockPos(3, 2, z), SWBlocks.METAL_BARREL.get().defaultBlockState().setValue(BarrelBlock.DOWN, SideConfig.INPUT)
                    .setValue(BarrelBlock.UP, SideConfig.NONE));
            barrels[i] = (BarrelBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 2, z)));
        }
        pumps[0].setStoredEnergy(FluidPumpBlockEntity.CAPACITY);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(barrels[0].amount() == 4 * BUCKET, "com energia os quatro baldes deveriam ter chegado: " + barrels[0].amount());
            helper.assertTrue(pumps[0].storedEnergy() < FluidPumpBlockEntity.CAPACITY, "a pressão deveria ter custado energia");
            long slow = barrels[1].amount();
            helper.assertTrue(slow > 0 && slow <= 7 * FluidConstants.BUCKET * 50 / 1000,
                    "sem energia deveriam passar só 50 mB por tique: " + slow * 1000 / BUCKET + " mB");
            helper.succeed();
        });
    }

    /** Em cima de uma fonte de água com duas fontes vizinhas, tira um balde de cada vez, sem acabar com a água. */
    @GameTest(maxTicks = 60)
    public void pumpDrinksAnEndlessSpring(GameTestHelper helper) {
        // a camada 0 da arena é ar: o piso de pedra segura a água
        for (int y = 0; y <= 1; y++) for (int x = 0; x <= 4; x++) for (int z = 1; z <= 3; z++) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        for (int x = 1; x <= 3; x++) helper.setBlock(new BlockPos(x, 1, 2), Blocks.WATER);
        FluidPumpBlockEntity pump = pump(helper, new BlockPos(2, 2, 2), Map.of(Direction.DOWN, SideConfig.INPUT));
        pump.setStoredEnergy(FluidPumpBlockEntity.CAPACITY);
        helper.setBlock(new BlockPos(2, 2, 3), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            helper.assertTrue(pump.amount() >= BUCKET && pump.fluid().equals(WATER), "a bomba deveria ter um balde de água: " + pump.amount());
            helper.assertTrue(helper.getLevel().getFluidState(helper.absolutePos(new BlockPos(2, 1, 2))).isSource(), "a fonte deveria continuar lá");
            helper.assertTrue(pump.storedEnergy() <= FluidPumpBlockEntity.CAPACITY - FluidPumpBlockEntity.CONSUMPTION,
                    "cada balde do mundo custa 250 Flux");
        });
    }

    /** A lava não refaz fonte: a bomba acha as fontes ligadas e as tira uma a uma, deixando pedregulho. */
    @GameTest(maxTicks = 300)
    public void pumpEmptiesLavaAndLeavesCobble(GameTestHelper helper) {
        for (int y = 0; y <= 1; y++) for (int x = 0; x <= 4; x++) for (int z = 1; z <= 3; z++) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        for (int x = 1; x <= 3; x++) helper.setBlock(new BlockPos(x, 1, 2), Blocks.LAVA);
        FluidPumpBlockEntity pump = pump(helper, new BlockPos(2, 2, 2), Map.of(Direction.DOWN, SideConfig.INPUT));
        pump.setStoredEnergy(FluidPumpBlockEntity.CAPACITY);
        helper.setBlock(new BlockPos(2, 2, 3), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            for (int x = 1; x <= 3; x++) {
                helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(x, 1, 2))).is(Blocks.COBBLESTONE),
                        "a fonte de lava em x=" + x + " deveria ter virado pedregulho");
            }
            helper.assertTrue(pump.amount() == 3 * BUCKET && pump.fluid().equals(FluidVariant.of(Fluids.LAVA)),
                    "a bomba deveria ter os três baldes de lava: " + pump.amount());
        });
    }

    /**
     * O martelo numa face da bomba passa para a configuração seguinte; agachado na coluna, desliga o pedregulho; a chave
     * de fenda inverte o redstone.
     */
    @GameTest(maxTicks = 20)
    public void hammerConfiguresThePump(GameTestHelper helper) {
        FluidPumpBlockEntity pump = pump(helper, new BlockPos(2, 1, 2), Map.of(Direction.DOWN, SideConfig.INPUT));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
        Direction east = helper.getAbsoluteDirection(Direction.EAST);
        Vec3 face = Vec3.atCenterOf(abs).add(Vec3.atLowerCornerOf(east.getUnitVec3i()).scale(0.5));
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND, new BlockHitResult(face, east, abs, false));
        helper.assertTrue(pump.config(east) == SideConfig.INPUT, "o martelo deveria ter feito da face uma entrada: " + pump.config(east));
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND, new BlockHitResult(face, east, abs, false));
        helper.assertTrue(pump.config(east) == SideConfig.OUTPUT, "a segunda batida deveria fazer dela uma saída: " + pump.config(east));
        player.setShiftKeyDown(true);
        BlockPos column = abs.above();
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(column), east, column, false));
        helper.assertTrue(!pump.placesCobble(), "agachado na coluna, o martelo deveria desligar o pedregulho");
        helper.succeed();
    }

    /** A saída de fluido enche o poço de baixo para cima, um balde a cada 16 tiques, antes das casas do lado dela. */
    @GameTest(maxTicks = 120)
    public void outletFillsTheWellFromTheBottom(GameTestHelper helper) {
        // a camada 0 da arena é ar: o poço tem fundo de pedra
        for (int y = 0; y <= 3; y++) {
            for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) {
                if (y == 0 || x != 2 || z != 2) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(new BlockPos(2, 4, 2).relative(side), Blocks.GLASS);
        helper.setBlock(new BlockPos(2, 4, 2), SWBlocks.FLUID_PLACER.get());
        FluidPlacerBlockEntity outlet = (FluidPlacerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(2, 4, 2)));
        outlet.setFluid(WATER, 3 * BUCKET);
        helper.succeedWhen(() -> {
            for (int y = 1; y <= 3; y++) {
                helper.assertTrue(helper.getLevel().getFluidState(helper.absolutePos(new BlockPos(2, y, 2))).isSourceOfType(Fluids.WATER),
                        "o poço deveria estar cheio de fontes em y=" + y + ": " + java.util.stream.IntStream.rangeClosed(0, 4)
                                .mapToObj(k -> helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(2, k, 2))).toString()).toList()
                                + " tanque " + outlet.amount());
            }
            helper.assertTrue(outlet.amount() == 0, "os três baldes deveriam ter saído: " + outlet.amount());
        });
    }
}
