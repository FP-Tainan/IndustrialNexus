package net.industrialnexus.steelworks.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bc do Steelworks: a almofada de salto apaga a queda; as lajes dos blocos de metal têm a dureza deles e dão duas
 * quando dobradas; a semente de cânhamo entra no vaso como uma flor, e o vaso com o cânhamo não dá nada quando quebra.
 */
public class MiscDecoGameTest {
    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos clicked, Direction face) {
        BlockPos abs = helper.absolutePos(clicked);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(abs).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** Dois porcos que já caíram trinta blocos: o que cai na almofada fica inteiro, o que cai na pedra, não. */
    @GameTest(maxTicks = 60)
    public void cushionSoaksAnyFall(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(new BlockPos(1, 2, 1), SWBlocks.CUSHION.get());
        Pig soft = helper.spawn(EntityTypes.PIG, new BlockPos(1, 5, 1));
        Pig hard = helper.spawn(EntityTypes.PIG, new BlockPos(5, 5, 5));
        soft.fallDistance = 30.0;
        hard.fallDistance = 30.0;
        helper.succeedWhen(() -> {
            helper.assertTrue(soft.onGround() && (hard.isDeadOrDying() || hard.onGround()), "os dois no chão");
            helper.assertTrue(hard.getHealth() < hard.getMaxHealth(), "a queda na pedra machuca");
            helper.assertValueEqual(soft.getMaxHealth(), soft.getHealth(), "vida do porco da almofada");
        });
    }

    /** A laje de aço tem a dureza do bloco de aço, pede ferramenta, e dobrada dá duas. */
    @GameTest(maxTicks = 20)
    public void storageSlabsAreLikeTheirBlocks(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, SWBlocks.STORAGE_SLAB.get("steel").get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE));
        BlockState state = helper.getBlockState(pos);
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(pos), null, null, new ItemStack(Items.IRON_PICKAXE));
        helper.assertValueEqual(2, drops.stream().mapToInt(ItemStack::getCount).sum(), "lajes da laje dupla");
        helper.assertTrue(state.requiresCorrectToolForDrops(), "pede ferramenta");
        helper.assertValueEqual(5.0F, state.getDestroySpeed(helper.getLevel(), helper.absolutePos(pos)), "dureza");
        BlockState aluminum = SWBlocks.STORAGE_SLAB.get("aluminum").get().defaultBlockState();
        helper.assertTrue(aluminum.is(BlockTags.SLABS) && aluminum.is(BlockTags.NEEDS_STONE_TOOL), "laje de alumínio: laje, picareta de pedra");
        helper.succeed();
    }

    /** A semente no vaso vazio vira o cânhamo no vaso; a mão vazia a tira de volta; quebrado, não dá nada. */
    @GameTest(maxTicks = 20)
    public void hempSeedsGoInAPot(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pot = new BlockPos(2, 2, 2);
        helper.setBlock(pot, Blocks.FLOWER_POT);
        click(helper, player, new ItemStack(SWItems.HEMP_SEEDS.get()), pot, Direction.UP);
        helper.assertBlockPresent(SWBlocks.POTTED_HEMP.get(), pot);
        player.getInventory().clearContent();
        click(helper, player, ItemStack.EMPTY, pot, Direction.UP);
        helper.assertBlockPresent(Blocks.FLOWER_POT, pot);
        boolean back = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) back |= player.getInventory().getItem(i).is(SWItems.HEMP_SEEDS.get());
        helper.assertTrue(back, "a semente volta para a mão");
        helper.setBlock(pot, SWBlocks.POTTED_HEMP.get());
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(pot), helper.getLevel(), helper.absolutePos(pot), null, null, ItemStack.EMPTY);
        helper.assertTrue(drops.isEmpty(), "o vaso com cânhamo não dá nada, como no IE");
        helper.succeed();
    }
}
