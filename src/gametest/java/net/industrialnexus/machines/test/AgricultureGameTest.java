package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.agriculture.CropEnrichMaterialInjectorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.CropRecolectorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.CropSowerBlockEntity;
import net.industrialnexus.machines.machine.agriculture.HydratorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.PlantInteractorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.SporesRecreatorBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.material.Fluids;

/** Sessão 4: máquinas de plantação e a área de trabalho com addon de alcance. */
public class AgricultureGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Sem addon a área é 1×1; alcance +3 dá 7×7. */
    @GameTest(maxTicks = 20)
    public void rangeAddonGrowsWorkingArea(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.HYDRATOR.get());
        HydratorBlockEntity hydrator = helper.getBlockEntity(POS, HydratorBlockEntity.class);
        if (hydrator.areaPositions().size() != 1) helper.fail("sem addon deveria ser 1 bloco, é " + hydrator.areaPositions().size());
        ItemStack addon = new ItemStack(IMItems.RANGE_ADDONS.get(2).get());
        if (!hydrator.canInstallAddon(addon)) helper.fail("o hidratador aceita alcance");
        hydrator.addons().setItem(0, addon);
        if (hydrator.areaPositions().size() != 49) helper.fail("alcance +3 deveria dar 49 blocos, dá " + hydrator.areaPositions().size());
        helper.succeed();
    }

    /** Trigo maduro atrás do coletor vira trigo na saída e lodo no tanque. */
    @GameTest(maxTicks = 100)
    public void cropRecolectorHarvestsWheat(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CROP_RECOLECTOR.get());
        helper.setBlock(POS.south().below(), Blocks.FARMLAND);
        helper.setBlock(POS.south(), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
        CropRecolectorBlockEntity recolector = helper.getBlockEntity(POS, CropRecolectorBlockEntity.class);
        recolector.energy().setStored(recolector.energy().capacity());
        helper.succeedWhen(() -> {
            boolean wheat = false;
            for (int slot = 0; slot < recolector.output().size(); slot++) wheat |= recolector.output().getItem(slot).is(Items.WHEAT);
            if (!wheat) helper.fail("ainda sem trigo colhido");
            if (recolector.sludge().amountMb() <= 0) helper.fail("deveria fazer lodo");
        });
    }

    /** O semeador ara a terra acima dele e planta a semente. */
    @GameTest(maxTicks = 100)
    public void cropSowerPlantsSeeds(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CROP_SOWER.get());
        helper.setBlock(POS.above(), Blocks.DIRT);
        CropSowerBlockEntity sower = helper.getBlockEntity(POS, CropSowerBlockEntity.class);
        sower.energy().setStored(sower.energy().capacity());
        sower.seeds().container().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 4));
        helper.succeedWhen(() -> {
            if (!helper.getBlockState(POS.above(2)).is(Blocks.WHEAT)) helper.fail("ainda sem trigo plantado");
            if (!helper.getBlockState(POS.above()).is(Blocks.FARMLAND)) helper.fail("a terra deveria ser arada");
        });
    }

    /** O fertilizador faz o trigo crescer com farinha de osso. */
    @GameTest(maxTicks = 100)
    public void fertilizerGrowsCrops(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CROP_ENRICH_MATERIAL_INJECTOR.get());
        helper.setBlock(POS.south().below(), Blocks.FARMLAND);
        helper.setBlock(POS.south(), Blocks.WHEAT);
        CropEnrichMaterialInjectorBlockEntity injector = helper.getBlockEntity(POS, CropEnrichMaterialInjectorBlockEntity.class);
        injector.energy().setStored(injector.energy().capacity());
        injector.fertilizer().container().setItem(0, new ItemStack(Items.BONE_MEAL, 8));
        helper.succeedWhen(() -> {
            if (helper.getBlockState(POS.south()).getValue(CropBlock.AGE) <= 0) helper.fail("o trigo ainda não cresceu");
        });
    }

    /** Arbusto de bagas maduro: o catador guarda as bagas. */
    @GameTest(maxTicks = 100)
    public void plantInteractorPicksBerries(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.PLANT_INTERACTOR.get());
        helper.setBlock(POS.south().below(), Blocks.GRASS_BLOCK);
        helper.setBlock(POS.south(), Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
        PlantInteractorBlockEntity interactor = helper.getBlockEntity(POS, PlantInteractorBlockEntity.class);
        interactor.energy().setStored(interactor.energy().capacity());
        helper.succeedWhen(() -> {
            boolean berries = false;
            for (int slot = 0; slot < interactor.output().size(); slot++) berries |= interactor.output().getItem(slot).is(Items.SWEET_BERRIES);
            if (!berries) helper.fail("ainda sem bagas");
        });
    }

    /** 1 cogumelo + 500 CL de água viram 2 cogumelos. */
    @GameTest(maxTicks = 100)
    public void sporesRecreatorDoublesMushrooms(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.SPORES_RECREATOR.get());
        SporesRecreatorBlockEntity recreator = helper.getBlockEntity(POS, SporesRecreatorBlockEntity.class);
        recreator.energy().setStored(recreator.energy().capacity());
        recreator.water().fill(Fluids.WATER, 1_000 * MachineTank.MB);
        recreator.input().container().setItem(0, new ItemStack(Items.RED_MUSHROOM));
        helper.succeedWhen(() -> {
            ItemStack out = recreator.output().getItem(0);
            if (!out.is(Items.RED_MUSHROOM) || out.getCount() != 2) helper.fail("deveria ter 2 cogumelos vermelhos");
        });
    }
}
