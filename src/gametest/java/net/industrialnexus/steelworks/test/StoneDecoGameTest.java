package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.deco.HorizontalFacingBlock;
import net.industrialnexus.steelworks.block.deco.VerticalFacingBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7ay do Steelworks: a decoração de pedra. O concreto com chumbo barra o teleporte (pérola, fruta do coro), o
 * comum não; as lâminas de concreto têm 1, 4 e 12 pixels; o vidro de escória corta oito níveis de luz; o cascalho de
 * escória cai; o cunhal vira para quem o põe e o peitoril para a face clicada.
 */
public class StoneDecoGameTest {
    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos rel, Direction face, double up) {
        BlockPos abs = helper.absolutePos(rel);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(abs).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5)).add(0, up, 0);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** Da frente do porco até o outro lado de um muro: o comum não barra, o com chumbo barra; do mesmo lado, nada. */
    @GameTest(maxTicks = 20)
    public void leadedConcreteCutsTheLine(GameTestHelper helper) {
        floor(helper);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 2, 3));
        Vec3 behind = helper.absoluteVec(new Vec3(5.5, 2.5, 3.5));
        Vec3 near = helper.absoluteVec(new Vec3(2.5, 2.5, 3.5));
        for (int y = 2; y <= 3; y++) helper.setBlock(new BlockPos(3, y, 3), SWBlocks.CONCRETE.get());
        helper.assertFalse(SpawnInterdiction.leadedBetween(pig, behind), "concreto comum não deveria barrar");
        for (int y = 2; y <= 3; y++) helper.setBlock(new BlockPos(3, y, 3), SWBlocks.CONCRETE_LEADED.get());
        helper.assertTrue(SpawnInterdiction.leadedBetween(pig, behind), "o concreto com chumbo deveria barrar");
        helper.assertFalse(SpawnInterdiction.leadedBetween(pig, near), "do mesmo lado do muro nada barra");
        helper.succeed();
    }

    /** Fechado numa caixa de concreto com chumbo, o porco come a fruta do coro e não sai do lugar. */
    @GameTest(maxTicks = 20)
    public void chorusFruitStaysInALeadedBox(GameTestHelper helper) {
        BlockPos inside = new BlockPos(3, 2, 3);
        for (int x = 2; x <= 4; x++) for (int y = 1; y <= 3; y++) for (int z = 2; z <= 4; z++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!pos.equals(inside)) helper.setBlock(pos, SWBlocks.CONCRETE_LEADED.get());
        }
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, inside);
        boolean moved = new TeleportRandomlyConsumeEffect().apply(helper.getLevel(), new ItemStack(Items.CHORUS_FRUIT), pig);
        helper.assertFalse(moved, "a fruta não deveria teleportar através do chumbo");
        helper.assertValueEqual(helper.absolutePos(inside), pig.blockPosition(), "o porco deveria ficar na caixa");
        helper.succeed();
    }

    /** A pérola do Fim cai do outro lado de um muro: o comum deixa o jogador ir, o com chumbo não. */
    @GameTest(maxTicks = 100)
    public void enderPearlThroughConcrete(GameTestHelper helper) {
        pearlTest(helper, SWBlocks.CONCRETE.get(), true);
    }

    @GameTest(maxTicks = 100)
    public void enderPearlStopsAtLeadedConcrete(GameTestHelper helper) {
        pearlTest(helper, SWBlocks.CONCRETE_LEADED.get(), false);
    }

    private static void pearlTest(GameTestHelper helper, Block wall, boolean arrives) {
        floor(helper);
        for (int y = 2; y <= 4; y++) helper.setBlock(new BlockPos(3, y, 3), wall);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 start = helper.absoluteVec(new Vec3(1.5, 2.0, 3.5));
        player.snapTo(start.x, start.y, start.z, 0.0F, 0.0F);
        ThrownEnderpearl pearl = new ThrownEnderpearl(helper.getLevel(), player, new ItemStack(Items.ENDER_PEARL));
        Vec3 drop = helper.absoluteVec(new Vec3(5.5, 3.0, 3.5));
        pearl.setPos(drop);
        pearl.setDeltaMovement(0.0, -0.5, 0.0);
        helper.getLevel().addFreshEntity(pearl);
        helper.succeedWhen(() -> {
            helper.assertTrue(pearl.isRemoved(), "a pérola ainda não caiu");
            double side = helper.relativeVec(player.position()).x;
            if (arrives) helper.assertTrue(side > 4.0, "o jogador deveria ter ido até a pérola: x " + side);
            else helper.assertTrue(side < 3.0, "o jogador não deveria passar pelo chumbo: x " + side);
        });
    }

    /** As lâminas de concreto ({@code PartialConcreteBlock}): a chapa tem 1 pixel, o painel 4, o pedaço 12. */
    @GameTest(maxTicks = 20)
    public void concreteSlicesHaveTheirHeight(GameTestHelper helper) {
        int[][] slices = {{1, 0}, {4, 1}, {12, 2}};
        Block[] blocks = {SWBlocks.CONCRETE_SHEET.get(), SWBlocks.CONCRETE_QUARTER.get(), SWBlocks.CONCRETE_THREE_QUARTER.get()};
        for (int[] slice : slices) {
            BlockPos pos = new BlockPos(1 + slice[1] * 2, 2, 2);
            helper.setBlock(pos, blocks[slice[1]]);
            double top = helper.getBlockState(pos).getCollisionShape(helper.getLevel(), helper.absolutePos(pos)).max(Direction.Axis.Y);
            helper.assertTrue(Math.abs(top - slice[0] / 16.0) < 1e-6, blocks[slice[1]] + " deveria ter " + slice[0] + " px: " + top);
        }
        helper.succeed();
    }

    /** O vidro de escória ({@code setLightOpacity(8)}) corta oito níveis de luz, mas deixa a luz do céu descer. */
    @GameTest(maxTicks = 20)
    public void slagGlassDampensLight(GameTestHelper helper) {
        BlockState glass = SWBlocks.SLAG_GLASS.get().defaultBlockState();
        helper.assertValueEqual(8, glass.getLightDampening(), "o vidro de escória deveria cortar oito níveis");
        helper.assertTrue(glass.propagatesSkylightDown(), "a luz do céu deveria descer");
        helper.succeed();
    }

    /** O cascalho de escória cai como o cascalho. */
    @GameTest(maxTicks = 60)
    public void slagGravelFalls(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(new BlockPos(3, 5, 3), SWBlocks.SLAG_GRAVEL.get());
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(SWBlocks.SLAG_GRAVEL.get(), new BlockPos(3, 2, 3));
            helper.assertBlockNotPresent(SWBlocks.SLAG_GRAVEL.get(), new BlockPos(3, 5, 3));
        });
    }

    /**
     * O cunhal vira para quem o põe; o peitoril clicado em cima fica para cima e embaixo para baixo. De lado, o IE
     * compara a altura do clique no mundo com 0,5 (não a do bloco): acima dela, para baixo.
     */
    @GameTest(maxTicks = 20)
    public void quoinAndSillFacing(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = helper.absoluteVec(new Vec3(3.5, 2.0, 0.5));
        player.snapTo(stand.x, stand.y, stand.z, 30.0F, 0.0F);
        click(helper, player, new ItemStack(SWBlocks.CLINKER_BRICK_QUOIN.get()), new BlockPos(1, 1, 1), Direction.UP, 0.0);
        helper.assertBlockProperty(new BlockPos(1, 2, 1), HorizontalFacingBlock.FACING, player.getDirection().getOpposite());

        click(helper, player, new ItemStack(SWBlocks.CLINKER_BRICK_SILL.get()), new BlockPos(3, 1, 3), Direction.UP, 0.0);
        helper.assertBlockProperty(new BlockPos(3, 2, 3), VerticalFacingBlock.FACING, Direction.UP);

        helper.setBlock(new BlockPos(5, 4, 5), Blocks.STONE);
        click(helper, player, new ItemStack(SWBlocks.CLINKER_BRICK_SILL.get()), new BlockPos(5, 4, 5), Direction.DOWN, 0.0);
        helper.assertBlockProperty(new BlockPos(5, 3, 5), VerticalFacingBlock.FACING, Direction.DOWN);

        helper.setBlock(new BlockPos(1, 2, 5), Blocks.STONE);
        BlockPos side = new BlockPos(1, 2, 5);
        Direction east = Direction.EAST;
        click(helper, player, new ItemStack(SWBlocks.CLINKER_BRICK_SILL.get()), side, east, -0.25);
        double clickY = Vec3.atCenterOf(helper.absolutePos(side)).y - 0.25;
        // a casa ao lado no mundo (a arena pode estar girada): lida direto do nível
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(side).relative(east));
        helper.assertTrue(placed.is(SWBlocks.CLINKER_BRICK_SILL.get()), "o peitoril deveria estar ao lado: " + placed);
        helper.assertValueEqual(clickY < 0.5 ? Direction.UP : Direction.DOWN, placed.getValue(VerticalFacingBlock.FACING), "o peitoril clicado de lado");
        helper.succeed();
    }
}
