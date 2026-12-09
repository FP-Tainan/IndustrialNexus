package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.world.LatexProcessingUnitBlockEntity;
import net.industrialnexus.machines.machine.world.TreeFluidExtractorBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** Sessões 1 e 2: fundação (fluidos, addons, framework de máquinas) e a linha do látex. */
public class FoundationGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    @GameTest(maxTicks = 20)
    public void modAndCraftEnergyLoad(GameTestHelper helper) {
        if (!FabricLoader.getInstance().isModLoaded("industrialnexus")) helper.fail("o Industrial Nexus deveria carregar");
        helper.succeed();
    }

    /** Os 9 fluidos têm fonte, bloco e balde. */
    @GameTest(maxTicks = 20)
    public void fluidsHaveBlocksAndBuckets(GameTestHelper helper) {
        for (IMFluids.Entry entry : IMFluids.all()) {
            if (!(entry.bucket().get() instanceof BucketItem)) helper.fail("sem balde: " + entry.name());
            if (entry.block().get().defaultBlockState().getFluidState().getType() != entry.fluid()) helper.fail("bloco errado: " + entry.name());
        }
        helper.succeed();
    }

    /** Extrator de árvore: tronco atrás dele vira látex no tanque. */
    @GameTest(maxTicks = 40)
    public void treeFluidExtractorCollectsLatex(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.TREE_FLUID_EXTRACTOR.get());
        // de frente para o norte: o tronco fica atrás, ao sul
        helper.setBlock(POS.south(), Blocks.ACACIA_LOG);
        TreeFluidExtractorBlockEntity extractor = helper.getBlockEntity(POS, TreeFluidExtractorBlockEntity.class);
        helper.succeedWhen(() -> {
            if (extractor.tank().amountMb() < 3) helper.fail("ainda sem látex no tanque");
        });
    }

    /** Unidade de látex: água + látex + energia viram borracha seca pequena; upgrade de velocidade encaixa. */
    @GameTest(maxTicks = 200)
    public void latexProcessingUnitMakesTinyDryRubber(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.LATEX_PROCESSING_UNIT.get());
        LatexProcessingUnitBlockEntity unit = helper.getBlockEntity(POS, LatexProcessingUnitBlockEntity.class);
        unit.water().fill(Fluids.WATER, 2_000 * MachineTank.MB);
        unit.latex().fill(IMFluids.fluid(IMFluids.Kind.LATEX), 200 * MachineTank.MB);
        unit.energy().setStored(unit.energy().capacity());
        if (!unit.canInstallAddon(new ItemStack(IMItems.SPEED_UPGRADE_1.get()))) helper.fail("o upgrade de velocidade deveria encaixar");
        if (unit.canInstallAddon(new ItemStack(IMItems.RANGE_ADDONS.getFirst().get()))) helper.fail("a unidade não tem área: sem addon de alcance");
        unit.addons().setItem(0, new ItemStack(IMItems.SPEED_UPGRADE_1.get()));
        if (unit.addonTier(AddonItem.Type.SPEED) != 1) helper.fail("nível de velocidade deveria ser 1");
        helper.succeedWhen(() -> {
            if (unit.output().getItem(0).getItem() != IMItems.TINYDRYRUBBER.get()) helper.fail("ainda sem borracha seca pequena");
            if (unit.water().amountMb() > 1_000) helper.fail("deveria gastar 1.000 CL de água");
        });
    }
}
