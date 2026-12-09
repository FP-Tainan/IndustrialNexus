package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.generator.BiofuelGeneratorBlockEntity;
import net.industrialnexus.machines.machine.generator.BioreactorBlockEntity;
import net.industrialnexus.machines.machine.generator.LavaFabricatorBlockEntity;
import net.industrialnexus.machines.machine.generator.PetrifiedFuelGeneratorBlockEntity;
import net.industrialnexus.machines.machine.generator.PitifulFuelGeneratorBlockEntity;
import net.industrialnexus.machines.machine.generator.ProteinReactorBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

/** Sessão 3: geradores, reatores e fabricador de lava. */
public class GeneratorsGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Carvão: 80 FE/t = 8.000 CW, e a energia entra no buffer. */
    @GameTest(maxTicks = 40)
    public void petrifiedGeneratorBurnsCoal(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.PETRIFIED_FUEL_GENERATOR.get());
        PetrifiedFuelGeneratorBlockEntity generator = helper.getBlockEntity(POS, PetrifiedFuelGeneratorBlockEntity.class);
        if (!generator.accepts(new ItemStack(Items.COAL))) helper.fail("deveria aceitar carvão");
        if (generator.accepts(new ItemStack(Items.LAVA_BUCKET))) helper.fail("não deveria aceitar balde de lava");
        generator.fuel().container().setItem(0, new ItemStack(Items.COAL));
        helper.succeedWhen(() -> {
            if (generator.releaseRate() != 8_000) helper.fail("deveria gerar 8.000 CW, gera " + generator.releaseRate());
            if (generator.energy().stored() <= 0) helper.fail("ainda sem energia no buffer");
        });
    }

    /** O lamentável só queima madeira. */
    @GameTest(maxTicks = 20)
    public void pitifulGeneratorOnlyBurnsWood(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.PITIFUL_FUEL_GENERATOR.get());
        PitifulFuelGeneratorBlockEntity generator = helper.getBlockEntity(POS, PitifulFuelGeneratorBlockEntity.class);
        if (generator.accepts(new ItemStack(Items.COAL))) helper.fail("não deveria aceitar carvão");
        if (!generator.accepts(new ItemStack(Items.OAK_PLANKS))) helper.fail("deveria aceitar tábuas");
        helper.succeed();
    }

    /** Biocombustível no tanque vira 16.000 CW. */
    @GameTest(maxTicks = 40)
    public void biofuelGeneratorBurnsBiofuel(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BIOFUEL_GENERATOR.get());
        BiofuelGeneratorBlockEntity generator = helper.getBlockEntity(POS, BiofuelGeneratorBlockEntity.class);
        generator.tank().fill(IMFluids.fluid(IMFluids.Kind.BIOFUEL), 100 * MachineTank.MB);
        helper.succeedWhen(() -> {
            if (generator.releaseRate() != 16_000) helper.fail("deveria gerar 16.000 CW");
            if (generator.tank().amountMb() >= 100) helper.fail("deveria consumir biocombustível");
        });
    }

    /** Dois tipos de item: 90 CL cada, 180 CL por operação. */
    @GameTest(maxTicks = 400)
    public void bioreactorMakesBiofuel(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BIOREACTOR.get());
        BioreactorBlockEntity reactor = helper.getBlockEntity(POS, BioreactorBlockEntity.class);
        reactor.energy().setStored(reactor.energy().capacity());
        reactor.input().container().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 4));
        reactor.input().container().setItem(1, new ItemStack(Items.CARROT, 4));
        if (reactor.input().canInsert(2, new ItemStack(Items.WHEAT_SEEDS))) helper.fail("cada tipo só pode ocupar um slot");
        if (reactor.input().canInsert(2, new ItemStack(Items.DIRT))) helper.fail("terra não é biomassa");
        helper.succeedWhen(() -> {
            if (reactor.output().amountMb() != 180) helper.fail("deveria ter 180 CL de biocombustível, tem " + reactor.output().amountMb());
            if (reactor.input().getItem(0).getCount() != 3) helper.fail("deveria consumir 1 semente");
        });
    }

    /** Carne serve para o reator de proteína. */
    @GameTest(maxTicks = 20)
    public void proteinReactorAcceptsMeat(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.PROTEIN_REACTOR.get());
        ProteinReactorBlockEntity reactor = helper.getBlockEntity(POS, ProteinReactorBlockEntity.class);
        if (!reactor.input().canInsert(0, new ItemStack(Items.BEEF))) helper.fail("deveria aceitar carne");
        if (reactor.input().canInsert(0, new ItemStack(Items.WHEAT_SEEDS))) helper.fail("sementes são do biorreator");
        helper.succeed();
    }

    /** Com energia, o fabricador de lava enche um balde (200.000 FE). */
    @GameTest(maxTicks = 60)
    public void lavaFabricatorMakesLava(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.LAVA_FABRICATOR.get());
        LavaFabricatorBlockEntity fabricator = helper.getBlockEntity(POS, LavaFabricatorBlockEntity.class);
        helper.succeedWhen(() -> {
            fabricator.energy().setStored(fabricator.energy().capacity());
            if (!fabricator.tank().has(Fluids.LAVA, 1_000 * MachineTank.MB)) helper.fail("ainda sem lava");
        });
    }
}
