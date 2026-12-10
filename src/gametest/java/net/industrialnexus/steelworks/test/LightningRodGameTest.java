package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.entity.CapacitorBlockEntity;
import net.industrialnexus.steelworks.block.entity.LightningRodBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Para-raios: forma pela planta do livro e volta inteiro ao desmontar; a torre de cercas de aço conta a altura e a rede
 * do topo, e qualquer bloco acima dela a desfaz; o raio enche o para-raios, que passa a energia ao capacitor encostado
 * no meio de um lado.
 */
public class LightningRodGameTest {
    private static final BlockPos ORIGIN = new BlockPos(2, 1, 2);
    /** A tampa da arena, que fica acima da torre e a invalidaria. */
    private static final int LID = 8;

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    private static void build(GameTestHelper helper) {
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                boolean center = x == 1 && z == 1, side = (x + z) % 2 == 1;
                Block bottom = center ? SWBlocks.COIL_HV.get() : side ? SWBlocks.CAPACITOR_HV.get() : SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
                Block middle = center ? SWBlocks.COIL_HV.get() : side ? SWBlocks.LIGHT_ENGINEERING.get() : SWBlocks.TREATED_FENCE.get();
                Block top = center ? SWBlocks.COIL_HV.get() : SWBlocks.COIL_LV.get();
                helper.setBlock(at(new BlockPos(x, 0, z)), bottom);
                helper.setBlock(at(new BlockPos(x, 1, z)), middle);
                helper.setBlock(at(new BlockPos(x, 2, z)), top);
            }
        }
    }

    private static LightningRodBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.LIGHTNING_ROD.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 1, 2))), front(helper))) {
            helper.fail("a planta do livro deveria formar o para-raios com o martelo na engenharia leve da frente");
        }
        return helper.getBlockEntity(at(LightningRodBlockEntity.MASTER), LightningRodBlockEntity.class);
    }

    /** Cercas de aço da casa 3 para cima, em cima da bobina do meio, e a tampa da arena aberta sobre elas. */
    private static void tower(GameTestHelper helper, int height) {
        for (int y = 0; y < height; y++) helper.setBlock(at(new BlockPos(1, 3 + y, 1)), SWBlocks.STEEL_FENCE.get());
        helper.setBlock(new BlockPos(ORIGIN.getX() + 1, LID, ORIGIN.getZ() + 1), Blocks.AIR);
    }

    @GameTest(maxTicks = 20)
    public void rodFormsAndComesBackApart(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.LIGHTNING_ROD, helper.absolutePos(at(LightningRodBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(1, 2, 1))), false);
        helper.assertBlockPresent(SWBlocks.CAPACITOR_HV.get(), at(new BlockPos(1, 0, 0)));
        helper.assertBlockPresent(SWBlocks.TREATED_FENCE.get(), at(new BlockPos(0, 1, 0)));
        helper.assertBlockPresent(SWBlocks.COIL_LV.get(), at(new BlockPos(2, 2, 2)));
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void theTowerCountsHeightAndTheNetOnTop(GameTestHelper helper) {
        LightningRodBlockEntity rod = form(helper);
        tower(helper, 3);
        // dois braços na cerca de cima: a rede tem a cerca do topo e os dois braços
        helper.setBlock(at(new BlockPos(0, 5, 1)), SWBlocks.STEEL_FENCE.get());
        helper.setBlock(at(new BlockPos(2, 5, 1)), SWBlocks.STEEL_FENCE.get());
        LightningRodBlockEntity.FenceNet net = LightningRodBlockEntity.fenceNet(helper.getLevel(), rod.getBlockPos());
        helper.assertTrue(net.valid(), "a torre aberta para o céu devia valer");
        helper.assertValueEqual(3, net.height(), "altura da torre");
        helper.assertValueEqual(3, net.fences().size(), "cercas da rede no topo");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void anythingAboveTheTowerSpoilsIt(GameTestHelper helper) {
        LightningRodBlockEntity rod = form(helper);
        tower(helper, 2);
        helper.setBlock(at(new BlockPos(1, 6, 1)), Blocks.STONE);
        helper.assertFalse(LightningRodBlockEntity.fenceNet(helper.getLevel(), rod.getBlockPos()).valid(),
                "um bloco acima da torre devia desfazer a rede");
        helper.setBlock(at(new BlockPos(1, 6, 1)), Blocks.AIR);
        helper.assertTrue(LightningRodBlockEntity.fenceNet(helper.getLevel(), rod.getBlockPos()).valid(), "sem o bloco, a rede volta");
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void lightningFillsTheCapacitorAlongside(GameTestHelper helper) {
        LightningRodBlockEntity rod = form(helper);
        // um capacitor de alta tensão encostado no meio do lado de trás, recebendo por esse lado
        Direction toward = front(helper);
        BlockPos outside = at(new BlockPos(1, 1, -1));
        helper.setBlock(outside, SWBlocks.CAPACITOR_HV.get().defaultBlockState().setValue(CapacitorBlock.SIDES.get(toward), CapacitorBlock.SideConfig.INPUT));
        CapacitorBlockEntity capacitor = helper.getBlockEntity(outside, CapacitorBlockEntity.class);
        rod.strike(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 3, 1))));
        helper.assertValueEqual(LightningRodBlockEntity.STRIKE, rod.storedEnergy(), "energia de um raio");
        helper.succeedWhen(() -> {
            helper.assertTrue(capacitor.storedEnergy() > 0, "o capacitor encostado devia receber a energia do raio");
            helper.assertTrue(rod.storedEnergy() < LightningRodBlockEntity.STRIKE, "o para-raios devia ter entregue parte do raio");
        });
    }
}
