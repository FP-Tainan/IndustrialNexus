package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.deco.CatwalkBlock;
import net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Fatia 7ad do Steelworks: passarelas e escadas de passarela. */
public class CatwalkGameTest {
    private static final BlockPos CENTER = new BlockPos(2, 2, 2);

    /** Clica por cima do bloco, deslocado do meio por (dx, dz) em coordenadas absolutas. */
    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, double dx, double dz) {
        BlockPos abs = helper.absolutePos(CENTER);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(abs).add(dx, -0.375, dz);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, abs, false));
    }

    private static boolean railing(GameTestHelper helper, Direction side) {
        return helper.getBlockState(CENTER).getValue(CatwalkBlock.RAILINGS.get(side));
    }

    /** Agachado, o martelo põe e tira a grade do lado mais perto do clique; em pé, não mexe nela. */
    @GameTest(maxTicks = 20)
    public void hammerTogglesRailings(GameTestHelper helper) {
        helper.setBlock(CENTER, SWBlocks.STEEL_CATWALK.get());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), -0.4, 0.1);
        helper.assertFalse(railing(helper, Direction.WEST), "sem agachar o martelo não deveria pôr grade");
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), -0.4, 0.1);
        helper.assertTrue(railing(helper, Direction.WEST), "o clique a oeste deveria pôr a grade oeste");
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), 0.1, 0.4);
        helper.assertTrue(railing(helper, Direction.SOUTH), "o clique ao sul deveria pôr a grade sul");
        helper.assertFalse(railing(helper, Direction.NORTH) || railing(helper, Direction.EAST), "só as grades clicadas");
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), -0.4, -0.1);
        helper.assertFalse(railing(helper, Direction.WEST), "o segundo clique a oeste deveria tirar a grade");
        helper.succeed();
    }

    /** A tinta pinta a grade das de metal e não se gasta; na de madeira tratada não faz nada. */
    @GameTest(maxTicks = 20)
    public void dyePaintsMetalOnly(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.setBlock(CENTER, SWBlocks.ALUMINUM_CATWALK.get());
        ItemStack red = new ItemStack(Items.DYE.red());
        click(helper, player, red, 0, 0);
        helper.assertTrue(helper.getBlockState(CENTER).getValue(CatwalkBlock.DYE) == DyeColor.RED, "a de alumínio deveria ficar vermelha");
        helper.assertTrue(red.getCount() == 1, "a tinta não se gasta, como no IE");
        helper.setBlock(CENTER, SWBlocks.TREATED_CATWALK.get());
        click(helper, player, new ItemStack(Items.DYE.red()), 0, 0);
        helper.assertTrue(helper.getBlockState(CENTER).getValue(CatwalkBlock.DYE) == DyeColor.WHITE, "a de madeira tratada não se tinge");
        helper.succeed();
    }

    /** O piso tem dois pixels; a grade sobe até 1 na mira e até 1,625 na colisão; girar leva a grade junto. */
    @GameTest(maxTicks = 20)
    public void shapesFollowRailings(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CENTER);
        BlockState plain = SWBlocks.STEEL_CATWALK.get().defaultBlockState();
        helper.assertTrue(plain.getCollisionShape(helper.getLevel(), abs, CollisionContext.empty()).max(Direction.Axis.Y) == 0.125,
                "sem grade, só o piso de dois pixels");
        BlockState north = plain.setValue(BlockStateProperties.NORTH, true);
        helper.assertTrue(north.getShape(helper.getLevel(), abs).max(Direction.Axis.Y) == 1.0, "a grade na mira vai até 1");
        helper.assertTrue(north.getCollisionShape(helper.getLevel(), abs, CollisionContext.empty()).max(Direction.Axis.Y) == 1.625,
                "a grade na colisão vai até 1,625");
        helper.assertTrue(north.getCollisionShape(helper.getLevel(), abs, CollisionContext.empty()).max(Direction.Axis.Z) == 1.0,
                "o piso ocupa o bloco inteiro");
        BlockState turned = north.rotate(Rotation.CLOCKWISE_90);
        helper.assertTrue(turned.getValue(BlockStateProperties.EAST) && !turned.getValue(BlockStateProperties.NORTH),
                "girada um quarto, a grade norte vira leste");
        helper.assertTrue(plain.getValue(CatwalkBlock.DYE) == DyeColor.WHITE, "começa branca");
        helper.succeed();
    }

    /** A escada sobe para onde se olhava; a grade é a da esquerda ou da direita de quem sobe. */
    @GameTest(maxTicks = 20)
    public void stairsRailingsBySide(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CENTER);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setShiftKeyDown(true);
        helper.setBlock(CENTER, SWBlocks.STEEL_CATWALK_STAIRS.get().defaultBlockState().setValue(CatwalkStairsBlock.FACING, Direction.NORTH));
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), -0.3, 0);
        BlockState state = helper.getBlockState(CENTER);
        helper.assertTrue(state.getValue(CatwalkStairsBlock.RAILING_LEFT) && !state.getValue(CatwalkStairsBlock.RAILING_RIGHT),
                "subindo para o norte, oeste é a esquerda");
        helper.setBlock(CENTER, SWBlocks.STEEL_CATWALK_STAIRS.get().defaultBlockState().setValue(CatwalkStairsBlock.FACING, Direction.EAST));
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), 0, 0.3);
        state = helper.getBlockState(CENTER);
        helper.assertTrue(state.getValue(CatwalkStairsBlock.RAILING_RIGHT) && !state.getValue(CatwalkStairsBlock.RAILING_LEFT),
                "subindo para o leste, sul é a direita");
        // degrau de cima na metade de trás: subindo para o leste, a metade leste vai de 0,5 a 0,625
        BlockState east = SWBlocks.STEEL_CATWALK_STAIRS.get().defaultBlockState().setValue(CatwalkStairsBlock.FACING, Direction.EAST);
        var shape = east.getShape(helper.getLevel(), abs);
        helper.assertTrue(shape.max(Direction.Axis.Y) == 0.625, "o degrau de cima termina em 0,625");
        helper.assertTrue(shape.bounds().minX == 0 && shape.bounds().maxX == 1, "os dois degraus cobrem o bloco de ponta a ponta");
        helper.assertTrue(east.getShape(helper.getLevel(), abs).toAabbs().stream().anyMatch(b -> b.minY == 0.5 && b.minX == 0.5),
                "o degrau alto fica do lado leste");
        helper.succeed();
    }
}
