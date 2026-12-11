package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.BlueprintShelfBlock;
import net.industrialnexus.steelworks.block.entity.BlueprintShelfBlockEntity;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bf do Steelworks: a estante de plantas guarda uma planta em cada uma das nove vagas, a vaga é a parte da face
 * que se clica, a mão vazia tira a planta, outra coisa na mão a derruba, só plantas entram, e a estante quebrada cai
 * vazia com as plantas soltas ao lado.
 */
public class BlueprintShelfGameTest {
    private static final double[] THIRDS = { 1 / 6.0, 0.5, 5 / 6.0 };

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    private static ItemStack blueprint(String category) {
        return BlueprintItem.typed(SWItems.BLUEPRINT.get(), category);
    }

    /** A direção absoluta de um passo relativo (a arena pode estar girada). */
    private static Direction absolute(GameTestHelper helper, BlockPos from, BlockPos to) {
        BlockPos d = helper.absolutePos(to).subtract(helper.absolutePos(from));
        return Direction.getNearest(d.getX(), d.getY(), d.getZ(), Direction.NORTH);
    }

    /** Um ponto da face {@code face} (dentro do bloco, de 0 a 1) que cai na vaga {@code slot}. */
    private static Vec3 pointFor(Direction face, int slot) {
        for (double a : THIRDS) {
            for (double b : THIRDS) {
                double edge = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
                Vec3 local = switch (face.getAxis()) {
                    case X -> new Vec3(edge, a, b);
                    case Y -> new Vec3(a, edge, b);
                    case Z -> new Vec3(a, b, edge);
                };
                if (BlueprintShelfBlockEntity.targetedSlot(face, local) == slot) return local;
            }
        }
        throw new IllegalStateException("nenhum ponto da face " + face + " cai na vaga " + slot);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos rel, Direction face, int slot) {
        BlockPos abs = helper.absolutePos(rel);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atLowerCornerOf(abs).add(pointFor(face, slot));
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** Uma estante em pé no meio da arena, de frente para o sul relativo; devolve a direção absoluta da frente. */
    private static Direction shelf(GameTestHelper helper, BlockPos pos) {
        floor(helper);
        Direction front = absolute(helper, pos, pos.south());
        helper.setBlock(pos, SWBlocks.BLUEPRINT_SHELF.get().defaultBlockState().setValue(BlueprintShelfBlock.FACING, front));
        return front;
    }

    /** A conta da vaga do IE: três colunas e três fileiras, lidas de quem olha para a face; em cima, a fileira vai pelo Z. */
    @GameTest(maxTicks = 5)
    public void theSlotIsThePartOfTheFaceClicked(GameTestHelper helper) {
        helper.assertValueEqual(0, BlueprintShelfBlockEntity.targetedSlot(Direction.SOUTH, new Vec3(0.1, 0.9, 1)), "sul, em cima à esquerda");
        helper.assertValueEqual(2, BlueprintShelfBlockEntity.targetedSlot(Direction.NORTH, new Vec3(0.1, 0.9, 0)), "norte: o X corre ao contrário");
        helper.assertValueEqual(4, BlueprintShelfBlockEntity.targetedSlot(Direction.EAST, new Vec3(1, 0.5, 0.5)), "o meio é a vaga 4");
        helper.assertValueEqual(6, BlueprintShelfBlockEntity.targetedSlot(Direction.WEST, new Vec3(0, 0.1, 0.1)), "oeste, embaixo à esquerda");
        helper.assertValueEqual(8, BlueprintShelfBlockEntity.targetedSlot(Direction.UP, new Vec3(0.1, 1, 0.1)), "em cima: a fileira é o Z");
        helper.assertValueEqual(2, BlueprintShelfBlockEntity.targetedSlot(Direction.UP, new Vec3(0.1, 1, 0.9)), "em cima, do outro lado");
        helper.assertValueEqual(8, BlueprintShelfBlockEntity.targetedSlot(Direction.SOUTH, new Vec3(1.0, 0.0, 1)), "a borda fica na última vaga");
        helper.succeed();
    }

    /** A planta guardada vai para a vaga clicada e acende a parte dela no modelo; a mão vazia a traz de volta. */
    @GameTest(maxTicks = 20)
    public void aBlueprintGoesInAndComesBack(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        Direction front = shelf(helper, pos);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, blueprint("molds"), pos, front, 7);
        BlueprintShelfBlockEntity shelf = helper.getBlockEntity(pos, BlueprintShelfBlockEntity.class);
        helper.assertValueEqual("molds", BlueprintItem.category(shelf.slot(7)), "a planta na vaga 7");
        helper.assertTrue(helper.getBlockState(pos).getValue(BlueprintShelfBlock.FILLED[7]), "a vaga 7 aparece cheia");
        for (int i = 0; i < BlueprintShelfBlockEntity.SLOTS; i++) {
            if (i != 7) helper.assertTrue(shelf.slot(i).isEmpty() && !helper.getBlockState(pos).getValue(BlueprintShelfBlock.FILLED[i]), "só a vaga 7");
        }
        click(helper, player, ItemStack.EMPTY, pos, front, 7);
        helper.assertValueEqual("molds", BlueprintItem.category(player.getMainHandItem()), "a planta voltou para a mão");
        helper.assertTrue(shelf.slot(7).isEmpty() && !helper.getBlockState(pos).getValue(BlueprintShelfBlock.FILLED[7]), "a vaga 7 vazia de novo");
        helper.succeed();
    }

