package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.item.InfinityDrillItem;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Sessão 13b: níveis e combustível da broca infinita. */
public class InfinityDrillGameTest {
    /** A energia guardada decide até onde a área cresce. */
    @GameTest(maxTicks = 20)
    public void tierFollowsStoredEnergy(GameTestHelper helper) {
        ItemStack drill = new ItemStack(IMItems.INFINITY_DRILL.get());
        if (InfinityDrillItem.tier(drill) != InfinityDrillItem.Tier.POOR) helper.fail("sem energia deveria ser o nível mais baixo");
        InfinityDrillItem.setEnergy(drill, InfinityDrillItem.Tier.RARE.energy);
        if (InfinityDrillItem.maxTier(drill) != InfinityDrillItem.Tier.RARE) helper.fail("deveria chegar ao nível raro");
        if (InfinityDrillItem.tier(drill).radius != 3) helper.fail("o nível raro deveria dar raio 3");
        helper.succeed();
    }

    /** Sem combustível a broca não quebra nada; com biocombustível, quebra rápido. */
    @GameTest(maxTicks = 20)
    public void needsFuelToMine(GameTestHelper helper) {
        ItemStack drill = new ItemStack(IMItems.INFINITY_DRILL.get());
        if (drill.getItem().getDestroySpeed(drill, Blocks.STONE.defaultBlockState()) != 0.0F) helper.fail("sem combustível não deveria quebrar");
        ItemFluidStorage.set(drill, FluidVariant.of(IMFluids.fluid(IMFluids.Kind.BIOFUEL)), 1_000 * MachineTank.MB);
        if (drill.getItem().getDestroySpeed(drill, Blocks.STONE.defaultBlockState()) != InfinityDrillItem.SPEED) helper.fail("com biocombustível deveria quebrar rápido");
        helper.succeed();
    }
}
