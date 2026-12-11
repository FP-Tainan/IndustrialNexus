package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.ChuteBlock;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Calhas de chapa do Steelworks. Posições e direções absolutas (a arena pode estar girada): calhas empilhadas sobre um
 * baú, um funil em cima, e o canto que manda para o lado.
 */
public class ChuteGameTest {
    private static final BlockPos BASE = new BlockPos(3, 2, 3);

    private static BlockState chute(String kind) {
        return SWBlocks.CHUTES.get(kind).get().defaultBlockState();
    }

    private static void set(GameTestHelper helper, BlockPos abs, BlockState state) {
        helper.getLevel().setBlock(abs, state, Block.UPDATE_ALL);
    }

    private static ItemEntity drop(GameTestHelper helper, BlockPos abs, ItemStack stack) {
        ItemEntity item = new ItemEntity(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.8, abs.getZ() + 0.5, stack);
        item.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    /** O item cai pela calha até o baú de baixo, e nela ninguém o apanha. */
    @GameTest(maxTicks = 100)
    public void itemsFallIntoTheChest(GameTestHelper helper) {
        BlockPos chest = helper.absolutePos(BASE);
        set(helper, chest, Blocks.CHEST.defaultBlockState());
        set(helper, chest.above(), chute("iron"));
        set(helper, chest.above(2), chute("red"));
        ItemEntity item = drop(helper, chest.above(2), new ItemStack(Items.IRON_INGOT, 5));
        helper.runAfterDelay(2, () -> helper.assertTrue(item.hasPickUpDelay(), "na calha o item não pode ser apanhado"));
        helper.succeedWhen(() -> helper.assertValueEqual(((Container) helper.getLevel().getBlockEntity(chest)).countItem(Items.IRON_INGOT), 5,
                "os lingotes chegam ao baú"));
    }

    /** O funil põe na calha, e o que cai vai para o baú. */
    @GameTest(maxTicks = 200)
    public void hopperFeedsIt(GameTestHelper helper) {
        BlockPos chest = helper.absolutePos(BASE);
        set(helper, chest, Blocks.CHEST.defaultBlockState());
        set(helper, chest.above(), chute("steel"));
        set(helper, chest.above(2), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        ((Container) helper.getLevel().getBlockEntity(chest.above(2))).setItem(0, new ItemStack(Items.COPPER_INGOT, 3));
        helper.succeedWhen(() -> helper.assertValueEqual(((Container) helper.getLevel().getBlockEntity(chest)).countItem(Items.COPPER_INGOT), 3,
                "o cobre do funil passa pela calha"));
    }

    /** O canto manda para a frente, e o item entra no baú pelo lado. */
    @GameTest(maxTicks = 100)
    public void cornerSendsSideways(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(BASE);
        set(helper, abs, chute("aluminum").setValue(ChuteBlock.DIAGONAL, true).setValue(ChuteBlock.FACING, Direction.EAST));
        set(helper, abs.east(), Blocks.CHEST.defaultBlockState());
        set(helper, abs.above(), chute("aluminum"));
        drop(helper, abs.above(), new ItemStack(Items.GOLD_INGOT, 2));
        helper.succeedWhen(() -> helper.assertValueEqual(((Container) helper.getLevel().getBlockEntity(abs.east())).countItem(Items.GOLD_INGOT), 2,
                "o ouro sai pelo canto para o leste"));
    }

    /** Uma parede some onde entra uma esteira (plana ou subindo de um abaixo) ou um canto; volta quando ela sai. */
    @GameTest
    public void wallsOpenForWhatComesIn(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(BASE);
        set(helper, abs, chute("copper"));
        BlockState conveyor = SWBlocks.CONVEYOR_BASIC.get().defaultBlockState();
        set(helper, abs.west(), conveyor.setValue(ConveyorBlock.FACING, Direction.EAST));
        set(helper, abs.east(), conveyor.setValue(ConveyorBlock.FACING, Direction.EAST));
        set(helper, abs.below().north(), conveyor.setValue(ConveyorBlock.FACING, Direction.SOUTH).setValue(ConveyorBlock.SLOPE, ConveyorBlock.Slope.UP));
        set(helper, abs.south(), chute("copper").setValue(ChuteBlock.DIAGONAL, true).setValue(ChuteBlock.FACING, Direction.NORTH));
        BlockState state = helper.getLevel().getBlockState(abs);
        helper.assertTrue(!state.getValue(ChuteBlock.WEST), "a esteira que entra pelo oeste abre a parede");
        helper.assertTrue(state.getValue(ChuteBlock.EAST), "a esteira que sai para o leste não abre");
        helper.assertTrue(!state.getValue(ChuteBlock.NORTH), "a rampa que sobe de um abaixo abre a parede");
        helper.assertTrue(!state.getValue(ChuteBlock.SOUTH), "o canto virado para ela abre a parede");
        set(helper, abs.west(), Blocks.AIR.defaultBlockState());
        set(helper, abs.below().north(), Blocks.AIR.defaultBlockState());
        state = helper.getLevel().getBlockState(abs);
        helper.assertTrue(state.getValue(ChuteBlock.WEST) && state.getValue(ChuteBlock.NORTH), "sem as esteiras, as paredes voltam");
        helper.succeed();
    }

    /** As paredes seguram, o meio é vazio; no canto, também o fundo e sem a parede da frente. */
    @GameTest
    public void collisionIsTheWalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(BASE);
        set(helper, abs, chute("iron"));
        VoxelShape straight = level.getBlockState(abs).getCollisionShape(level, abs, CollisionContext.empty());
        helper.assertTrue(straight.toAabbs().stream().noneMatch(box -> box.intersects(new AABB(0.2, 0.0, 0.2, 0.8, 1.0, 0.8))), "o meio é vazio");
        helper.assertTrue(straight.toAabbs().stream().anyMatch(box -> box.intersects(new AABB(0.4, 0.4, 0.0, 0.6, 0.6, 0.05))), "a parede norte segura");
        set(helper, abs, chute("iron").setValue(ChuteBlock.DIAGONAL, true).setValue(ChuteBlock.FACING, Direction.NORTH));
        VoxelShape corner = level.getBlockState(abs).getCollisionShape(level, abs, CollisionContext.empty());
        helper.assertTrue(corner.toAabbs().stream().anyMatch(box -> box.intersects(new AABB(0.4, 0.0, 0.4, 0.6, 0.1, 0.6))), "o canto tem fundo");
        helper.assertTrue(corner.toAabbs().stream().noneMatch(box -> box.intersects(new AABB(0.4, 0.4, 0.0, 0.6, 0.6, 0.05))), "e a frente aberta");
        helper.succeed();
    }

    /** O martelo gira a calha (pela face de baixo, ao contrário) e, agachado, a faz canto. */
    @GameTest
    public void hammerTurnsAndBends(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(BASE);
        set(helper, abs, chute("iron").setValue(ChuteBlock.FACING, Direction.NORTH));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.UP, 0.5), Direction.UP, abs, false));
        helper.assertValueEqual(helper.getLevel().getBlockState(abs).getValue(ChuteBlock.FACING), Direction.EAST, "pelo topo, do norte ao leste");
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.DOWN, 0.5), Direction.DOWN, abs, false));
        helper.assertValueEqual(helper.getLevel().getBlockState(abs).getValue(ChuteBlock.FACING), Direction.NORTH, "por baixo, de volta ao norte");
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.UP, 0.5), Direction.UP, abs, false));
        BlockState state = helper.getLevel().getBlockState(abs);
        helper.assertTrue(state.getValue(ChuteBlock.DIAGONAL) && state.getValue(ChuteBlock.FACING) == Direction.NORTH, "agachado, vira canto sem girar");
        helper.succeed();
    }

    /** Um bicho pequeno no canto é lançado para a frente. */
    @GameTest(maxTicks = 40)
    public void cornerThrowsSmallMobs(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(BASE);
        set(helper, abs, chute("iron").setValue(ChuteBlock.DIAGONAL, true).setValue(ChuteBlock.FACING, Direction.EAST));
        var chicken = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.CHICKEN, BASE);
        double startX = chicken.getX();
        helper.succeedWhen(() -> helper.assertTrue(chicken.getX() > startX + 0.6, "a galinha sai pelo leste"));
    }
}
