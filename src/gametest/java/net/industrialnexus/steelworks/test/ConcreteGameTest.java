package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.fluid.ConcreteFluid;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Concreto líquido: velho o bastante, a fonte presa num buraco vira concreto, e prende quem estava dentro, que não anda
 * até o bloco sair; a lâmina fina vira laje; o novo escorre e ainda não endurece.
 */
public class ConcreteGameTest {
    private static final BlockPos PIT = new BlockPos(2, 1, 2);

    /** Um buraco de um bloco, com pedra embaixo e dos quatro lados. */
    private static void pit(GameTestHelper helper) {
        helper.setBlock(PIT.below(), Blocks.STONE);
        for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(PIT.relative(side), Blocks.STONE);
    }

    private static BlockState concrete(int level, int age) {
        return IC2Fluids.LIQUID_CONCRETE.block().get().defaultBlockState().setValue(LiquidBlock.LEVEL, level)
                .setValue(ConcreteFluid.ConcreteFluidBlock.AGE, age);
    }

    @GameTest(maxTicks = 100)
    public void oldConcreteSetsAndTrapsTheFeet(GameTestHelper helper) {
        pit(helper);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, PIT);
        helper.setBlock(PIT, concrete(0, ConcreteFluid.MAX_AGE));
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(SWBlocks.CONCRETE.get(), PIT);
            helper.assertTrue(pig.hasEffect(SWEffects.concreteFeet()), "o porco dentro deveria ficar com os pés no concreto");
            helper.assertValueEqual(0.0, pig.getAttributeValue(Attributes.MOVEMENT_SPEED), "com os pés no concreto não se anda");
        });
    }

    /** Quebrado o concreto, o efeito some sozinho. */
    @GameTest(maxTicks = 100)
    public void breakingTheConcreteFreesTheFeet(GameTestHelper helper) {
        pit(helper);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, PIT);
        helper.setBlock(PIT, concrete(0, ConcreteFluid.MAX_AGE));
        boolean[] broken = {false};
        helper.onEachTick(() -> {
            if (!broken[0] && pig.hasEffect(SWEffects.concreteFeet())) {
                broken[0] = true;
                helper.setBlock(PIT, Blocks.AIR);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(broken[0], "o concreto ainda não endureceu");
            helper.assertFalse(pig.hasEffect(SWEffects.concreteFeet()), "fora do concreto o efeito deveria sumir");
        });
    }

    /** A lâmina fina (nível 6) vira laje, mesmo escorrendo sem fonte. */
    @GameTest(maxTicks = 100)
    public void aThinSheetBecomesASlab(GameTestHelper helper) {
        pit(helper);
        helper.setBlock(PIT, concrete(6, ConcreteFluid.MAX_AGE));
        helper.succeedWhen(() -> helper.assertBlockPresent(SWBlocks.CONCRETE_SLAB.get(), PIT));
    }

    /** O concreto novo envelhece um passo a cada 20 tiques e ainda é líquido depois de dois passos. */
    @GameTest(maxTicks = 100)
    public void freshConcreteStaysLiquidForAWhile(GameTestHelper helper) {
        pit(helper);
        helper.setBlock(PIT, concrete(0, 0));
        helper.runAfterDelay(50, () -> {
            BlockState state = helper.getBlockState(PIT);
            helper.assertTrue(state.getBlock() == IC2Fluids.LIQUID_CONCRETE.block().get(), "o concreto novo ainda deveria ser líquido");
            int age = state.getValue(ConcreteFluid.ConcreteFluidBlock.AGE);
            helper.assertTrue(age >= 2 && age <= 3, "depois de 50 tiques deveria ter envelhecido dois passos: " + age);
            helper.succeed();
        });
    }
}
