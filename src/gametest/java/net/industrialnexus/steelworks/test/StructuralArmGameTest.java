package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.StructuralArmBlock;
import net.industrialnexus.steelworks.block.entity.StructuralArmBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Fatia 7bh do Steelworks: os braços estruturais postos em fila viram uma rampa só (cada um com o comprimento da rampa
 * e o seu lugar nela), tirar o do meio parte a rampa em duas, aço e alumínio não se juntam, nem chão com teto, a
 * forma sobe com o lugar na rampa, e ao pôr o lado é o do olhar e o teto vem do clique.
 */
public class StructuralArmGameTest {
    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 6; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    /** A direção absoluta de um passo relativo (a arena pode estar girada). */
    private static Direction absolute(GameTestHelper helper, BlockPos from, BlockPos to) {
        BlockPos d = helper.absolutePos(to).subtract(helper.absolutePos(from));
        return Direction.getNearest(d.getX(), d.getY(), d.getZ(), Direction.NORTH);
    }

    /** Um braço em {@code pos} subindo para o norte relativo. */
    private static void arm(GameTestHelper helper, Block block, BlockPos pos, boolean ceiling) {
        Direction up = absolute(helper, pos, pos.north());
        helper.setBlock(pos, block.defaultBlockState().setValue(StructuralArmBlock.FACING, up).setValue(StructuralArmBlock.CEILING, ceiling));
    }

