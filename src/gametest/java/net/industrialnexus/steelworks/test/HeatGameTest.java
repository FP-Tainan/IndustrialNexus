package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.FurnaceHeaterBlock;
import net.industrialnexus.steelworks.block.entity.FurnaceHeaterBlockEntity;
import net.industrialnexus.steelworks.block.entity.ThermoelectricBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/** Fatia 6c do Steelworks: o gerador termoelétrico e o aquecedor externo. */
public class HeatGameTest {
    private static final BlockPos CENTER = new BlockPos(3, 2, 3);

    /** Água de um lado e lava do outro: √(1300 − 300) ÷ 2 = 15 Flux/t, que saem por qualquer face. */
    @GameTest(maxTicks = 20)
    public void waterAndLavaMakeEnergy(GameTestHelper helper) {
        helper.setBlock(CENTER, SWBlocks.THERMOELECTRIC_GENERATOR.get());
        ThermoelectricBlockEntity generator = helper.getBlockEntity(CENTER, ThermoelectricBlockEntity.class);
        helper.setBlock(CENTER.west(), Blocks.WATER);
        helper.assertTrue(generator.energyOutput() == -1, "com um lado só não deveria gerar: " + generator.energyOutput());
        helper.setBlock(CENTER.east(), Blocks.LAVA);
        helper.assertTrue(generator.energyOutput() == 15, "água e lava deveriam dar 15: " + generator.energyOutput());
        for (Direction side : Direction.values()) {
            if (!(generator.node(side) instanceof EnergySource source) || source.availablePower() != Voltages.power(15))
                helper.fail("a face " + side + " deveria entregar " + Voltages.power(15));
        }
        helper.succeed();
    }

    /** Os eixos somam: água e lava (15) mais gelo azul e urânio na vertical, √1800 ÷ 2 = 21. Vizinhos não contam. */
    @GameTest(maxTicks = 20)
    public void axesAddUp(GameTestHelper helper) {
        helper.setBlock(CENTER, SWBlocks.THERMOELECTRIC_GENERATOR.get());
        ThermoelectricBlockEntity generator = helper.getBlockEntity(CENTER, ThermoelectricBlockEntity.class);
        helper.setBlock(CENTER.west(), Blocks.WATER);
        helper.setBlock(CENTER.north(), Blocks.LAVA);
        helper.assertTrue(generator.energyOutput() == -1, "lados vizinhos não deveriam gerar: " + generator.energyOutput());
        helper.setBlock(CENTER.north(), Blocks.AIR);
        helper.setBlock(CENTER.east(), Blocks.LAVA);
        helper.setBlock(CENTER.below(), Blocks.BLUE_ICE);
        helper.setBlock(CENTER.above(), IC2AutoBlocks.URANIUM_BLOCK.get());
        helper.assertTrue(generator.energyOutput() == 36, "15 + 21 deveriam dar 36: " + generator.energyOutput());
        helper.setBlock(CENTER.above(), Blocks.STONE);
        helper.assertTrue(generator.energyOutput() == 15, "pedra não tem temperatura; sobra 15: " + generator.energyOutput());
        helper.succeed();
    }

    private static FurnaceBlockEntity furnace(GameTestHelper helper, BlockPos pos, ItemStack input) {
        helper.setBlock(pos, Blocks.FURNACE);
        FurnaceBlockEntity furnace = helper.getBlockEntity(pos, FurnaceBlockEntity.class);
        furnace.setItem(0, input);
        return furnace;
    }

    private static FurnaceHeaterBlockEntity heater(GameTestHelper helper, BlockPos pos, Direction facing, long energy) {
        helper.setBlock(pos, SWBlocks.FURNACE_HEATER.get().defaultBlockState().setValue(FurnaceHeaterBlock.FACING, facing));
        FurnaceHeaterBlockEntity heater = helper.getBlockEntity(pos, FurnaceHeaterBlockEntity.class);
        heater.setStoredEnergy(energy);
        return heater;
    }

    /** Aquecedor cheio encostado numa fornalha com ferro bruto: ela acende sem combustível e cozinha. */
    @GameTest(maxTicks = 400)
    public void heaterCooksWithoutFuel(GameTestHelper helper) {
        FurnaceBlockEntity furnace = furnace(helper, CENTER.west(), new ItemStack(Items.RAW_IRON, 2));
        FurnaceHeaterBlockEntity heater = heater(helper, CENTER, Direction.EAST, Voltages.energy(32_000));
        long start = heater.storedEnergy();
        helper.succeedWhen(() -> {
            if (!helper.getBlockState(CENTER.west()).getValue(AbstractFurnaceBlock.LIT)) helper.fail("a fornalha ainda está apagada");
            if (!furnace.getItem(2).is(Items.IRON_INGOT)) helper.fail("o ferro ainda não saiu");
            if (!furnace.getItem(1).isEmpty()) helper.fail("não deveria haver combustível");
            if (heater.storedEnergy() >= start) helper.fail("o aquecedor deveria ter gastado energia");
            if (!heater.isActive()) helper.fail("o aquecedor deveria estar ativo");
        });
    }

    /** Fornalha vazia não aquece; sem energia guardada também não. A tomada é a única entrada. */
    @GameTest(maxTicks = 60)
    public void heaterIdlesWithoutWork(GameTestHelper helper) {
        furnace(helper, CENTER.west(), ItemStack.EMPTY);
        FurnaceHeaterBlockEntity full = heater(helper, CENTER, Direction.EAST, Voltages.energy(32_000));
        BlockPos second = new BlockPos(3, 2, 6);
        furnace(helper, second.west(), new ItemStack(Items.RAW_IRON));
        FurnaceHeaterBlockEntity empty = heater(helper, second, Direction.EAST, 0);
        helper.assertTrue(full.node(Direction.EAST) != null && full.node(Direction.WEST) == null, "a energia só entra pela tomada");
        helper.runAfterDelay(40, () -> {
            if (helper.getBlockState(CENTER.west()).getValue(AbstractFurnaceBlock.LIT)) helper.fail("fornalha vazia não deveria acender");
            if (full.storedEnergy() != Voltages.energy(32_000)) helper.fail("sem trabalho não deveria gastar: " + full.storedEnergy());
            if (helper.getBlockState(second.west()).getValue(AbstractFurnaceBlock.LIT)) helper.fail("sem energia não deveria acender");
            if (empty.isActive()) helper.fail("sem energia não deveria ficar ativo");
            helper.succeed();
        });
    }
}
