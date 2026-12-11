package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.BalloonBlockEntity;
import net.industrialnexus.steelworks.item.BalloonItem;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bk do Steelworks: o balão do IE ilumina, amortece a queda, estoura com uma flecha, toma tinta na parte
 * clicada, troca as faixas com o martelo, volta para a mão agachado, só prende fio estrutural e, como item, sobe a
 * altura em que vai ser posto.
 */
public class BalloonGameTest {
    /** Clica com {@code stack} na face {@code face} (absoluta) do bloco {@code abs}, no ponto {@code local} dele. */
    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Direction face, Vec3 local) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atLowerCornerOf(abs).add(local), face, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** Ilumina 13, e um porco que cai seis blocos em cima dele não se machuca. */
    @GameTest(maxTicks = 60)
    public void itGlowsAndCushionsFalls(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, SWBlocks.BALLOON.get());
        helper.assertValueEqual(13, helper.getBlockState(pos).getLightEmission(), "a luz do balão");
        Pig pig = helper.spawn(EntityTypes.PIG, pos.above(6));
        helper.succeedWhen(() -> {
            if (!pig.onGround()) helper.fail("o porco ainda está caindo");
            helper.assertValueEqual(pig.getMaxHealth(), pig.getHealth(), "a vida do porco");
            pig.discard();
        });
    }

    /** Uma flecha que o acerta estoura o balão, sem deixar nada. */
    @GameTest(maxTicks = 80)
    public void anArrowPopsIt(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, SWBlocks.BALLOON.get());
        Arrow arrow = helper.spawn(EntityTypes.ARROW, pos.above(3));
        arrow.setDeltaMovement(0, -1.5, 0);
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(SWBlocks.BALLOON.get(), pos);
            helper.assertTrue(helper.getEntities(EntityTypes.ITEM, pos, 2).stream()
                    .noneMatch(item -> item.getItem().is(SWBlocks.BALLOON.get().asItem())), "o balão estourado não cai como item");
            arrow.discard();
        });
    }

    /** A tinta pinta a parte clicada: o meio do lado é a 0, a ponta a 1; a mesma cor de novo não faz nada. */
    @GameTest(maxTicks = 20)
    public void dyePaintsTheClickedPart(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, SWBlocks.BALLOON.get());
        BlockPos abs = helper.absolutePos(pos);
        BalloonBlockEntity balloon = helper.getBlockEntity(pos, BalloonBlockEntity.class);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, new ItemStack(Items.DYE.red()), abs, Direction.NORTH, new Vec3(0.5, 0.5, 0.125));
        helper.assertValueEqual(DyeColor.RED, balloon.colour(0), "o meio do lado norte");
        click(helper, player, new ItemStack(Items.DYE.blue()), abs, Direction.NORTH, new Vec3(0.2, 0.5, 0.125));
        helper.assertValueEqual(DyeColor.BLUE, balloon.colour(1), "a ponta do lado norte");
        helper.assertValueEqual(DyeColor.RED, balloon.colour(0), "o meio continua vermelho");
        // em pé: o grupo balloonA_B toma a cor da parte A
        helper.assertValueEqual(0xFF000000 | ChannelColors.diffuse(DyeColor.RED), balloon.tint(1), "o grupo balloon0_1, faixas em pé");
        helper.assertValueEqual(0xFF000000 | ChannelColors.diffuse(DyeColor.BLUE), balloon.tint(2), "o grupo balloon1_0, faixas em pé");
        helper.succeed();
    }

    /** O martelo troca as faixas, de pé ou agachado; deitadas, o grupo toma a cor do segundo número. */
    @GameTest(maxTicks = 20)
    public void theHammerTogglesTheStripes(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, SWBlocks.BALLOON.get());
        BlockPos abs = helper.absolutePos(pos);
        BalloonBlockEntity balloon = helper.getBlockEntity(pos, BalloonBlockEntity.class);
        balloon.dye(0, DyeColor.RED);
        balloon.dye(1, DyeColor.BLUE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), abs, Direction.UP, new Vec3(0.5, 0.9375, 0.5));
        helper.assertValueEqual(1, balloon.style(), "faixas deitadas");
        helper.assertValueEqual(0xFF000000 | ChannelColors.diffuse(DyeColor.BLUE), balloon.tint(1), "o grupo balloon0_1, faixas deitadas");
        helper.assertValueEqual(0xFF000000 | ChannelColors.diffuse(DyeColor.RED), balloon.tint(2), "o grupo balloon1_0, faixas deitadas");
        // nas deitadas, a faixa de 9 a 12 px do lado é a parte 1
        helper.assertValueEqual(1, balloon.targetPart(Direction.EAST, new Vec3(0.9, 0.65, 0.5)), "a faixa do lado");
        helper.assertValueEqual(0, balloon.targetPart(Direction.EAST, new Vec3(0.9, 0.3, 0.5)), "fora da faixa");
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), abs, Direction.UP, new Vec3(0.5, 0.9375, 0.5));
        helper.assertValueEqual(0, balloon.style(), "agachado, de volta às faixas em pé");
        helper.succeed();
    }

    /** Agachado e de mão vazia, o balão sai e cai aos pés de quem clicou. */
    @GameTest(maxTicks = 20)
    public void sneakingEmptyHandedPicksItUp(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, SWBlocks.BALLOON.get());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(pos.south(2))));
        player.setShiftKeyDown(true);
        click(helper, player, ItemStack.EMPTY, helper.absolutePos(pos), Direction.UP, new Vec3(0.5, 0.9375, 0.5));
        helper.assertBlockNotPresent(SWBlocks.BALLOON.get(), pos);
        var items = helper.getEntities(EntityTypes.ITEM, pos.south(2), 1.5);
        helper.assertTrue(items.stream().anyMatch(item -> item.getItem().is(SWBlocks.BALLOON.get().asItem())), "o balão aos pés: " + items);
        items.forEach(ItemEntity::discard);
        helper.succeed();
    }

    /** Só corda e cabo de aço; o fio sai de baixo, no meio quando desce íngreme e para o lado quando vai longe. */
    @GameTest(maxTicks = 20)
    public void onlyStructuralWires(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 3, 2);
        helper.setBlock(pos, SWBlocks.BALLOON.get());
        BlockPos abs = helper.absolutePos(pos);
        BalloonBlockEntity balloon = helper.getBlockEntity(pos, BalloonBlockEntity.class);
        ConnectionPoint here = new ConnectionPoint(abs, 0);
        helper.assertTrue(balloon.canConnect(here, WireType.ROPE, 3), "corda sim");
        helper.assertTrue(balloon.canConnect(here, WireType.STRUCTURAL_STEEL, 0), "cabo de aço sim");
        helper.assertTrue(!balloon.canConnect(here, WireType.COPPER, 0), "cobre não");
        Vec3 below = balloon.connectionOffset(here, new ConnectionPoint(abs.below(3).east(), 0), WireType.ROPE);
        helper.assertValueEqual(new Vec3(0.5, 0.09375, 0.5), below, "descendo íngreme");
        Vec3 east = balloon.connectionOffset(here, new ConnectionPoint(abs.east(10).below(), 0), WireType.ROPE);
        helper.assertValueEqual(new Vec3(0.78125, 0.09375, 0.5), east, "indo longe para o leste");
        helper.succeed();
    }

    /** Agachado, o item sobe a altura (e o nome mostra); posto num bloco, fica essa altura acima; no ar, à frente dos olhos. */
    @GameTest(maxTicks = 20)
    public void theItemRaisesWhereItGoes(GameTestHelper helper) {
        BlockPos floor = new BlockPos(1, 1, 1);
        helper.setBlock(floor, Blocks.STONE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack stack = new ItemStack(SWBlocks.BALLOON.get().asItem(), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(2, BalloonItem.offset(stack), "duas vezes agachado");
        helper.assertTrue(stack.getHoverName().getString().endsWith("(+2)"), "o nome mostra a altura: " + stack.getHoverName().getString());
        player.setShiftKeyDown(false);
        click(helper, player, stack, helper.absolutePos(floor), Direction.UP, new Vec3(0.5, 1.0, 0.5));
        helper.assertBlockPresent(SWBlocks.BALLOON.get(), floor.above(3));
        helper.assertBlockNotPresent(SWBlocks.BALLOON.get(), floor.above());
        // no ar: um bloco à frente dos olhos, mais a altura
        ItemStack loose = new ItemStack(SWBlocks.BALLOON.get().asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, loose);
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 1, 2)));
        player.snapTo(stand.x, stand.y, stand.z, 0, 0);
        BlockPos front = BlockPos.containing(player.getEyePosition().add(player.getLookAngle()));
        loose.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(helper.getLevel().getBlockState(front).is(SWBlocks.BALLOON.get()), "o balão no ar à frente: " + front);
        helper.succeed();
    }
}
