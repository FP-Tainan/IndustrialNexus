package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.deco.SawdustBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7az do Steelworks: o resto da madeira tratada. A porta abre com redstone (não é a de aço, que tranca); o piso de
 * serragem empilha camadas como a neve, uma camada só não segura nada, precisa de face cheia embaixo e devolve uma
 * serragem por camada.
 */
public class TreatedWoodGameTest {
    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    private static void clickTop(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos rel, double height) {
        BlockPos abs = helper.absolutePos(rel);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = new Vec3(abs.getX() + 0.5, abs.getY() + height, abs.getZ() + 0.5);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, abs, false));
    }

    /** A porta de madeira tratada é a de madeira comum: o sinal de redstone a abre. */
    @GameTest(maxTicks = 20)
    public void treatedDoorOpensWithRedstone(GameTestHelper helper) {
        floor(helper);
        BlockState door = SWBlocks.TREATED_DOOR.get().defaultBlockState();
        helper.setBlock(new BlockPos(3, 2, 3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(new BlockPos(3, 3, 3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(new BlockPos(4, 2, 3), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> helper.assertBlockProperty(new BlockPos(3, 2, 3), DoorBlock.OPEN, true));
    }

    /** Três cliques em cima fazem três camadas; quebrada, devolve três. Uma camada só não tem colisão. */
    @GameTest(maxTicks = 20)
    public void sawdustStacksLikeSnow(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pos = new BlockPos(3, 2, 3);
        clickTop(helper, player, new ItemStack(SWBlocks.SAWDUST.get()), new BlockPos(3, 1, 3), 1.0);
        helper.assertBlockProperty(pos, SawdustBlock.LAYERS, 1);
        helper.assertTrue(helper.getBlockState(pos).getCollisionShape(helper.getLevel(), helper.absolutePos(pos)).isEmpty(),
                "uma camada só não deveria segurar nada");
        clickTop(helper, player, new ItemStack(SWBlocks.SAWDUST.get()), pos, 1.0 / 16);
        clickTop(helper, player, new ItemStack(SWBlocks.SAWDUST.get()), pos, 3.0 / 16);
        helper.assertBlockProperty(pos, SawdustBlock.LAYERS, 3);
        int dropped = Block.getDrops(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), null, null, ItemStack.EMPTY).stream()
                .mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(3, dropped, "três camadas deveriam dar três serragens");
        helper.succeed();
    }

    /** Sem face cheia embaixo a serragem não para; em cima de outra completa (nove camadas), para. */
    @GameTest(maxTicks = 20)
    public void sawdustNeedsAFullFace(GameTestHelper helper) {
        floor(helper);
        BlockState one = SWBlocks.SAWDUST.get().defaultBlockState();
        BlockPos air = new BlockPos(3, 4, 3);
        helper.assertFalse(one.canSurvive(helper.getLevel(), helper.absolutePos(air)), "no ar não deveria parar");
        helper.setBlock(new BlockPos(3, 2, 3), one.setValue(SawdustBlock.LAYERS, 4));
        helper.assertFalse(one.canSurvive(helper.getLevel(), helper.absolutePos(new BlockPos(3, 3, 3))), "em cima de quatro camadas não para");
        helper.setBlock(new BlockPos(3, 2, 3), one.setValue(SawdustBlock.LAYERS, SawdustBlock.MAX_LAYER));
        helper.assertTrue(one.canSurvive(helper.getLevel(), helper.absolutePos(new BlockPos(3, 3, 3))), "em cima da completa deveria parar");
        helper.succeed();
    }

    /** A serragem pega fogo e o espalha depressa, 60 e 60 como no IE; o aglomerado conta como tábua. */
    @GameTest(maxTicks = 20)
    public void sawdustBurnsAndFiberboardIsAPlank(GameTestHelper helper) {
        var fire = net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance().get(SWBlocks.SAWDUST.get());
        helper.assertTrue(fire != null && fire.getIgniteOdds() == 60 && fire.getBurnOdds() == 60, "a serragem deveria queimar a 60 e 60");
        helper.assertTrue(SWBlocks.FIBERBOARD.get().defaultBlockState().is(net.minecraft.tags.BlockTags.PLANKS), "o aglomerado deveria ser tábua");
        helper.succeed();
    }
}