    private static StructuralArmBlockEntity at(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, StructuralArmBlockEntity.class);
    }

    private static void assertRamp(GameTestHelper helper, BlockPos pos, int length, int position) {
        StructuralArmBlockEntity arm = at(helper, pos);
        helper.assertTrue(arm.length() == length && arm.position() == position,
                "em " + pos + " deveria ser " + position + " de " + length + ": " + arm.position() + " de " + arm.length());
    }

    /** Três em fila, postos do pé para o topo: uma rampa de 3. */
    @GameTest(maxTicks = 20)
    public void armsInARowBecomeOneRamp(GameTestHelper helper) {
        floor(helper);
        BlockPos a = new BlockPos(2, 2, 4), b = a.north(), c = b.north();
        for (BlockPos pos : new BlockPos[]{a, b, c}) arm(helper, SWBlocks.STEEL_SLOPE.get(), pos, false);
        assertRamp(helper, a, 3, 0);
        assertRamp(helper, b, 3, 1);
        assertRamp(helper, c, 3, 2);
        helper.succeed();
    }

    /** Posto por último o do meio, junta as duas pontas numa rampa de 3. */
    @GameTest(maxTicks = 20)
    public void theMiddleOneJoinsBothEnds(GameTestHelper helper) {
        floor(helper);
        BlockPos a = new BlockPos(2, 2, 4), b = a.north(), c = b.north();
        arm(helper, SWBlocks.STEEL_SLOPE.get(), a, false);
        arm(helper, SWBlocks.STEEL_SLOPE.get(), c, false);
        assertRamp(helper, a, 1, 0);
        assertRamp(helper, c, 1, 0);
        arm(helper, SWBlocks.STEEL_SLOPE.get(), b, false);
        assertRamp(helper, a, 3, 0);
        assertRamp(helper, b, 3, 1);
        assertRamp(helper, c, 3, 2);
        helper.succeed();
    }

    /** Tirando o do meio de uma rampa de 4, ficam uma de 1 no pé e uma de 2 no topo. */
    @GameTest(maxTicks = 20)
    public void removingOneSplitsTheRamp(GameTestHelper helper) {
        floor(helper);
        BlockPos a = new BlockPos(2, 2, 5), b = a.north(), c = b.north(), d = c.north();
        for (BlockPos pos : new BlockPos[]{a, b, c, d}) arm(helper, SWBlocks.STEEL_SLOPE.get(), pos, false);
        assertRamp(helper, d, 4, 3);
        helper.setBlock(b, Blocks.AIR);
        assertRamp(helper, a, 1, 0);
        assertRamp(helper, c, 2, 0);
        assertRamp(helper, d, 2, 1);
        helper.succeed();
    }

    /** Aço com alumínio, e chão com teto, ficam cada um na sua rampa. */
    @GameTest(maxTicks = 20)
    public void differentArmsDoNotJoin(GameTestHelper helper) {
        floor(helper);
        BlockPos a = new BlockPos(1, 2, 4), b = a.north();
        arm(helper, SWBlocks.STEEL_SLOPE.get(), a, false);
        arm(helper, SWBlocks.ALUMINUM_SLOPE.get(), b, false);
        assertRamp(helper, a, 1, 0);
        assertRamp(helper, b, 1, 0);
        BlockPos c = new BlockPos(3, 2, 4), d = c.north();
        arm(helper, SWBlocks.STEEL_SLOPE.get(), c, false);
        arm(helper, SWBlocks.STEEL_SLOPE.get(), d, true);
        assertRamp(helper, c, 1, 0);
        assertRamp(helper, d, 1, 0);
        helper.succeed();
    }

    /** A forma: numa rampa de 2, o pé vai até meia altura e o topo até em cima; no teto, desce. */
    @GameTest(maxTicks = 20)
    public void theShapeClimbsWithTheRamp(GameTestHelper helper) {
        floor(helper);
        BlockPos a = new BlockPos(2, 2, 4), b = a.north();
        arm(helper, SWBlocks.STEEL_SLOPE.get(), a, false);
        arm(helper, SWBlocks.STEEL_SLOPE.get(), b, false);
        var level = helper.getLevel();
        double footTop = helper.getBlockState(a).getShape(level, helper.absolutePos(a), CollisionContext.empty()).max(Direction.Axis.Y);
        double headTop = helper.getBlockState(b).getShape(level, helper.absolutePos(b), CollisionContext.empty()).max(Direction.Axis.Y);
        helper.assertValueEqual(0.5, footTop, "o pé até meia altura");
        helper.assertValueEqual(1.0, headTop, "o topo até em cima");
        var ceiling = StructuralArmBlock.shape(0, 2, true, Direction.NORTH);
        helper.assertValueEqual(0.5, ceiling.min(Direction.Axis.Y), "no teto, o pé desce até o meio");
        // a metade alta fica do lado de cima da rampa (o norte, virada para o norte)
        var single = StructuralArmBlock.shape(0, 1, false, Direction.NORTH);
        helper.assertTrue(inside(single, 0.5, 0.75, 0.25) && !inside(single, 0.5, 0.75, 0.75), "o degrau de cima vai para o norte");
        var east = StructuralArmBlock.shape(0, 1, false, Direction.EAST);
        helper.assertTrue(inside(east, 0.75, 0.75, 0.5) && !inside(east, 0.25, 0.75, 0.5), "virado para leste, o degrau vai para leste");
        helper.succeed();
    }

    private static boolean inside(net.minecraft.world.phys.shapes.VoxelShape shape, double x, double y, double z) {
        return shape.toAabbs().stream().anyMatch(box -> box.contains(x, y, z));
    }

    /** Ao pôr: o lado é para onde se olha; clicando embaixo de um bloco, vai para o teto, e em cima, para o chão. */
    @GameTest(maxTicks = 20)
    public void placingReadsTheLookAndTheClick(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setYRot(0.0F);
        BlockPos ground = new BlockPos(1, 1, 1);
        BlockPos abs = helper.absolutePos(ground);
        ItemStack stack = new ItemStack(SWBlocks.STEEL_SLOPE.get().asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
        helper.assertValueEqual(Direction.SOUTH, helper.getBlockState(ground.above()).getValue(StructuralArmBlock.FACING), "olhando para o sul");
        helper.assertTrue(!helper.getBlockState(ground.above()).getValue(StructuralArmBlock.CEILING), "clicando em cima, no chão");
        BlockPos roof = new BlockPos(3, 4, 3);
        helper.setBlock(roof, Blocks.STONE);
        BlockPos roofAbs = helper.absolutePos(roof);
        ItemStack second = new ItemStack(SWBlocks.STEEL_SLOPE.get().asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, second);
        player.gameMode.useItemOn(player, helper.getLevel(), second, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(roofAbs).add(0, -0.5, 0), Direction.DOWN, roofAbs, false));
        helper.assertTrue(helper.getBlockState(roof.below()).getValue(StructuralArmBlock.CEILING), "clicando embaixo, no teto");
        helper.succeed();
    }
}
