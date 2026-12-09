package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.entity.PinkSlimeEntity;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.agriculture.AnimalByproductRecolectorBlockEntity;
import net.industrialnexus.machines.machine.agriculture.AnimalGrowthIncreaserBlockEntity;
import net.industrialnexus.machines.machine.agriculture.AnimalResourceHarvesterBlockEntity;
import net.industrialnexus.machines.machine.agriculture.MobSlaughterFactoryBlockEntity;
import net.industrialnexus.machines.machine.agriculture.SewageComposterBlockEntity;
import net.industrialnexus.machines.machine.agriculture.SludgeRefinerBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Sessão 5: animais, abatedouro, esgoto, lodo e slime rosa. */
public class AnimalsGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Vaca adulta em cima do coletor dá esgoto. */
    @GameTest(maxTicks = 60)
    public void sewerCollectsSewage(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ANIMAL_BYPRODUCT_RECOLECTOR.get());
        AnimalByproductRecolectorBlockEntity sewer = helper.getBlockEntity(POS, AnimalByproductRecolectorBlockEntity.class);
        sewer.energy().setStored(sewer.energy().capacity());
        helper.spawnWithNoFreeWill(EntityTypes.COW, POS.above());
        helper.succeedWhen(() -> {
            if (sewer.sewage().amountMb() < AnimalByproductRecolectorBlockEntity.SEWAGE_ADULT) helper.fail("ainda sem esgoto");
        });
    }

    /** Porco atrás da fábrica morre sem drops e vira carne líquida e slime rosa. */
    @GameTest(maxTicks = 80)
    public void slaughterFactoryMakesMeat(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.MOB_SLAUGHTER_FACTORY.get());
        helper.setBlock(POS.south().below(), Blocks.STONE);
        MobSlaughterFactoryBlockEntity factory = helper.getBlockEntity(POS, MobSlaughterFactoryBlockEntity.class);
        factory.energy().setStored(factory.energy().capacity());
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, POS.south());
        helper.succeedWhen(() -> {
            if (pig.isAlive()) helper.fail("o porco ainda está vivo");
            if (factory.meat().amountMb() <= 0) helper.fail("sem carne líquida");
            if (factory.pinkSlime().amountMb() <= 0) helper.fail("sem slime rosa");
            if (!helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(4)).isEmpty()) {
                helper.fail("não deveria soltar itens");
            }
        });
    }

    /** O rancheiro tira leite da vaca adulta. */
    @GameTest(maxTicks = 60)
    public void rancherMilksCow(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ANIMAL_RESOURCE_HARVESTER.get());
        helper.setBlock(POS.south().below(), Blocks.STONE);
        AnimalResourceHarvesterBlockEntity rancher = helper.getBlockEntity(POS, AnimalResourceHarvesterBlockEntity.class);
        rancher.energy().setStored(rancher.energy().capacity());
        helper.spawnWithNoFreeWill(EntityTypes.COW, POS.south());
        helper.succeedWhen(() -> {
            if (rancher.milk().amountMb() < AnimalResourceHarvesterBlockEntity.MILK_PER_COW) helper.fail("ainda sem leite");
        });
    }

    /** Trigo faz o bezerro crescer. */
    @GameTest(maxTicks = 60)
    public void growthIncreaserAgesBabies(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ANIMAL_GROWTH_INCREASER.get());
        helper.setBlock(POS.south().below(), Blocks.STONE);
        AnimalGrowthIncreaserBlockEntity grower = helper.getBlockEntity(POS, AnimalGrowthIncreaserBlockEntity.class);
        grower.energy().setStored(grower.energy().capacity());
        grower.food().container().setItem(0, new ItemStack(Items.WHEAT, 4));
        Cow calf = helper.spawnWithNoFreeWill(EntityTypes.COW, POS.south());
        calf.setAge(-24_000);
        helper.succeedWhen(() -> {
            if (calf.getAge() <= -24_000 + 20 * 20) helper.fail("o bezerro ainda não cresceu");
        });
    }

    /** 2.000 CL de esgoto viram um fertilizante. */
    @GameTest(maxTicks = 200)
    public void composterMakesFertilizer(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.SEWAGE_COMPOSTER_SOLIDIFIER.get());
        SewageComposterBlockEntity composter = helper.getBlockEntity(POS, SewageComposterBlockEntity.class);
        composter.energy().setStored(composter.energy().capacity());
        composter.sewage().fill(IMFluids.fluid(IMFluids.Kind.SEWAGE), 4_000 * MachineTank.MB);
        helper.succeedWhen(() -> {
            boolean fertilizer = false;
            for (int slot = 0; slot < composter.output().size(); slot++) fertilizer |= composter.output().getItem(slot).is(IMItems.FERTILIZER.get());
            if (!fertilizer) helper.fail("ainda sem fertilizante");
        });
    }

    /** Lodo vira terra, areia, argila... */
    @GameTest(maxTicks = 100)
    public void sludgeRefinerMakesEarth(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.SLUDGE_REFINER.get());
        SludgeRefinerBlockEntity refiner = helper.getBlockEntity(POS, SludgeRefinerBlockEntity.class);
        refiner.energy().setStored(refiner.energy().capacity());
        refiner.sludge().fill(IMFluids.fluid(IMFluids.Kind.SLUDGE), 4_000 * MachineTank.MB);
        helper.succeedWhen(() -> {
            if (refiner.output().isEmpty()) helper.fail("ainda sem saída");
        });
    }

    /** A fonte de slime rosa vira um slime rosa. */
    @GameTest(maxTicks = 40)
    public void pinkSlimeFluidSpawnsSlime(GameTestHelper helper) {
        BlockPos pos = POS.above();
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, IMFluids.get(IMFluids.Kind.PINK_SLIME).block().get());
        BlockPos absolute = helper.absolutePos(pos);
        helper.getLevel().getBlockState(absolute).randomTick(helper.getLevel(), absolute, helper.getLevel().getRandom());
        helper.succeedWhen(() -> {
            if (!helper.getBlockState(pos).isAir()) helper.fail("a fonte deveria sumir");
            if (helper.getLevel().getEntitiesOfClass(PinkSlimeEntity.class, new AABB(absolute).inflate(2)).isEmpty()) helper.fail("sem slime rosa");
        });
    }
}
