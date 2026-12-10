package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;

/**
 * Espremedora: forma pela planta do livro e volta como era; sementes viram óleo vegetal no tanque; o óleo sai pela
 * direita do cano de baixo, por um cano, até um barril, e enche um balde na tela; com sinal de redstone nada anda, e o
 * comparador acompanha as entradas.
 */
public class SqueezerGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);
    private static final long BUCKET = FluidConstants.BUCKET;

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    /** A planta do livro, camada a camada. */
    private static void build(GameTestHelper helper) {
        String[][] layers = {{"SSS", "SPP", "LSS"}, {"BB.", "BB.", "L.R"}, {"FF.", "FK.", "..."}};
        for (int y = 0; y < layers.length; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 3; x++) {
                    char c = layers[y][z].charAt(x);
                    Block block = switch (c) {
                        case 'S' -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
                        case 'L' -> SWBlocks.LIGHT_ENGINEERING.get();
                        case 'R' -> SWBlocks.RS_ENGINEERING.get();
                        case 'P' -> SWBlocks.FLUID_PIPE.get();
                        case 'B' -> SWBlocks.WOODEN_BARREL.get();
                        case 'F' -> SWBlocks.STEEL_FENCE.get();
                        case 'K' -> Blocks.PISTON;
                        default -> null;
                    };
                    if (block == null) continue;
                    var state = block.defaultBlockState();
                    if (c == 'K') state = state.setValue(PistonBaseBlock.FACING, Direction.DOWN);
                    helper.setBlock(at(new BlockPos(x, y, z)), state);
                }
            }
        }
    }

    private static SqueezerBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.SQUEEZER.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 1, 1))), front(helper))) {
            helper.fail("a planta do livro deveria formar a espremedora com o martelo no barril do meio");
        }
        SqueezerBlockEntity squeezer = helper.getBlockEntity(at(SqueezerBlockEntity.MASTER), SqueezerBlockEntity.class);
        squeezer.setStoredEnergy(SqueezerBlockEntity.CAPACITY);
        return squeezer;
    }

    private static long oil(long millibuckets) {
        return millibuckets * BUCKET / 1000;
    }

    @GameTest(maxTicks = 20)
    public void squeezerFormsAndComesBackApart(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.SQUEEZER, helper.absolutePos(at(SqueezerBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(0, 1, 2))), false);
        helper.assertBlockPresent(SWBlocks.WOODEN_BARREL.get(), at(new BlockPos(1, 1, 1)));
        helper.assertBlockPresent(SWBlocks.FLUID_PIPE.get(), at(new BlockPos(2, 0, 1)));
        helper.assertBlockPresent(Blocks.PISTON, at(new BlockPos(1, 2, 1)));
        helper.assertBlockPresent(SWBlocks.RS_ENGINEERING.get(), at(new BlockPos(2, 1, 2)));
        helper.succeed();
    }

    /** Duas sementes de trigo dão 160 mB de óleo vegetal (80 cada), em 80 ticks, as duas ao mesmo tempo. */
    @GameTest(maxTicks = 140)
    public void seedsBecomePlantOil(GameTestHelper helper) {
        SqueezerBlockEntity squeezer = form(helper);
        squeezer.inventory().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 1));
        squeezer.inventory().setItem(1, new ItemStack(Items.WHEAT_SEEDS, 1));
        FluidVariant oil = FluidVariant.of(IC2Fluids.PLANT_OIL.fluid());
        helper.succeedWhen(() -> {
            helper.assertTrue(squeezer.fluidAmount() == oil(160), "o tanque deveria ter 160 mB: " + squeezer.fluidAmount() * 1000 / BUCKET);
            helper.assertTrue(squeezer.fluid().equals(oil), "o fluido deveria ser óleo vegetal: " + squeezer.fluid());
            helper.assertTrue(squeezer.inventory().getItem(0).isEmpty() && squeezer.inventory().getItem(1).isEmpty(), "as sementes deveriam ter sido gastas");
        });
    }

    /** O óleo sai pela direita do cano de baixo para um cano que desce num barril; um balde vazio na tela sai cheio. */
    @GameTest(maxTicks = 100)
    public void oilFlowsOutThroughAPipe(GameTestHelper helper) {
        SqueezerBlockEntity squeezer = form(helper);
        helper.setBlock(at(new BlockPos(3, -1, 1)), SWBlocks.WOODEN_BARREL.get());
        helper.setBlock(at(new BlockPos(3, 0, 1)), SWBlocks.FLUID_PIPE.get());
        squeezer.setFluid(IC2Fluids.PLANT_OIL.fluid(), 3 * BUCKET);
        squeezer.inventory().setItem(SqueezerBlockEntity.CONTAINER_IN, new ItemStack(Items.BUCKET));
        helper.succeedWhen(() -> {
            BarrelBlockEntity barrel = helper.getBlockEntity(at(new BlockPos(3, -1, 1)), BarrelBlockEntity.class);
            helper.assertTrue(squeezer.inventory().getItem(SqueezerBlockEntity.CONTAINER_OUT).is(IC2Fluids.PLANT_OIL.bucket().get()),
                    "o balde vazio deveria sair cheio de óleo");
            helper.assertTrue(barrel.amount() >= BUCKET, "o barril deveria ter recebido um balde pelo cano: " + barrel.amount() * 1000 / BUCKET);
            helper.assertTrue(barrel.amount() + squeezer.fluidAmount() == 2 * BUCKET, "óleo perdido ou criado no caminho");
        });
    }

    /** Com sinal na engenharia de redstone nada anda; o comparador mostra o quanto as entradas estão cheias. */
    @GameTest(maxTicks = 60)
    public void redstoneStopsTheSqueezer(GameTestHelper helper) {
        SqueezerBlockEntity squeezer = form(helper);
        helper.assertValueEqual(0, squeezer.comparator(SqueezerBlockEntity.REDSTONE), "comparador vazio");
        helper.setBlock(at(new BlockPos(2, 1, 3)), Blocks.REDSTONE_BLOCK);
        squeezer.inventory().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 32));
        helper.assertValueEqual(1, squeezer.comparator(SqueezerBlockEntity.REDSTONE), "meia pilha numa casa de oito");
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(squeezer.fluidAmount() == 0, "com sinal de redstone, nada deveria ser espremido");
            helper.assertValueEqual(32, squeezer.inventory().getItem(0).getCount(), "as sementes deveriam continuar lá");
            helper.succeed();
        });
    }
}
