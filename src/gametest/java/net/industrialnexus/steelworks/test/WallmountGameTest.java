package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.deco.WallmountBlock;
import net.industrialnexus.steelworks.block.deco.WallmountBlock.Orientation;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7ba do Steelworks: o suporte de parede preso de lado fica em cima ou embaixo conforme a altura do clique e
 * encosta na parede clicada; posto no chão fica de pé; o martelo, agachado, troca para o par.
 */
public class WallmountGameTest {
    private static final BlockPos WALL = new BlockPos(3, 2, 2);
    private static final BlockPos SPOT = new BlockPos(3, 2, 3);

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    /** Clica na face {@code face} do bloco {@code clicked}, na altura {@code height} dele, olhando para {@code looking}. */
    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos clicked, Direction face, double height, Direction looking) {
        BlockPos abs = helper.absolutePos(clicked);
        player.setYRot(looking.toYRot());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = new Vec3(abs.getX() + 0.5 + face.getStepX() * 0.5, abs.getY() + height, abs.getZ() + 0.5 + face.getStepZ() * 0.5);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** Direção absoluta de {@code from} para {@code to} (a arena pode estar girada). */
    private static Direction towards(GameTestHelper helper, BlockPos from, BlockPos to) {
        BlockPos d = helper.absolutePos(to).subtract(helper.absolutePos(from));
        return Direction.getNearest(d.getX(), d.getY(), d.getZ(), Direction.NORTH);
    }

    /** Clicado na metade de baixo da parede, fica de lado embaixo, virado para ela; na de cima, de lado em cima. */
    @GameTest(maxTicks = 20)
    public void sideMountFollowsTheClickHeight(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(WALL, Blocks.STONE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Direction toWall = towards(helper, SPOT, WALL);
        click(helper, player, new ItemStack(SWBlocks.STEEL_WALLMOUNT.get()), WALL, toWall.getOpposite(), 0.25, toWall);
        BlockState low = helper.getBlockState(SPOT);
        helper.assertTrue(low.is(SWBlocks.STEEL_WALLMOUNT.get()), "o suporte deveria ter sido posto");
        helper.assertValueEqual(Orientation.SIDE_DOWN, low.getValue(WallmountBlock.ORIENTATION), "clique embaixo");
        helper.assertValueEqual(toWall, low.getValue(WallmountBlock.FACING), "virado para a parede");
        AABB box = low.getShape(helper.getLevel(), helper.absolutePos(SPOT)).bounds();
        helper.assertTrue(box.minY == 0.0 && box.maxY == 0.625, "de lado embaixo vai de 0 a 10 px: " + box);
        double reach = switch (toWall) {
            case NORTH -> box.minZ;
            case SOUTH -> 1.0 - box.maxZ;
            case WEST -> box.minX;
            default -> 1.0 - box.maxX;
        };
        helper.assertTrue(reach == 0.0, "o braço deveria encostar na parede: " + box);
        helper.setBlock(SPOT, Blocks.AIR);
        click(helper, player, new ItemStack(SWBlocks.STEEL_WALLMOUNT.get()), WALL, toWall.getOpposite(), 0.75, toWall);
        helper.assertValueEqual(Orientation.SIDE_UP, helper.getBlockState(SPOT).getValue(WallmountBlock.ORIENTATION), "clique em cima");
        helper.succeed();
    }

    /** No chão fica de pé, virado para quem o pôs; no teto, de pé para baixo. */
    @GameTest(maxTicks = 20)
    public void floorAndCeilingMounts(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Direction looking = towards(helper, SPOT, WALL);
        click(helper, player, new ItemStack(SWBlocks.TREATED_WALLMOUNT.get()), SPOT.below(), Direction.UP, 1.0, looking);
        BlockState up = helper.getBlockState(SPOT);
        helper.assertValueEqual(Orientation.VERT_UP, up.getValue(WallmountBlock.ORIENTATION), "no chão");
        helper.assertValueEqual(looking.getOpposite(), up.getValue(WallmountBlock.FACING), "virado para quem pôs");
        helper.setBlock(new BlockPos(3, 5, 3), Blocks.STONE);
        click(helper, player, new ItemStack(SWBlocks.TREATED_WALLMOUNT.get()), new BlockPos(3, 5, 3), Direction.DOWN, 0.0, looking);
        helper.assertValueEqual(Orientation.VERT_DOWN, helper.getBlockState(new BlockPos(3, 4, 3)).getValue(WallmountBlock.ORIENTATION), "no teto");
        helper.assertValueEqual(0, up.getLightDampening(), "o suporte não segura luz");
        helper.succeed();
    }

    /** O martelo, agachado, troca de lado em cima para de lado embaixo e de volta; de pé, para o outro de pé. */
    @GameTest(maxTicks = 20)
    public void hammerFlipsToTheDual(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(SPOT, SWBlocks.ALUMINUM_WALLMOUNT.get().defaultBlockState().setValue(WallmountBlock.ORIENTATION, Orientation.SIDE_UP));
        helper.setBlock(new BlockPos(4, 2, 3), SWBlocks.ALUMINUM_WALLMOUNT.get().defaultBlockState().setValue(WallmountBlock.ORIENTATION, Orientation.VERT_DOWN));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), SPOT, Direction.UP, 0.6, Direction.NORTH);
        helper.assertValueEqual(Orientation.SIDE_DOWN, helper.getBlockState(SPOT).getValue(WallmountBlock.ORIENTATION), "primeira martelada");
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), SPOT, Direction.UP, 0.6, Direction.NORTH);
        helper.assertValueEqual(Orientation.SIDE_UP, helper.getBlockState(SPOT).getValue(WallmountBlock.ORIENTATION), "segunda martelada");
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), new BlockPos(4, 2, 3), Direction.UP, 0.6, Direction.NORTH);
        helper.assertValueEqual(Orientation.VERT_UP, helper.getBlockState(new BlockPos(4, 2, 3)).getValue(WallmountBlock.ORIENTATION), "o de pé");
        helper.succeed();
    }
}
