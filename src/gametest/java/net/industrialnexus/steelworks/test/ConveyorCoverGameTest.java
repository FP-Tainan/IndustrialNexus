package net.industrialnexus.steelworks.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlockEntity;
import net.industrialnexus.steelworks.block.conveyor.ConveyorCovers;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fatia 7bm do Steelworks: a tampa das esteiras ({@code ConveyorBase.handleCoverInteraction}). Andaime de aço ou de
 * alumínio, o de madeira tratada e vidro viram tampa; trocar larga a velha para o jogador; shift com a mão vazia tira.
 * Coberta, a esteira colide por cima, os itens que passam não podem ser pegos e a esteira quebrada devolve a tampa.
 */
public class ConveyorCoverGameTest {
    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atLowerCornerOf(abs).add(0.5, 0.125, 0.5), Direction.UP, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    private static Block steelScaffolding() {
        return SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
    }

    /** Os itens soltos perto do jogador com aquele bloco (a tampa velha, largada para ele). */
    private static List<ItemEntity> dropped(GameTestHelper helper, ServerPlayer player, Block block) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2.0), e -> e.getItem().is(block.asItem()));
    }

    /** O andaime vira tampa; o vidro troca, e o andaime cai para o jogador; shift com a mão vazia tira o vidro. */
    @GameTest(maxTicks = 20)
    public void scaffoldingAndGlassCover(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, SWBlocks.CONVEYOR_BASIC.get());
        ConveyorBlockEntity belt = helper.getBlockEntity(pos, ConveyorBlockEntity.class);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack scaffolding = new ItemStack(steelScaffolding(), 4);
        click(helper, player, scaffolding, pos);
        helper.assertValueEqual(steelScaffolding(), belt.cover(), "a tampa depois do andaime");
        helper.assertValueEqual(true, helper.getBlockState(pos).getValue(ConveyorBlock.COVERED), "coberta depois do andaime");
        helper.assertValueEqual(4, scaffolding.getCount(), "no criativo o andaime não se gasta");
        // conta-se a diferença: a arena do lado pode ter andaime solto perto
        int scaffoldingBefore = dropped(helper, player, steelScaffolding()).size();
        click(helper, player, new ItemStack(Blocks.GLASS), pos);
        helper.assertValueEqual(Blocks.GLASS, belt.cover(), "a tampa depois do vidro");
        helper.assertValueEqual(scaffoldingBefore + 1, dropped(helper, player, steelScaffolding()).size(), "o andaime largado para o jogador");
        int glassBefore = dropped(helper, player, Blocks.GLASS).size();
        player.setShiftKeyDown(true);
        click(helper, player, ItemStack.EMPTY, pos);
        helper.assertValueEqual(Blocks.AIR, belt.cover(), "sem tampa depois do shift com a mão vazia");
        helper.assertValueEqual(false, helper.getBlockState(pos).getValue(ConveyorBlock.COVERED), "descoberta");
        helper.assertValueEqual(glassBefore + 1, dropped(helper, player, Blocks.GLASS).size(), "o vidro largado para o jogador");
        helper.succeed();
    }

    /** A de redstone não aceita tampa ({@code acceptsCovers}); pedra não serve de tampa em nenhuma. */
    @GameTest(maxTicks = 20)
    public void onlyValidCovers(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos redstone = new BlockPos(1, 1, 2), basic = new BlockPos(3, 1, 2);
        helper.setBlock(redstone, SWBlocks.CONVEYOR_REDSTONE.get());
        helper.setBlock(basic, SWBlocks.CONVEYOR_BASIC.get());
        click(helper, player, new ItemStack(steelScaffolding()), redstone);
        helper.assertValueEqual(Blocks.AIR, helper.getBlockEntity(redstone, ConveyorBlockEntity.class).cover(), "a de redstone sem tampa");
        click(helper, player, new ItemStack(Blocks.STONE), basic);
        helper.assertValueEqual(Blocks.AIR, helper.getBlockEntity(basic, ConveyorBlockEntity.class).cover(), "pedra não é tampa");
        for (Block cover : List.of(SWBlocks.SCAFFOLDING.get("aluminum_scaffolding_grate").get(), SWBlocks.TREATED_SCAFFOLD.get(),
                Blocks.STAINED_GLASS.lime(), SWBlocks.SCAFFOLDING.get("steel_scaffolding_treated").get())) {
            helper.assertTrue(ConveyorCovers.isValid(cover), "serve de tampa: " + cover);
        }
        helper.assertTrue(!ConveyorCovers.isValid(Blocks.STONE), "pedra não serve de tampa");
        helper.succeed();
    }

    /** Coberta, colide na laje de cima e mira-se o bloco inteiro; na rampa, as caixas sobem até 2 blocos. */
    @GameTest(maxTicks = 20)
    public void coveredShapes(GameTestHelper helper) {
        BlockState flat = SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(ConveyorBlock.COVERED, true);
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        VoxelShape collision = flat.getCollisionShape(helper.getLevel(), pos, CollisionContext.empty());
        helper.assertValueEqual(1.0, collision.max(Direction.Axis.Y), "a colisão da deitada coberta vai até o topo");
        helper.assertTrue(collision.toAabbs().stream().anyMatch(box -> box.minY == 0.75), "a laje de cima");
        helper.assertValueEqual(new AABB(0, 0, 0, 1, 1, 1), flat.getShape(helper.getLevel(), pos).bounds(), "mira o bloco inteiro");
        BlockState up = flat.setValue(ConveyorBlock.SLOPE, ConveyorBlock.Slope.UP);
        helper.assertValueEqual(2.0, up.getCollisionShape(helper.getLevel(), pos, CollisionContext.empty()).max(Direction.Axis.Y), "a rampa coberta sobe a 2");
        BlockState vertical = SWBlocks.CONVEYOR_VERTICAL.get().defaultBlockState().setValue(ConveyorBlock.COVERED, true);
        helper.assertValueEqual(new AABB(0, 0, 0, 1, 1, 1), vertical.getShape(helper.getLevel(), pos).bounds(), "a vertical coberta é um tubo");
        helper.succeed();
    }

    /** Posta de um item com tampa, nasce coberta; quebrada, o item volta com a tampa. */
    @GameTest(maxTicks = 20)
    public void theCoverTravelsWithTheItem(GameTestHelper helper) {
        BlockPos floor = new BlockPos(2, 0, 2);
        BlockPos pos = floor.above();
        // o chão da arena é ar: sem a pedra, o clique troca o próprio ar pela esteira
        helper.setBlock(floor, Blocks.STONE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // longe do lugar da esteira: a coberta colide e não se põe onde o jogador está
        Vec3 away = helper.absoluteVec(new Vec3(0.5, 1.0, 0.5));
        player.setPos(away.x, away.y, away.z);
        ItemStack covered = ConveyorCovers.covered(SWBlocks.CONVEYOR_VERTICAL.get(), steelScaffolding());
        player.setItemInHand(InteractionHand.MAIN_HAND, covered);
        BlockPos absFloor = helper.absolutePos(floor);
        player.gameMode.useItemOn(player, helper.getLevel(), covered, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atLowerCornerOf(absFloor).add(0.5, 1.0, 0.5), Direction.UP, absFloor, false));
        helper.assertBlockPresent(SWBlocks.CONVEYOR_VERTICAL.get(), pos);
        helper.assertValueEqual(true, helper.getBlockState(pos).getValue(ConveyorBlock.COVERED), "nasce coberta");
        helper.assertValueEqual(steelScaffolding(), helper.getBlockEntity(pos, ConveyorBlockEntity.class).cover(), "a tampa do item");
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        AABB around = new AABB(helper.absolutePos(pos)).inflate(1.0);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, around, e -> e.getItem().is(SWBlocks.CONVEYOR_VERTICAL.get().asItem()));
        helper.assertValueEqual(1, drops.size(), "a esteira quebrada");
        helper.assertValueEqual(steelScaffolding(), drops.getFirst().getItem().get(SWComponents.CONVEYOR_COVER.get()), "a tampa no item devolvido");
        helper.succeed();
    }

    /** Na coberta, o item que passa e o que chega pelo cano esperam 10 tiques para ser pegos; na descoberta, não. */
    @GameTest(maxTicks = 40)
    public void coveredItemsCannotBePickedUp(GameTestHelper helper) {
        BlockPos covered = new BlockPos(1, 1, 2), open = new BlockPos(3, 1, 2);
        helper.setBlock(covered, SWBlocks.CONVEYOR_BASIC.get());
        helper.setBlock(open, SWBlocks.CONVEYOR_BASIC.get());
        helper.getBlockEntity(covered, ConveyorBlockEntity.class).setCover(Blocks.GLASS);
        ItemEntity onCovered = helper.spawnItem(Items.IRON_INGOT, Vec3.atLowerCornerOf(covered).add(0.5, 0.15, 0.5));
        ItemEntity onOpen = helper.spawnItem(Items.GOLD_INGOT, Vec3.atLowerCornerOf(open).add(0.5, 0.15, 0.5));
        onCovered.setNoPickUpDelay();
        onOpen.setNoPickUpDelay();
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(covered), Direction.UP);
        helper.assertTrue(storage != null, "a esteira aceita itens");
        try (Transaction transaction = Transaction.openOuter()) {
            storage.insert(ItemVariant.of(Items.COPPER_INGOT), 1, transaction);
            transaction.commit();
        }
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(onCovered.hasPickUpDelay(), "o item na coberta espera");
            helper.assertTrue(!onOpen.hasPickUpDelay(), "o item na descoberta não espera");
            List<ItemEntity> deployed = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(covered)),
                    e -> e.getItem().is(Items.COPPER_INGOT));
            helper.assertValueEqual(1, deployed.size(), "o item posto pelo cano");
            helper.assertTrue(deployed.getFirst().hasPickUpDelay(), "o item posto pelo cano espera");
            helper.succeed();
        });
    }
}
