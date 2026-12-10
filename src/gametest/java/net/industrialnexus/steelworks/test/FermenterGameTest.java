package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.industrialnexus.steelworks.block.entity.FermenterBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/**
 * Fermentador de etanol: forma pela planta do livro e volta como era; maçãs viram etanol; a garrafa de mel devolve a
 * garrafa de vidro, que vai para o baú no vão à direita das cubas; com sinal de redstone nada anda e nem o tanque
 * despeja pelo cano (o que a espremedora faz).
 */
public class FermenterGameTest {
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
        String[][] layers = {{"SSS", "SPP", "LSS"}, {"CC.", "CC.", "L.R"}, {"MM.", "MM.", "..."}};
        for (int y = 0; y < layers.length; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 3; x++) {
                    Block block = switch (layers[y][z].charAt(x)) {
                        case 'S' -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
                        case 'L' -> SWBlocks.LIGHT_ENGINEERING.get();
                        case 'R' -> SWBlocks.RS_ENGINEERING.get();
                        case 'P' -> SWBlocks.FLUID_PIPE.get();
                        case 'C' -> Blocks.CAULDRON;
                        case 'M' -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
                        default -> null;
                    };
                    if (block != null) helper.setBlock(at(new BlockPos(x, y, z)), block);
                }
            }
        }
    }

    private static FermenterBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.FERMENTER.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 1, 1))), front(helper))) {
            helper.fail("a planta do livro deveria formar o fermentador com o martelo no caldeirão do meio");
        }
        FermenterBlockEntity fermenter = helper.getBlockEntity(at(FermenterBlockEntity.MASTER), FermenterBlockEntity.class);
        fermenter.setStoredEnergy(FermenterBlockEntity.CAPACITY);
        return fermenter;
    }

    @GameTest(maxTicks = 20)
    public void fermenterFormsAndComesBackApart(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.FERMENTER, helper.absolutePos(at(FermenterBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(0, 1, 2))), false);
        helper.assertBlockPresent(Blocks.CAULDRON, at(new BlockPos(1, 1, 1)));
        helper.assertBlockPresent(SWBlocks.SHEETMETAL.get("sheetmetal_iron").get(), at(new BlockPos(1, 2, 1)));
        helper.assertBlockPresent(SWBlocks.FLUID_PIPE.get(), at(new BlockPos(2, 0, 1)));
        helper.assertBlockPresent(SWBlocks.RS_ENGINEERING.get(), at(new BlockPos(2, 1, 2)));
        helper.succeed();
    }

    /** Duas maçãs dão 160 mB de etanol (80 cada), em 80 ticks, as duas ao mesmo tempo. */
    @GameTest(maxTicks = 140)
    public void applesBecomeEthanol(GameTestHelper helper) {
        FermenterBlockEntity fermenter = form(helper);
        fermenter.inventory().setItem(0, new ItemStack(Items.APPLE, 2));
        FluidVariant ethanol = FluidVariant.of(IC2Fluids.ETHANOL.fluid());
        helper.succeedWhen(() -> {
            helper.assertTrue(fermenter.fluidAmount() == 160 * BUCKET / 1000, "o tanque deveria ter 160 mB: " + fermenter.fluidAmount() * 1000 / BUCKET);
            helper.assertTrue(fermenter.fluid().equals(ethanol), "o fluido deveria ser etanol: " + fermenter.fluid());
            helper.assertTrue(fermenter.inventory().getItem(0).isEmpty(), "as maçãs deveriam ter sido gastas");
        });
    }

    /** A garrafa de mel dá 250 mB e devolve a garrafa de vidro, que vai para o baú no vão à direita das cubas. */
    @GameTest(maxTicks = 140)
    public void honeyGivesTheBottleBack(GameTestHelper helper) {
        FermenterBlockEntity fermenter = form(helper);
        helper.setBlock(at(FermenterBlockEntity.ITEM_TARGET), Blocks.CHEST);
        fermenter.inventory().setItem(3, new ItemStack(Items.HONEY_BOTTLE));
        helper.succeedWhen(() -> {
            ChestBlockEntity chest = helper.getBlockEntity(at(FermenterBlockEntity.ITEM_TARGET), ChestBlockEntity.class);
            helper.assertTrue(chest.getItem(0).is(Items.GLASS_BOTTLE), "a garrafa de vidro deveria ter ido para o baú: " + chest.getItem(0));
            helper.assertTrue(fermenter.fluidAmount() == 250 * BUCKET / 1000, "o tanque deveria ter 250 mB: " + fermenter.fluidAmount() * 1000 / BUCKET);
            helper.assertTrue(fermenter.inventory().getItem(FermenterBlockEntity.OUTPUT_SLOT).isEmpty(), "a casa de saída deveria ter esvaziado");
        });
    }

    /** Com sinal na engenharia de redstone nada fermenta e o tanque não despeja no cano ao lado. */
    @GameTest(maxTicks = 60)
    public void redstoneStopsEverything(GameTestHelper helper) {
        FermenterBlockEntity fermenter = form(helper);
        helper.setBlock(at(new BlockPos(2, 1, 3)), Blocks.REDSTONE_BLOCK);
        helper.setBlock(at(new BlockPos(3, -1, 1)), SWBlocks.WOODEN_BARREL.get());
        helper.setBlock(at(new BlockPos(3, 0, 1)), SWBlocks.FLUID_PIPE.get());
        fermenter.setFluid(IC2Fluids.ETHANOL.fluid(), 2 * BUCKET);
        fermenter.inventory().setItem(0, new ItemStack(Items.APPLE, 16));
        helper.runAfterDelay(40, () -> {
            BarrelBlockEntity barrel = helper.getBlockEntity(at(new BlockPos(3, -1, 1)), BarrelBlockEntity.class);
            helper.assertValueEqual(0L, barrel.amount(), "com sinal de redstone o tanque não deveria despejar");
            helper.assertValueEqual(2 * BUCKET, fermenter.fluidAmount(), "com sinal de redstone nada deveria fermentar");
            helper.assertValueEqual(16, fermenter.inventory().getItem(0).getCount(), "as maçãs deveriam continuar lá");
            helper.succeed();
        });
    }
}
