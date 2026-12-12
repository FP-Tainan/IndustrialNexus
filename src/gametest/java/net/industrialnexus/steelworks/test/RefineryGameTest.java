package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.industrialnexus.steelworks.block.entity.RefineryBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Refinaria: forma pela planta do livro e volta como era; óleo vegetal e etanol com salitre viram biodiesel, 16 mB por
 * tique; sem o catalisador nada anda; os canos das pontas enchem os tanques de entrada, e a saída despeja pela frente da
 * engenharia pesada de baixo num cano; com sinal de redstone nada anda.
 */
public class RefineryGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);
    private static final long BUCKET = FluidConstants.BUCKET;

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    private static long mb(long millibuckets) {
        return millibuckets * BUCKET / 1000;
    }

    /** A planta do livro, camada a camada. */
    private static void build(GameTestHelper helper) {
        String[][] layers = {{"SSLSS", "PPPPP", "SSHSS"}, {"MMLMM", "MM.MM", "..H.R"}, {"MM.MM", "MM.MM", "....."}};
        for (int y = 0; y < layers.length; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 5; x++) {
                    Block block = switch (layers[y][z].charAt(x)) {
                        case 'S' -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
                        case 'L' -> SWBlocks.LIGHT_ENGINEERING.get();
                        case 'H' -> SWBlocks.HEAVY_ENGINEERING.get();
                        case 'R' -> SWBlocks.RS_ENGINEERING.get();
                        case 'P' -> SWBlocks.FLUID_PIPE.get();
                        case 'M' -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
                        default -> null;
                    };
                    if (block != null) helper.setBlock(at(new BlockPos(x, y, z)), block);
                }
            }
        }
    }

    private static RefineryBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.REFINERY.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(2, 1, 2))), front(helper))) {
            helper.fail("a planta do livro deveria formar a refinaria com o martelo na engenharia pesada de cima");
        }
        RefineryBlockEntity refinery = helper.getBlockEntity(at(RefineryBlockEntity.MASTER), RefineryBlockEntity.class);
        refinery.setStoredEnergy(RefineryBlockEntity.CAPACITY);
        return refinery;
    }

    @GameTest(maxTicks = 20)
    public void refineryFormsAndComesBackApart(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.REFINERY, helper.absolutePos(at(RefineryBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(4, 1, 2))), false);
        helper.assertBlockPresent(SWBlocks.HEAVY_ENGINEERING.get(), at(new BlockPos(2, 1, 2)));
        helper.assertBlockPresent(SWBlocks.SHEETMETAL.get("sheetmetal_iron").get(), at(new BlockPos(4, 2, 1)));
        helper.assertBlockPresent(SWBlocks.FLUID_PIPE.get(), at(new BlockPos(0, 0, 1)));
        helper.assertBlockPresent(SWBlocks.LIGHT_ENGINEERING.get(), at(new BlockPos(2, 0, 0)));
        helper.succeed();
    }

    /** 100 mB de cada lado dão doze receitas de 8 + 8: 192 mB de biodiesel, sobrando 4 mB em cada tanque. */
    @GameTest(maxTicks = 60)
    public void oilAndEthanolBecomeBiodiesel(GameTestHelper helper) {
        RefineryBlockEntity refinery = form(helper);
        refinery.setFluid(0, IC2Fluids.PLANT_OIL.fluid(), mb(100));
        refinery.setFluid(1, IC2Fluids.ETHANOL.fluid(), mb(100));
        refinery.inventory().setItem(RefineryBlockEntity.CATALYST, new ItemStack(SWItems.DUST_SALTPETER.get()));
        FluidVariant biodiesel = FluidVariant.of(IC2Fluids.BIODIESEL.fluid());
        helper.succeedWhen(() -> {
            helper.assertTrue(refinery.fluid(2).equals(biodiesel), "a saída deveria ser biodiesel: " + refinery.fluid(2));
            helper.assertTrue(refinery.fluidAmount(2) == mb(192), "a saída deveria ter 192 mB: " + refinery.fluidAmount(2) * 1000 / BUCKET);
            helper.assertTrue(refinery.fluidAmount(0) == mb(4) && refinery.fluidAmount(1) == mb(4), "deveriam sobrar 4 mB de cada lado");
            helper.assertValueEqual(1, refinery.inventory().getItem(RefineryBlockEntity.CATALYST).getCount(), "o salitre não se gasta");
        });
    }

    /**
     * Fatia 8w: 95 CL de biodiesel e 5 CL de poção de força (de qualquer frasco) dão 100 CL de biodiesel de alto cetano;
     * com outra poção, nada. Ele queima 275 tiques por balde no gerador a diesel.
     */
    @GameTest(maxTicks = 60)
    public void biodieselAndStrengthBecomeHighCetane(GameTestHelper helper) {
        RefineryBlockEntity refinery = form(helper);
        refinery.setFluid(0, IC2Fluids.BIODIESEL.fluid(), mb(100));
        refinery.setFluid(1, net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.STRENGTH), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH), mb(10));
        FluidVariant biodiesel = FluidVariant.of(IC2Fluids.BIODIESEL.fluid());
        FluidVariant strong = FluidVariant.of(IC2Fluids.HIGH_POWER_BIODIESEL.fluid());
        helper.assertTrue(net.industrialnexus.steelworks.recipe.SWRecipes.refinery(biodiesel, net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR), ItemStack.EMPTY) == null,
                "a poção de rapidez não serve");
        var fuel = net.industrialnexus.steelworks.recipe.SWRecipes.generatorFuel(IC2Fluids.HIGH_POWER_BIODIESEL.fluid());
        helper.assertTrue(fuel != null && fuel.burnTime() == 275, "combustível do gerador a diesel: " + fuel);
        helper.succeedWhen(() -> {
            helper.assertTrue(refinery.fluid(2).equals(strong), "a saída deveria ser biodiesel de alto cetano: " + refinery.fluid(2));
            helper.assertTrue(refinery.fluidAmount(2) == mb(100), "a saída deveria ter 100 CL: " + refinery.fluidAmount(2) * 1000 / BUCKET);
            helper.assertTrue(refinery.fluidAmount(0) == mb(5) && refinery.fluidAmount(1) == mb(5), "deveriam sobrar 5 CL de cada lado");
        });
    }

    /** Sem o salitre na tela, nada de biodiesel. */
    @GameTest(maxTicks = 40)
    public void noCatalystNoBiodiesel(GameTestHelper helper) {
        RefineryBlockEntity refinery = form(helper);
        refinery.setFluid(0, IC2Fluids.ETHANOL.fluid(), mb(100));
        refinery.setFluid(1, IC2Fluids.PLANT_OIL.fluid(), mb(100));
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(0L, refinery.fluidAmount(2), "sem catalisador a saída deveria ficar vazia");
            helper.assertValueEqual(mb(100), refinery.fluidAmount(0), "sem catalisador o etanol deveria ficar");
            helper.succeed();
        });
    }

    /**
     * O cano da ponta esquerda, por fora, põe no primeiro tanque que aceitar; um segundo fluido vai para o outro. A saída
     * despeja pela frente da engenharia pesada de baixo num cano que desce num barril.
     */
    @GameTest(maxTicks = 60)
    public void pipesFillTheInputsAndTheOutputDrains(GameTestHelper helper) {
        RefineryBlockEntity refinery = form(helper);
        Direction outside = front(helper).getClockWise();
        Storage<FluidVariant> inlet = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(RefineryBlockEntity.LEFT_INPUT)), outside);
        helper.assertTrue(inlet != null, "o cano da ponta esquerda deveria aceitar fluido por fora");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(BUCKET, inlet.insert(FluidVariant.of(IC2Fluids.ETHANOL.fluid()), BUCKET, transaction), "um balde de etanol");
            helper.assertValueEqual(BUCKET, inlet.insert(FluidVariant.of(IC2Fluids.PLANT_OIL.fluid()), BUCKET, transaction), "um balde de óleo");
            transaction.commit();
        }
        helper.assertTrue(refinery.fluid(0).getFluid() == IC2Fluids.ETHANOL.fluid(), "o etanol deveria ir para o tanque da esquerda");
        helper.assertTrue(refinery.fluid(1).getFluid() == IC2Fluids.PLANT_OIL.fluid(), "o óleo deveria ir para o tanque da direita");
        helper.assertTrue(FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 0, 1))), front(helper)) == null,
                "os canos do meio não deveriam aceitar nada");
        helper.setBlock(at(new BlockPos(2, -1, 3)), SWBlocks.WOODEN_BARREL.get());
        helper.setBlock(at(RefineryBlockEntity.OUTPUT_TARGET), SWBlocks.FLUID_PIPE.get());
        refinery.setFluid(2, IC2Fluids.BIODIESEL.fluid(), 2 * BUCKET);
        helper.succeedWhen(() -> {
            BarrelBlockEntity barrel = helper.getBlockEntity(at(new BlockPos(2, -1, 3)), BarrelBlockEntity.class);
            helper.assertTrue(barrel.amount() >= BUCKET, "o barril deveria ter recebido biodiesel: " + barrel.amount() * 1000 / BUCKET);
            helper.assertTrue(barrel.amount() + refinery.fluidAmount(2) == 2 * BUCKET, "biodiesel perdido ou criado no caminho");
        });
    }

    /** Com sinal na engenharia de redstone nada anda. */
    @GameTest(maxTicks = 40)
    public void redstoneStopsTheRefinery(GameTestHelper helper) {
        RefineryBlockEntity refinery = form(helper);
        helper.setBlock(at(new BlockPos(4, 1, 3)), Blocks.REDSTONE_BLOCK);
        refinery.setFluid(0, IC2Fluids.PLANT_OIL.fluid(), mb(100));
        refinery.setFluid(1, IC2Fluids.ETHANOL.fluid(), mb(100));
        refinery.inventory().setItem(RefineryBlockEntity.CATALYST, new ItemStack(SWItems.DUST_SALTPETER.get()));
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(0L, refinery.fluidAmount(2), "com sinal de redstone nada deveria sair");
            helper.succeed();
        });
    }
}
