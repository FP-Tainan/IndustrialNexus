package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.conveyor.ConveyorBlock;
import net.industrialnexus.machines.conveyor.ConveyorSides;
import net.industrialnexus.machines.registry.IMBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A esteira que recebe só de um lado vira curva, igual ao trilho, e leva o item pela volta. */
public class ConveyorCurveGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static BlockState conveyor(Direction facing) {
        return IMBlocks.CONVEYOR.get().defaultBlockState().setValue(ConveyorBlock.FACING, facing);
    }

    /** Esteira virada para o norte recebendo da esquerda (oeste): curva para a esquerda. */
    @GameTest(maxTicks = 40)
    public void sideFeedMakesCurve(GameTestHelper helper) {
        helper.setBlock(POS, conveyor(Direction.NORTH));
        helper.setBlock(POS.west(), conveyor(Direction.EAST));
        helper.succeedWhen(() -> {
            ConveyorSides sides = helper.getBlockState(POS).getValue(ConveyorBlock.SIDES);
            if (sides != ConveyorSides.CURVE_LEFT) helper.fail("deveria ser curva pela esquerda, está " + sides);
        });
    }

    /** Com esteira empurrando por trás também, ela segue reta e só abre o trilho do lado. */
    @GameTest(maxTicks = 40)
    public void backFeedKeepsItStraight(GameTestHelper helper) {
        helper.setBlock(POS, conveyor(Direction.NORTH));
        helper.setBlock(POS.west(), conveyor(Direction.EAST));
        helper.setBlock(POS.south(), conveyor(Direction.NORTH));
        helper.succeedWhen(() -> {
            ConveyorSides sides = helper.getBlockState(POS).getValue(ConveyorBlock.SIDES);
            if (sides != ConveyorSides.LEFT) helper.fail("com empurrão de trás deveria ficar reta, está " + sides);
        });
    }

    /** O item entra pelo oeste andando para leste e sai da curva indo para o norte. */
    @GameTest(maxTicks = 120)
    public void itemTurnsTheCorner(GameTestHelper helper) {
        helper.setBlock(POS, conveyor(Direction.NORTH));
        helper.setBlock(POS.west(), conveyor(Direction.EAST));
        Vec3 start = helper.absoluteVec(new Vec3(0.5, 1.1, 1.5));
        ItemEntity item = new ItemEntity(helper.getLevel(), start.x, start.y, start.z, new ItemStack(Items.DIRT));
        item.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(item);
        double corner = helper.absoluteVec(new Vec3(1.5, 1.1, 1.5)).z;
        helper.succeedWhen(() -> {
            if (item.getX() < start.x) helper.fail("o item voltou para trás em vez de entrar na curva");
            if (item.getZ() > corner - 0.6) helper.fail("o item ainda não saiu da curva para o norte");
        });
    }
}
