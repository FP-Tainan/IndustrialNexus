package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.deco.PostBlock;
import net.industrialnexus.steelworks.block.deco.PostBlock.HorizontalOffset;
import net.industrialnexus.steelworks.block.deco.PostBlock.Link;
import net.industrialnexus.steelworks.block.deco.WallmountBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bb do Steelworks: o poste tem quatro blocos e precisa de espaço; quebrado em qualquer parte, some inteiro e dá
 * um poste; o martelo põe braços em linha e não de través; um bloco debaixo do braço o vira para baixo; o que encosta
 * nas partes do meio sem cobrir a face (o suporte de parede) se liga a elas; dá para subir nele como numa escada.
 */
public class PostGameTest {
    private static final BlockPos BASE = new BlockPos(3, 2, 3);

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos clicked, Direction face) {
        BlockPos abs = helper.absolutePos(clicked);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(abs).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** As direções absolutas para leste e sul da arena (ela pode estar girada). */
    private static Direction absolute(GameTestHelper helper, BlockPos from, BlockPos to) {
        BlockPos d = helper.absolutePos(to).subtract(helper.absolutePos(from));
        return Direction.getNearest(d.getX(), d.getY(), d.getZ(), Direction.NORTH);
    }

    private static void placePost(GameTestHelper helper, ServerPlayer player) {
        click(helper, player, new ItemStack(SWBlocks.STEEL_POST.get()), BASE.below(), Direction.UP);
    }

    /** Posto no chão, sobe quatro blocos; com algo no terceiro de cima, não entra. */
    @GameTest(maxTicks = 20)
    public void postNeedsFourBlocks(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        placePost(helper, player);
        for (int i = 0; i <= 3; i++) {
            BlockState part = helper.getBlockState(BASE.above(i));
            helper.assertTrue(part.is(SWBlocks.STEEL_POST.get()) && part.getValue(PostBlock.POST_SLAVE) == i, "parte " + i + " do poste");
        }
        helper.assertTrue(helper.getBlockState(BASE).is(BlockTags.CLIMBABLE), "o poste é escada");
        BlockPos other = new BlockPos(1, 2, 1);
        helper.setBlock(other.above(3), Blocks.STONE);
        click(helper, player, new ItemStack(SWBlocks.STEEL_POST.get()), other.below(), Direction.UP);
        helper.assertBlockNotPresent(SWBlocks.STEEL_POST.get(), other);
        helper.succeed();
    }

    /** Quebrado pelo meio, some inteiro (com o braço) e dá um poste só. */
    @GameTest(maxTicks = 20)
    public void breakingAnyPartTakesItAll(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        placePost(helper, player);
        BlockPos top = BASE.above(3);
        Direction east = absolute(helper, top, top.east());
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), top, east);
        helper.assertBlockPresent(SWBlocks.STEEL_POST.get(), top.east());
        helper.getLevel().destroyBlock(helper.absolutePos(BASE.above(2)), true);
        for (int i = 0; i <= 3; i++) helper.assertBlockNotPresent(SWBlocks.STEEL_POST.get(), BASE.above(i));
        helper.assertBlockNotPresent(SWBlocks.STEEL_POST.get(), top.east());
        int posts = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BASE)).inflate(4)).stream()
                .filter(item -> item.getItem().is(SWBlocks.STEEL_POST.get().asItem())).mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertValueEqual(1, posts, "postes no chão");
        helper.succeed();
    }

    /** Braços em linha, sim; de través, não; martelo no braço o tira. */
    @GameTest(maxTicks = 20)
    public void hammerPutsArmsInLine(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        placePost(helper, player);
        BlockPos top = BASE.above(3);
        Direction east = absolute(helper, top, top.east()), west = east.getOpposite(), north = absolute(helper, top, top.north());
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), top, east);
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), top, west);
        helper.assertValueEqual(HorizontalOffset.get(east), helper.getBlockState(top.east()).getValue(PostBlock.HORIZONTAL_OFFSET), "braço do leste");
        helper.assertBlockPresent(SWBlocks.STEEL_POST.get(), top.west());
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), top, north);
        helper.assertBlockNotPresent(SWBlocks.STEEL_POST.get(), top.north());
        helper.assertValueEqual(Link.UP, helper.getBlockState(top).getValue(PostBlock.LINKS.get(east)), "o centro desenha o braço");
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), top.west(), Direction.UP);
        helper.assertBlockNotPresent(SWBlocks.STEEL_POST.get(), top.west());
        helper.assertValueEqual(Link.NONE, helper.getBlockState(top).getValue(PostBlock.LINKS.get(west)), "sem o braço do oeste");
        helper.succeed();
    }

    /** Um bloco debaixo do braço o vira para baixo; tirado, o braço volta para cima. */
    @GameTest(maxTicks = 20)
    public void blockUnderTheArmFlipsIt(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        placePost(helper, player);
        BlockPos top = BASE.above(3);
        Direction east = absolute(helper, top, top.east());
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), top, east);
        BlockPos arm = top.east();
        helper.assertTrue(helper.getBlockState(arm).getShape(helper.getLevel(), helper.absolutePos(arm)).bounds().minY == 0.4375, "braço para cima");
        helper.setBlock(arm.below(), Blocks.STONE);
        helper.assertTrue(helper.getBlockState(arm).getShape(helper.getLevel(), helper.absolutePos(arm)).bounds().minY == 0.0, "braço para baixo");
        helper.assertValueEqual(Link.DOWN, helper.getBlockState(top).getValue(PostBlock.LINKS.get(east)), "o centro desenha o braço para baixo");
        helper.setBlock(arm.below(), Blocks.AIR);
        helper.assertValueEqual(Link.UP, helper.getBlockState(top).getValue(PostBlock.LINKS.get(east)), "de volta para cima");
        helper.succeed();
    }

    /** O suporte de parede encostado na parte do meio se liga a ela; o bloco cheio, não. */
    @GameTest(maxTicks = 20)
    public void middlePartsLinkToThinNeighbours(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        placePost(helper, player);
        BlockPos middle = BASE.above(1);
        Direction east = absolute(helper, middle, middle.east());
        helper.setBlock(middle.east(), SWBlocks.TREATED_WALLMOUNT.get().defaultBlockState().setValue(WallmountBlock.FACING, east.getOpposite())
                .setValue(WallmountBlock.ORIENTATION, WallmountBlock.Orientation.SIDE_UP));
        helper.assertValueEqual(Link.UP, helper.getBlockState(middle).getValue(PostBlock.LINKS.get(east)), "ligado ao suporte");
        BlockPos upper = BASE.above(2);
        helper.setBlock(upper.east(), Blocks.STONE);
        helper.assertValueEqual(Link.NONE, helper.getBlockState(upper).getValue(PostBlock.LINKS.get(east)), "bloco cheio não liga");
        helper.succeed();
    }
}
