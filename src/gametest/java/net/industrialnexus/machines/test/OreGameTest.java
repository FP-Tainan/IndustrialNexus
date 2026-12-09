package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.OreFluids;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.ore.OreFermenterBlockEntity;
import net.industrialnexus.machines.machine.ore.OreProcessorBlockEntity;
import net.industrialnexus.machines.machine.ore.OreSieveBlockEntity;
import net.industrialnexus.machines.machine.ore.OreWasherBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Sessão 9: lavadora, fermentação, peneira e processador de minério. */
public class OreGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Minério de ferro + carne líquida = carne de minério crua de ferro. */
    @GameTest(maxTicks = 200)
    public void washerMakesRawOreFluid(GameTestHelper helper) {
        if (!"iron".equals(OreFluids.materialOf(new ItemStack(Items.IRON_ORE)))) helper.fail("minério de ferro deveria ter material iron");
        helper.setBlock(POS, IMBlocks.ORE_WASHER.get());
        OreWasherBlockEntity washer = helper.getBlockEntity(POS, OreWasherBlockEntity.class);
        washer.energy().setStored(washer.energy().capacity());
        washer.addons().setItem(0, new ItemStack(IMItems.SPEED_UPGRADE_2.get()));
        washer.meat().fill(IMFluids.fluid(IMFluids.Kind.MEAT), 1_000 * MachineTank.MB);
        washer.ore().container().setItem(0, new ItemStack(Items.IRON_ORE, 2));
        helper.succeedWhen(() -> {
            if (!washer.output().has(OreFluids.raw("iron"), OreFluids.RAW_PER_ORE * MachineTank.MB)) helper.fail("ainda sem carne de minério de ferro");
        });
    }

    /** Com magma embaixo e gelo do lado, a crua vira fermentada em dobro. */
    @GameTest(maxTicks = 80)
    public void fermenterNeedsHeatAndCold(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(POS, IMBlocks.ORE_FERMENTER.get());
        helper.setBlock(POS.east(), Blocks.ICE);
        OreFermenterBlockEntity fermenter = helper.getBlockEntity(POS, OreFermenterBlockEntity.class);
        fermenter.energy().setStored(fermenter.energy().capacity());
        fermenter.input().fill(OreFluids.raw("iron"), 100 * MachineTank.MB);
        helper.succeedWhen(() -> {
            if (!fermenter.hasHotSource() || !fermenter.hasColdSource()) helper.fail("deveria achar calor e frio");
            if (!fermenter.output().has(OreFluids.fermented("iron"), 40 * MachineTank.MB)) helper.fail("ainda sem fermentada");
        });
    }

    /** Fermentada de ferro + areia = produto do ferro. */
    @GameTest(maxTicks = 120)
    public void sieveMakesProduct(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ORE_SIEVE.get());
        OreSieveBlockEntity sieve = helper.getBlockEntity(POS, OreSieveBlockEntity.class);
        sieve.energy().setStored(sieve.energy().capacity());
        sieve.input().fill(OreFluids.fermented("iron"), 300 * MachineTank.MB);
        sieve.sieve().container().setItem(0, new ItemStack(Items.SAND, 3));
        ItemStack expected = OreFluids.productOf("iron");
        helper.succeedWhen(() -> {
            if (!ItemStack.isSameItem(sieve.output().getItem(0), expected)) helper.fail("ainda sem " + expected);
        });
    }

    /** 2.000 CL de slime rosa + lingote de ferro = lingote de slime rosa. */
    @GameTest(maxTicks = 120)
    public void sieveMakesPinkSlimeIngot(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ORE_SIEVE.get());
        OreSieveBlockEntity sieve = helper.getBlockEntity(POS, OreSieveBlockEntity.class);
        sieve.energy().setStored(sieve.energy().capacity());
        sieve.input().fill(IMFluids.fluid(IMFluids.Kind.PINK_SLIME), 2_000 * MachineTank.MB);
        sieve.sieve().container().setItem(0, new ItemStack(Items.IRON_INGOT));
        helper.succeedWhen(() -> {
            if (!sieve.output().getItem(0).is(IMItems.PINK_SLIME_INGOT.get())) helper.fail("ainda sem lingote de slime rosa");
        });
    }

    /** Minério de diamante com 600 CL de essência: diamantes com Fortuna III. */
    @GameTest(maxTicks = 80)
    public void processorBreaksOreWithFortune(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ORE_PROCESSOR.get());
        OreProcessorBlockEntity processor = helper.getBlockEntity(POS, OreProcessorBlockEntity.class);
        processor.energy().setStored(processor.energy().capacity());
        processor.essence().fill(IMFluids.fluid(IMFluids.Kind.ESSENCE), 600 * MachineTank.MB);
        if (processor.fortuneLevel() != 3) helper.fail("600 CL deveriam dar Fortuna III");
        if (!processor.input().canInsert(new ItemStack(Items.DIAMOND_ORE))) helper.fail("deveria aceitar minério de diamante");
        processor.input().container().setItem(0, new ItemStack(Items.DIAMOND_ORE));
        helper.succeedWhen(() -> {
            if (!processor.output().getItem(0).is(Items.DIAMOND)) helper.fail("ainda sem diamante");
            if (processor.essence().amountMb() != 0) helper.fail("deveria gastar a essência");
        });
    }
}
