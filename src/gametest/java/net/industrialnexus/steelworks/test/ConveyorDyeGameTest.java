package net.industrialnexus.steelworks.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlockEntity;
import net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlockEntity;
import net.industrialnexus.steelworks.block.conveyor.SplitterConveyorBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bl do Steelworks: a tinta pinta as faixas da esteira ({@code ConveyorBeltBlockEntity.interact}), sem gastar a
 * tinta; a mesma cor de novo não faz nada; o estado marca a esteira como tingida, e o martelo não tira a cor.
 */
public class ConveyorDyeGameTest {
    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atLowerCornerOf(abs).add(0.5, 0.125, 0.5), Direction.UP, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** A tinta pinta e não se gasta; a mesma cor não muda nada; outra cor troca. */
    @GameTest(maxTicks = 20)
    public void dyePaintsTheStripes(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, SWBlocks.CONVEYOR_BASIC.get());
        ConveyorBlockEntity belt = helper.getBlockEntity(pos, ConveyorBlockEntity.class);
        helper.assertTrue(belt.dye() == null, "sem cor antes da tinta: " + belt.dye());
        helper.assertValueEqual(false, helper.getBlockState(pos).getValue(ConveyorBlock.DYED), "tingida antes da tinta");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack red = new ItemStack(Items.DYE.red(), 3);
        click(helper, player, red, pos);
        helper.assertValueEqual(DyeColor.RED, belt.dye(), "a cor depois da tinta vermelha");
        helper.assertValueEqual(true, helper.getBlockState(pos).getValue(ConveyorBlock.DYED), "tingida depois da tinta");
        helper.assertValueEqual(3, red.getCount(), "a tinta não se gasta");
        click(helper, player, new ItemStack(Items.DYE.blue()), pos);
        helper.assertValueEqual(DyeColor.BLUE, belt.dye(), "a cor depois da tinta azul");
        helper.assertTrue(!belt.setDye(DyeColor.BLUE), "a mesma cor de novo não muda nada");
        helper.succeed();
    }

    /** Todas as esteiras do IE tomam tinta ({@code canBeDyed}); a divisora e a extratora guardam a cor junto da memória delas. */
    @GameTest(maxTicks = 20)
    public void everyConveyorTakesDye(GameTestHelper helper) {
        List<Block> kinds = List.of(SWBlocks.CONVEYOR_BASIC.get(), SWBlocks.CONVEYOR_REDSTONE.get(), SWBlocks.CONVEYOR_DROPPER.get(),
                SWBlocks.CONVEYOR_VERTICAL.get(), SWBlocks.CONVEYOR_SPLITTER.get(), SWBlocks.CONVEYOR_EXTRACT.get());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        for (int i = 0; i < kinds.size(); i++) {
            BlockPos pos = new BlockPos(i, 1, 1);
            helper.setBlock(pos, kinds.get(i));
            click(helper, player, new ItemStack(Items.DYE.lime()), pos);
            ConveyorBlockEntity belt = helper.getBlockEntity(pos, ConveyorBlockEntity.class);
            helper.assertValueEqual(DyeColor.LIME, belt.dye(), "a cor da " + kinds.get(i));
            helper.assertValueEqual(true, helper.getBlockState(pos).getValue(ConveyorBlock.DYED), "tingida: " + kinds.get(i));
        }
        helper.assertTrue(helper.getBlockEntity(new BlockPos(4, 1, 1), ConveyorBlockEntity.class) instanceof SplitterConveyorBlockEntity, "a divisora");
        helper.assertTrue(helper.getBlockEntity(new BlockPos(5, 1, 1), ConveyorBlockEntity.class) instanceof ExtractConveyorBlockEntity, "a extratora");
        helper.succeed();
    }

    /** O martelo vira a esteira em rampa e a gira sem tirar a cor. */
    @GameTest(maxTicks = 20)
    public void theHammerKeepsTheColour(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, SWBlocks.CONVEYOR_BASIC.get());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, new ItemStack(Items.DYE.orange()), pos);
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), pos);
        helper.assertValueEqual(ConveyorBlock.Slope.UP, helper.getBlockState(pos).getValue(ConveyorBlock.SLOPE), "rampa depois do martelo");
        player.setShiftKeyDown(false);
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), pos);
        helper.assertValueEqual(true, helper.getBlockState(pos).getValue(ConveyorBlock.DYED), "ainda tingida");
        helper.assertValueEqual(DyeColor.ORANGE, helper.getBlockEntity(pos, ConveyorBlockEntity.class).dye(), "a cor depois do martelo");
        helper.succeed();
    }
}
