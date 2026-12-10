package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/**
 * Gerador a diesel: forma pela planta do livro e volta como era; com alguém puxando a energia de cima dos geradores
 * queima biodiesel, 40 mB a cada 10 tiques; sem ninguém puxando não gasta nada; com sinal de redstone não oferece
 * energia; os canos das pontas de trás só aceitam combustível.
 */
public class DieselGeneratorGameTest {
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

    /** A planta do livro, camada a camada: fileiras em z, letras em x. */
    private static void build(GameTestHelper helper) {
        String[][] layers = {{"AAA", "SPS", "SPS", "SPS", "PGP"}, {"AAA", "HHH", "HHR", "HHH", "GGG"}, {"AAA", ".H.", "HHH", ".H.", "..."}};
        for (int y = 0; y < layers.length; y++) {
            for (int z = 0; z < 5; z++) {
                for (int x = 0; x < 3; x++) {
                    Block block = switch (layers[y][z].charAt(x)) {
                        case 'S' -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
                        case 'A' -> SWBlocks.RADIATOR_BLOCK.get();
                        case 'G' -> SWBlocks.GENERATOR_BLOCK.get();
                        case 'H' -> SWBlocks.HEAVY_ENGINEERING.get();
                        case 'R' -> SWBlocks.RS_ENGINEERING.get();
                        case 'P' -> SWBlocks.FLUID_PIPE.get();
                        default -> null;
                    };
                    if (block != null) helper.setBlock(at(new BlockPos(x, y, z)), block);
                }
            }
        }
    }

