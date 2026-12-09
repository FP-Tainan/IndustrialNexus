package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.conveyor.ConveyorBlock;
import net.industrialnexus.machines.conveyor.ConveyorType;
import net.industrialnexus.machines.registry.IMBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/** A esteira vira rampa sozinha quando aparece outra esteira um bloco acima, como um trilho. */
public class ConveyorRampGameTest {
    private static final BlockPos LOWER = new BlockPos(1, 1, 2);

    /** Esteira acima e à frente: a de baixo vira subida; tirando a de cima, ela volta a ser plana. */
    @GameTest(maxTicks = 80)
    public void rampFormsAndUndoesItself(GameTestHelper helper) {
        helper.setBlock(LOWER, IMBlocks.CONVEYOR.get());
        helper.setBlock(LOWER.north().above(), IMBlocks.CONVEYOR.get());
        helper.succeedWhen(() -> {
            ConveyorType type = helper.getBlockState(LOWER).getValue(ConveyorBlock.TYPE);
            if (type != ConveyorType.UP) helper.fail("a esteira de baixo deveria virar subida, está " + type);
        });
    }

    /** Esteira acima e atrás: a de baixo vira descida. */
    @GameTest(maxTicks = 80)
    public void rampGoesDown(GameTestHelper helper) {
        helper.setBlock(LOWER, IMBlocks.CONVEYOR.get());
        helper.setBlock(LOWER.south().above(), IMBlocks.CONVEYOR.get());
        helper.succeedWhen(() -> {
            ConveyorType type = helper.getBlockState(LOWER).getValue(ConveyorBlock.TYPE);
            if (type != ConveyorType.DOWN) helper.fail("a esteira de baixo deveria virar descida, está " + type);
        });
    }
}