    /** Com outra coisa na mão, a planta da vaga cai no chão; numa vaga vazia, só planta entra. */
    @GameTest(maxTicks = 20)
    public void otherThingsDropItAndDoNotGoIn(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        Direction front = shelf(helper, pos);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // o jogador de mentira nasce no ponto de nascimento do mundo, com os das outras provas: vem para a frente da estante
        BlockPos stand = pos.south(2);
        player.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(stand)));
        click(helper, player, blueprint("components"), pos, front, 0);
        click(helper, player, new ItemStack(Items.PAPER), pos, front, 0);
        BlueprintShelfBlockEntity shelf = helper.getBlockEntity(pos, BlueprintShelfBlockEntity.class);
        helper.assertTrue(shelf.slot(0).isEmpty(), "a vaga 0 esvaziou");
        helper.assertTrue(player.getMainHandItem().is(Items.PAPER), "o papel ficou na mão");
        var dropped = helper.getEntities(EntityTypes.ITEM, stand, 1.5).stream()
                .filter(item -> "components".equals(BlueprintItem.category(item.getItem()))).toList();
        helper.assertValueEqual(1, dropped.size(), "a planta caiu aos pés de quem clicou");
        dropped.forEach(ItemEntity::discard);
        click(helper, player, new ItemStack(Items.PAPER), pos, front, 3);
        helper.assertTrue(shelf.slot(3).isEmpty() && !helper.getBlockState(pos).getValue(BlueprintShelfBlock.FILLED[3]), "papel não entra");
        helper.succeed();
    }

    /** Quebrada, a estante cai vazia e as plantas caem soltas ({@code drop_inv} mais o bloco). */
    @GameTest(maxTicks = 20)
    public void brokenItDropsItselfAndTheBlueprints(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        shelf(helper, pos);
        BlueprintShelfBlockEntity shelf = helper.getBlockEntity(pos, BlueprintShelfBlockEntity.class);
        shelf.put(1, blueprint("molds"));
        shelf.put(5, blueprint("warning_sign"));
        helper.assertTrue(helper.getBlockState(pos).getValue(BlueprintShelfBlock.FILLED[5]), "a vaga 5 aparece cheia");
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        var items = helper.getEntities(EntityTypes.ITEM, pos, 2);
        long shelves = items.stream().filter(item -> item.getItem().is(SWBlocks.BLUEPRINT_SHELF.get().asItem())).count();
        long plans = items.stream().map(ItemEntity::getItem).filter(stack -> stack.is(SWItems.BLUEPRINT.get())).count();
        helper.assertValueEqual(1L, shelves, "uma estante");
        helper.assertValueEqual(2L, plans, "as duas plantas soltas");
        helper.assertTrue(items.stream().filter(item -> item.getItem().is(SWBlocks.BLUEPRINT_SHELF.get().asItem()))
                .allMatch(item -> item.getItem().get(net.minecraft.core.component.DataComponents.CONTAINER) == null), "a estante cai vazia");
        items.forEach(ItemEntity::discard);
        helper.succeed();
    }

    /** Posta olhando para baixo, fica deitada para cima; agachado, fica de costas para quem põe. */
    @GameTest(maxTicks = 20)
    public void itFacesWhoPlacesIt(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos ground = new BlockPos(1, 1, 1);
        BlockPos abs = helper.absolutePos(ground);
        player.setXRot(90);
        ItemStack stack = new ItemStack(SWBlocks.BLUEPRINT_SHELF.get().asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
        helper.assertValueEqual(Direction.UP, helper.getBlockState(ground.above()).getValue(BlueprintShelfBlock.FACING), "olhando para baixo, deitada");
        BlockPos other = new BlockPos(3, 1, 3);
        BlockPos otherAbs = helper.absolutePos(other);
        player.setShiftKeyDown(true);
        ItemStack second = new ItemStack(SWBlocks.BLUEPRINT_SHELF.get().asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, second);
        player.gameMode.useItemOn(player, helper.getLevel(), second, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(otherAbs).add(0, 0.5, 0), Direction.UP, otherAbs, false));
        helper.assertValueEqual(Direction.DOWN, helper.getBlockState(other.above()).getValue(BlueprintShelfBlock.FACING), "agachado, de costas");
        helper.succeed();
    }
}