    private static DieselGeneratorBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.DIESEL_GENERATOR.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 1, 4))), front(helper))) {
            helper.fail("a planta do livro deveria formar o gerador a diesel com o martelo no gerador de cima do meio");
        }
        return helper.getBlockEntity(at(DieselGeneratorBlockEntity.MASTER), DieselGeneratorBlockEntity.class);
    }

    /** A fonte de energia vista de cima do gerador de cima, na casa {@code x}. */
    private static EnergySource output(GameTestHelper helper, int x) {
        BlockPos pos = helper.absolutePos(at(new BlockPos(x, DieselGeneratorBlockEntity.OUTPUT_Y, DieselGeneratorBlockEntity.OUTPUT_Z)));
        if (!(CraftEnergyApi.NODE.find(helper.getLevel(), pos, Direction.UP) instanceof EnergySource source)) {
            throw helper.assertionException("o gerador de cima deveria dar energia por cima");
        }
        return source;
    }

    @GameTest(maxTicks = 20)
    public void dieselGeneratorFormsAndComesBackApart(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.DIESEL_GENERATOR, helper.absolutePos(at(DieselGeneratorBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(DieselGeneratorBlockEntity.REDSTONE)), false);
        helper.assertBlockPresent(SWBlocks.HEAVY_ENGINEERING.get(), at(new BlockPos(1, 1, 2)));
        helper.assertBlockPresent(SWBlocks.RADIATOR_BLOCK.get(), at(new BlockPos(0, 2, 0)));
        helper.assertBlockPresent(SWBlocks.GENERATOR_BLOCK.get(), at(new BlockPos(1, 1, 4)));
        helper.assertBlockPresent(SWBlocks.FLUID_PIPE.get(), at(new BlockPos(2, 0, 4)));
        helper.succeed();
    }

    /** Puxando a energia toda a cada tique, o biodiesel desce 40 mB a cada 10 tiques e o gerador trabalha. */
    @GameTest(maxTicks = 60)
    public void drawnGeneratorBurnsBiodiesel(GameTestHelper helper) {
        DieselGeneratorBlockEntity generator = form(helper);
        generator.setFluid(IC2Fluids.BIODIESEL.fluid(), BUCKET);
        EnergySource source = output(helper, 0);
        helper.assertValueEqual(DieselGeneratorBlockEntity.OUTPUT, source.availablePower(), "deveria oferecer 4.096 FE por tique");
        helper.assertTrue(output(helper, 2) != null, "os três geradores de cima dão energia");
        helper.onEachTick(() -> source.drawPower(source.availablePower()));
        helper.succeedWhen(() -> {
            helper.assertTrue(generator.fluidAmount() <= BUCKET - mb(120), "deveria ter queimado biodiesel: "
                    + generator.fluidAmount() * 1000 / BUCKET + " mB");
            helper.assertTrue((BUCKET - generator.fluidAmount()) % mb(40) == 0, "a queima vai de 40 em 40 mB");
            helper.assertTrue(generator.working(), "queimando, o gerador deveria trabalhar");
        });
    }

    /** Sem ninguém puxando, o gerador oferece a energia mas não gasta combustível. */
    @GameTest(maxTicks = 40)
    public void idleGeneratorBurnsNothing(GameTestHelper helper) {
        DieselGeneratorBlockEntity generator = form(helper);
        generator.setFluid(IC2Fluids.BIODIESEL.fluid(), BUCKET);
        helper.runAfterDelay(30, () -> {
            helper.assertValueEqual(BUCKET, generator.fluidAmount(), "parado, não deveria gastar biodiesel");
            helper.assertFalse(generator.working(), "parado, não deveria trabalhar");
            helper.assertValueEqual(DieselGeneratorBlockEntity.OUTPUT, output(helper, 1).availablePower(), "a energia fica oferecida");
            helper.succeed();
        });
    }

    /** Com sinal na engenharia de redstone, não oferece nada e não queima. */
    @GameTest(maxTicks = 40)
    public void redstoneStopsTheGenerator(GameTestHelper helper) {
        DieselGeneratorBlockEntity generator = form(helper);
        helper.setBlock(at(new BlockPos(3, 1, 2)), Blocks.REDSTONE_BLOCK);
        generator.setFluid(IC2Fluids.BIODIESEL.fluid(), BUCKET);
        EnergySource source = output(helper, 1);
        helper.onEachTick(() -> source.drawPower(source.availablePower()));
        helper.runAfterDelay(30, () -> {
            helper.assertValueEqual(0L, source.availablePower(), "com sinal de redstone não deveria oferecer energia");
            helper.assertValueEqual(BUCKET, generator.fluidAmount(), "com sinal de redstone não deveria queimar");
            helper.succeed();
        });
    }

    /** Os canos das pontas de trás aceitam biodiesel e creosoto por fora, mas não água; os do meio não aceitam nada. */
    @GameTest(maxTicks = 20)
    public void pipesTakeOnlyFuel(GameTestHelper helper) {
        DieselGeneratorBlockEntity generator = form(helper);
        Storage<FluidVariant> left = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(DieselGeneratorBlockEntity.LEFT_INPUT)),
                front(helper).getClockWise());
        Storage<FluidVariant> right = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(DieselGeneratorBlockEntity.RIGHT_INPUT)),
                front(helper).getCounterClockWise());
        helper.assertTrue(left != null && right != null, "os canos das pontas de trás deveriam aceitar fluido por fora");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(0L, left.insert(FluidVariant.of(Fluids.WATER), BUCKET, transaction), "água não é combustível");
            helper.assertValueEqual(BUCKET, left.insert(FluidVariant.of(IC2Fluids.BIODIESEL.fluid()), BUCKET, transaction), "um balde de biodiesel");
            helper.assertValueEqual(BUCKET, right.insert(FluidVariant.of(IC2Fluids.BIODIESEL.fluid()), BUCKET, transaction), "outro pelo outro lado");
            transaction.commit();
        }
        helper.assertValueEqual(2 * BUCKET, generator.fluidAmount(), "os dois baldes no mesmo tanque");
        helper.assertTrue(FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 0, 2))), front(helper).getClockWise()) == null,
                "o cano do meio não deveria aceitar nada");
        generator.setFluid(Fluids.EMPTY, 0);
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(BUCKET, right.insert(FluidVariant.of(IC2Fluids.CREOSOTE.fluid()), BUCKET, transaction), "creosoto também queima");
            transaction.commit();
        }
        helper.succeed();
    }
}
