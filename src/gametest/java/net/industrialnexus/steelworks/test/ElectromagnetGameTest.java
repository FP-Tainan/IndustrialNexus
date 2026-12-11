package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.ElectromagnetBlock;
import net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7aq do Steelworks: o eletroímã. Ele fica no meio da arena de 8, virado para o sul: a caixa dele (6 para cada
 * lado) passa só 2,5 blocos da arena, e a vizinha fica a 5 — não puxa os itens das outras provas.
 */
public class ElectromagnetGameTest {
    private static final BlockPos MAGNET = new BlockPos(3, 1, 1);

    private static ElectromagnetBlockEntity magnet(GameTestHelper helper, boolean full) {
        for (int x = 2; x <= 4; x++) for (int z = 0; z <= 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        BlockPos pos = helper.absolutePos(MAGNET);
        helper.getLevel().setBlock(pos, SWBlocks.ELECTROMAGNET.get().defaultBlockState()
                .setValue(ElectromagnetBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        ElectromagnetBlockEntity magnet = (ElectromagnetBlockEntity) helper.getLevel().getBlockEntity(pos);
        if (full) magnet.setStoredEnergy(ElectromagnetBlockEntity.CAPACITY);
        return magnet;
    }

    /** Um item solto, parado e sem espera para apanhar, em cima do chão de pedra. */
    private static ItemEntity item(GameTestHelper helper, Item kind, double x, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, 1.0, z));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(kind));
        item.setDeltaMovement(Vec3.ZERO);
        item.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static double z(GameTestHelper helper, ItemEntity item) {
        return item.getZ() - helper.absoluteVec(Vec3.ZERO).z;
    }

    /** Com energia, puxa o item para a casa da frente, marca-o com a posição dele e gasta de 32 em 32 Flux. */
    @GameTest(maxTicks = 80)
    public void pullsLooseItemsToTheFront(GameTestHelper helper) {
        ElectromagnetBlockEntity magnet = magnet(helper, true);
        ItemEntity item = item(helper, Items.IRON_INGOT, 3.5, 6.5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(z(helper, item) < 3.0, "o item chega à frente do ímã: z = " + z(helper, item)))
                .thenExecute(() -> {
                    helper.assertValueEqual(item.getAttached(ElectromagnetBlockEntity.MAGNET_SOURCE), magnet.getBlockPos().toShortString(), "marca do ímã");
                    long spent = ElectromagnetBlockEntity.CAPACITY - magnet.storedEnergy();
                    helper.assertTrue(spent > 0 && spent % ElectromagnetBlockEntity.CONSUMPTION == 0, "gasta de 32 em 32 Flux: " + spent);
                })
                .thenSucceed();
    }

    /** Sinal de redstone desliga (e nem gasta); a chave de fenda inverte, e aí só o sinal liga. */
    @GameTest(maxTicks = 100)
    public void redstoneStopsItUntilInverted(GameTestHelper helper) {
        ElectromagnetBlockEntity magnet = magnet(helper, true);
        helper.setBlock(new BlockPos(3, 1, 0), Blocks.REDSTONE_BLOCK);
        ItemEntity item = item(helper, Items.IRON_INGOT, 3.5, 6.5);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(z(helper, item) > 6.0, "com sinal fica parado");
                    helper.assertValueEqual(magnet.storedEnergy(), ElectromagnetBlockEntity.CAPACITY, "desligado não gasta");
                    helper.assertTrue(!item.hasAttached(ElectromagnetBlockEntity.MAGNET_SOURCE), "nem marca");
                    magnet.toggleRedstone();
                })
                .thenWaitUntil(() -> helper.assertTrue(z(helper, item) < 3.0, "invertido, o sinal liga"))
                .thenSucceed();
    }

    /** Com menos de 32 Flux, leva o resto e não puxa ({@code extractEnergy} do IE). */
    @GameTest(maxTicks = 40)
    public void tooLittleEnergyIsLost(GameTestHelper helper) {
        ElectromagnetBlockEntity magnet = magnet(helper, false);
        magnet.setStoredEnergy(Voltages.energy(20));
        ItemEntity item = item(helper, Items.IRON_INGOT, 3.5, 6.5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(magnet.storedEnergy(), 0L, "os 20 Flux somem"))
                .thenIdle(10)
                .thenExecute(() -> helper.assertTrue(z(helper, item) > 6.0 && !item.hasAttached(ElectromagnetBlockEntity.MAGNET_SOURCE),
                        "sem os 32 Flux, não puxa"))
                .thenSucceed();
    }

    /** Item marcado por outro ímã, ou ainda sem poder ser apanhado, fica onde está. */
    @GameTest(maxTicks = 80)
    public void skipsItemsOfAnotherMagnetOrWithDelay(GameTestHelper helper) {
        magnet(helper, true);
        ItemEntity other = item(helper, Items.GOLD_INGOT, 2.5, 6.5);
        other.setAttached(ElectromagnetBlockEntity.MAGNET_SOURCE, "99, 99, 99");
        ItemEntity waiting = item(helper, Items.COPPER_INGOT, 4.5, 6.5);
        waiting.setPickUpDelay(1000);
        ItemEntity free = item(helper, Items.IRON_INGOT, 3.5, 7.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(z(helper, free) < 3.0, "o item livre vem"))
                .thenExecute(() -> {
                    helper.assertTrue(z(helper, other) > 6.0, "o do outro ímã fica");
                    helper.assertTrue(z(helper, waiting) > 6.0, "o que ainda não pode ser apanhado fica");
                })
                .thenSucceed();
    }

    /** O item que chega a um bloco da fonte descansa 40 tiques: levado para longe nesse tempo, não volta logo. */
    @GameTest(maxTicks = 140)
    public void restsAfterArriving(GameTestHelper helper) {
        magnet(helper, true);
        ItemEntity item = item(helper, Items.IRON_INGOT, 3.5, 2.5);
        Vec3 far = helper.absoluteVec(new Vec3(3.5, 1.0, 6.5));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(item.getAttachedOrElse(ElectromagnetBlockEntity.MAGNET_LAST_PULLED, 0) > 0, "chegou e foi marcado"))
                .thenExecute(() -> {
                    item.snapTo(far);
                    item.setDeltaMovement(Vec3.ZERO);
                })
                .thenIdle(15)
                .thenExecute(() -> helper.assertTrue(z(helper, item) > 6.0, "descansando, não é puxado"))
                .thenWaitUntil(() -> helper.assertTrue(z(helper, item) < 3.0, "depois do descanso, volta"))
                .thenSucceed();
    }

    /** A energia entra por todos os lados menos a frente; a chave de fenda, agachado, inverte o controle. */
    @GameTest
    public void energySidesAndScrewdriver(GameTestHelper helper) {
        ElectromagnetBlockEntity magnet = magnet(helper, false);
        helper.assertTrue(magnet.node(Direction.SOUTH) == null, "pela frente não entra");
        for (Direction side : new Direction[]{Direction.NORTH, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN}) {
            helper.assertTrue(magnet.node(side) != null, "entra por " + side);
        }
        BlockPos pos = helper.absolutePos(MAGNET);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.snapTo(helper.absoluteVec(new Vec3(3.5, 1, 4.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SWItems.SCREWDRIVER.get()));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(!magnet.redstoneInverted(), "de pé a chave não inverte");
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(magnet.redstoneInverted(), "agachado inverte");
        helper.succeed();
    }
}
