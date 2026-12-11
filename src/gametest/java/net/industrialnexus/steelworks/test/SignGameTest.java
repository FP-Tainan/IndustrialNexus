package net.industrialnexus.steelworks.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bd do Steelworks: as placas de madeira tratada, de aço e de alumínio são as do jogo («exatamente como qualquer
 * placa de madeira», diz o manual): o item põe a de pé no chão e a de parede de lado, a pendurada no teto e na parede;
 * a de parede cai como a de pé e tem o nome dela; o texto pega tinta.
 */
public class SignGameTest {
    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos clicked, Direction face) {
        BlockPos abs = helper.absolutePos(clicked);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(abs).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** A direção absoluta de um passo relativo (a arena pode estar girada). */
    private static Direction absolute(GameTestHelper helper, BlockPos from, BlockPos to) {
        BlockPos d = helper.absolutePos(to).subtract(helper.absolutePos(from));
        return Direction.getNearest(d.getX(), d.getY(), d.getZ(), Direction.NORTH);
    }

    /** No chão, a placa de pé; no lado de um bloco, a de parede, virada para fora dele. */
    @GameTest(maxTicks = 20)
    public void signGoesOnTheFloorAndOnWalls(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos ground = new BlockPos(1, 2, 1);
        click(helper, player, new ItemStack(SWItems.BLOCK_ITEMS.get("steel_sign").get()), ground.below(), Direction.UP);
        helper.assertBlockPresent(SWBlocks.STEEL_SIGNS.sign().get(), ground);
        helper.assertTrue(helper.getBlockEntity(ground, SignBlockEntity.class) != null, "a placa tem o bloco-entidade do texto");
        BlockPos wall = new BlockPos(4, 2, 4);
        helper.setBlock(wall, Blocks.STONE);
        Direction east = absolute(helper, wall, wall.east());
        click(helper, player, new ItemStack(SWItems.BLOCK_ITEMS.get("aluminum_sign").get()), wall, east);
        helper.assertBlockPresent(SWBlocks.ALUMINUM_SIGNS.wall().get(), wall.east());
        helper.assertValueEqual(east, helper.getBlockState(wall.east()).getValue(WallSignBlock.FACING), "virada para fora do bloco");
        helper.assertTrue(helper.getBlockState(wall.east()).is(BlockTags.WALL_SIGNS) && helper.getBlockState(ground).is(BlockTags.STANDING_SIGNS),
                "etiquetas das placas");
        helper.succeed();
    }

    /** A pendurada: no teto, presa embaixo do bloco; no lado, a de parede. */
    @GameTest(maxTicks = 20)
    public void hangingSignGoesUnderAndBeside(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos ceiling = new BlockPos(2, 5, 2);
        helper.setBlock(ceiling, Blocks.STONE);
        click(helper, player, new ItemStack(SWItems.BLOCK_ITEMS.get("treated_wood_hanging_sign").get()), ceiling, Direction.DOWN);
        helper.assertBlockPresent(SWBlocks.TREATED_WOOD_SIGNS.hanging().get(), ceiling.below());
        helper.assertTrue(helper.getBlockEntity(ceiling.below(), HangingSignBlockEntity.class) != null, "o bloco-entidade da pendurada");
        Direction south = absolute(helper, ceiling, ceiling.south());
        click(helper, player, new ItemStack(SWItems.BLOCK_ITEMS.get("treated_wood_hanging_sign").get()), ceiling, south);
        helper.assertBlockPresent(SWBlocks.TREATED_WOOD_SIGNS.wallHanging().get(), ceiling.south());
        helper.assertTrue(helper.getBlockEntity(ceiling.south(), HangingSignBlockEntity.class) != null, "o bloco-entidade da de parede");
        helper.succeed();
    }

    /** Quebrada, a placa de parede dá a placa (a de pé) e se chama como ela; a pendurada de parede dá a pendurada. */
    @GameTest(maxTicks = 20)
    public void wallSignsAreTheirSigns(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, SWBlocks.STEEL_SIGNS.wall().get());
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), null, null, ItemStack.EMPTY);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(SWItems.BLOCK_ITEMS.get("steel_sign").get()), "a de parede dá a placa: " + drops);
        helper.assertValueEqual(SWBlocks.STEEL_SIGNS.sign().get().getDescriptionId(), SWBlocks.STEEL_SIGNS.wall().get().getDescriptionId(), "nome");
        helper.setBlock(pos, SWBlocks.STEEL_SIGNS.wallHanging().get());
        drops = Block.getDrops(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), null, null, ItemStack.EMPTY);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(SWItems.BLOCK_ITEMS.get("steel_hanging_sign").get()), "a pendurada de parede: " + drops);
        helper.succeed();
    }

    /** Com texto escrito, a tinta vermelha muda a cor do texto, como numa placa de madeira. */
    @GameTest(maxTicks = 20)
    public void dyeColoursTheText(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, SWBlocks.ALUMINUM_SIGNS.sign().get());
        SignBlockEntity sign = helper.getBlockEntity(pos, SignBlockEntity.class);
        // o lado que pega a tinta é o que o jogador olha; com texto nos dois, um deles tem de ficar vermelho
        List<Component> lines = List.of(Component.literal("Perigo"), Component.empty(), Component.empty(), Component.empty());
        for (SignTextSlot slot : SignTextSlot.values()) sign.setText(new SignText(lines, lines, DyeColor.BLACK, false), slot);
        click(helper, player, new ItemStack(Items.DYE.red()), pos, Direction.UP);
        SignBlockEntity after = helper.getBlockEntity(pos, SignBlockEntity.class);
        helper.assertTrue(after.getText(SignTextSlot.FRONT).getColor() == DyeColor.RED || after.getText(SignTextSlot.BACK).getColor() == DyeColor.RED,
                "o texto ficou vermelho");
        helper.succeed();
    }
}
