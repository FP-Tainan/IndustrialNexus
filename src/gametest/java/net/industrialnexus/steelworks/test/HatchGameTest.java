package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.HatchBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Escotilha de itens do Steelworks. Posições e direções absolutas: um baú com a escotilha presa na face leste. */
public class HatchGameTest {
    private static final BlockPos CHEST = new BlockPos(3, 2, 3);

    private static BlockPos setUp(GameTestHelper helper) {
        BlockPos chest = helper.absolutePos(CHEST);
        helper.getLevel().setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        helper.getLevel().setBlock(chest.east(), SWBlocks.ITEM_HATCH.get().defaultBlockState().setValue(HatchBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        return chest;
    }

    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos hatch) {
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(hatch), Direction.EAST, hatch, false));
    }

    /** Com a mão vazia, a primeira pilha do baú vem para a mão; a seguinte, no próximo clique. */
    @GameTest
    public void emptyHandTakesTheFirstStack(GameTestHelper helper) {
        BlockPos chest = setUp(helper);
        Container container = (Container) helper.getLevel().getBlockEntity(chest);
        container.setItem(3, new ItemStack(Items.IRON_INGOT, 20));
        container.setItem(7, new ItemStack(Items.GOLD_INGOT, 5));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // o jogador novo entra com o livro-guia na mão
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(helper, player, chest.east());
        helper.assertTrue(player.getMainHandItem().is(Items.IRON_INGOT) && player.getMainHandItem().getCount() == 20, "a pilha de ferro vem inteira");
        helper.assertTrue(container.getItem(3).isEmpty(), "e sai do baú");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(helper, player, chest.east());
        helper.assertTrue(player.getMainHandItem().is(Items.GOLD_INGOT) && player.getMainHandItem().getCount() == 5, "depois o ouro");
        helper.succeed();
    }

    /** Com algo na mão, a escotilha não mexe no baú. */
    @GameTest
    public void fullHandDoesNothing(GameTestHelper helper) {
        BlockPos chest = setUp(helper);
        Container container = (Container) helper.getLevel().getBlockEntity(chest);
        container.setItem(0, new ItemStack(Items.IRON_INGOT, 20));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        use(helper, player, chest.east());
        helper.assertValueEqual(container.getItem(0).getCount(), 20, "o ferro fica no baú");
        helper.assertTrue(player.getMainHandItem().is(Items.STICK), "a mão continua com o graveto");
        helper.succeed();
    }

    /** Posta, fica presa na face clicada. */
    @GameTest
    public void sticksToTheClickedFace(GameTestHelper helper) {
        BlockPos chest = helper.absolutePos(CHEST);
        helper.getLevel().setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack hatch = new ItemStack(SWBlocks.ITEM_HATCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hatch);
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, helper.getLevel(), hatch, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(chest).relative(Direction.NORTH, 0.5), Direction.NORTH, chest, false));
        var state = helper.getLevel().getBlockState(chest.north());
        helper.assertTrue(state.is(SWBlocks.ITEM_HATCH.get()) && state.getValue(HatchBlock.FACING) == Direction.NORTH, "presa na face norte do baú");
        helper.succeed();
    }
}
