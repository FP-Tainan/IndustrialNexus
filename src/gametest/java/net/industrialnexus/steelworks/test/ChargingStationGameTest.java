package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.content.item.EnergyItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.ic2.registry.IC2AutoItems;
import net.industrialnexus.steelworks.block.ChargingStationBlock;
import net.industrialnexus.steelworks.block.entity.ChargingStationBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Fatia 7ap do Steelworks: a estação de carga. */
public class ChargingStationGameTest {
    private static final BlockPos STATION = new BlockPos(1, 1, 1);

    private static ChargingStationBlockEntity station(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(STATION);
        helper.getLevel().setBlock(pos, SWBlocks.CHARGING_STATION.get().defaultBlockState()
                .setValue(ChargingStationBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        return (ChargingStationBlockEntity) helper.getLevel().getBlockEntity(pos);
    }

    private static ItemStack battery() {
        return new ItemStack(IC2AutoItems.RE_BATTERY.get());
    }

    private static long capacity(ItemStack stack) {
        return ((EnergyItem) stack.getItem()).energyCapacity(stack);
    }

    /** Cheia e sem nada entrando, põe 256 Flux por tique na bateria; a energia só muda de lugar. */
    @GameTest(maxTicks = 20)
    public void chargesTheItemInside(GameTestHelper helper) {
        ChargingStationBlockEntity station = station(helper);
        station.setStoredEnergy(ChargingStationBlockEntity.CAPACITY);
        station.inventory().setItem(0, battery());
        helper.runAfterDelay(10, () -> {
            long inItem = EnergyItems.getStored(station.item());
            helper.assertTrue(inItem > 0 && inItem % ChargingStationBlockEntity.CONSUMPTION == 0,
                    "a bateria recebe de 256 em 256 Flux: " + inItem);
            helper.assertValueEqual(station.storedEnergy() + inItem, ChargingStationBlockEntity.CAPACITY, "energia perdida ou criada");
            helper.succeed();
        });
    }

    /** Esvaziou, para de carregar; só volta com 95% guardados. */
    @GameTest(maxTicks = 20)
    public void waitsForNinetyFivePercent(GameTestHelper helper) {
        ChargingStationBlockEntity station = station(helper);
        station.inventory().setItem(0, battery());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!station.charging(), "sem energia, para de carregar"))
                .thenExecute(() -> station.setStoredEnergy((long) (ChargingStationBlockEntity.CAPACITY * 0.9)))
                .thenIdle(2)
                .thenExecute(() -> helper.assertTrue(!station.charging(), "com 90% ainda espera"))
                .thenExecute(() -> station.setStoredEnergy(ChargingStationBlockEntity.CAPACITY))
                .thenWaitUntil(() -> helper.assertTrue(station.charging(), "cheia, volta a carregar"))
                .thenSucceed();
    }

    /**
     * Com a bateria na mão, o clique a põe dentro (e a mão fica com o que estava lá); com outra coisa na mão, a bateria
     * sai para o jogador.
     */
    @GameTest
    public void clickSwapsAndGivesBack(GameTestHelper helper) {
        ChargingStationBlockEntity station = station(helper);
        BlockPos pos = helper.absolutePos(STATION);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 3.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, battery());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(station.item().is(IC2AutoItems.RE_BATTERY.get()) && player.getMainHandItem().isEmpty(), "a bateria entra e a mão fica vazia");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(station.item().isEmpty(), "com um graveto na mão, a bateria sai");
        helper.assertTrue(player.getMainHandItem().is(Items.STICK), "o graveto fica na mão");
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(2),
                e -> e.getItem().is(IC2AutoItems.RE_BATTERY.get())).isEmpty(), "a bateria cai junto do jogador");
        helper.succeed();
    }

    /** O comparador lê a fração de carga: a bateria pela metade dá 7. */
    @GameTest(maxTicks = 60)
    public void comparatorReadsTheCharge(GameTestHelper helper) {
        ChargingStationBlockEntity station = station(helper);
        ItemStack half = battery();
        EnergyItems.setStored(half, capacity(half) / 2);
        station.inventory().setItem(0, half);
        BlockPos pos = helper.absolutePos(STATION);
        helper.succeedWhen(() -> helper.assertValueEqual(
                helper.getLevel().getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), pos, Direction.NORTH), 7, "metade de carga"));
    }

    /** Por funil ou cano, só entra o que aceita energia, um de cada vez; e dá para tirar. A energia entra por baixo ou por trás. */
    @GameTest
    public void acceptsOnlyChargeableItems(GameTestHelper helper) {
        ChargingStationBlockEntity station = station(helper);
        BlockPos pos = helper.absolutePos(STATION);
        var storage = ItemStorage.SIDED.find(helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(storage != null, "a estação aceita itens por cima");
        try (Transaction t = Transaction.openOuter()) {
            helper.assertValueEqual(storage.insert(ItemVariant.of(Items.STICK), 1, t), 0L, "graveto não entra");
            helper.assertValueEqual(storage.insert(ItemVariant.of(IC2AutoItems.RE_BATTERY.get()), 2, t), 1L, "uma bateria só");
            t.commit();
        }
        helper.assertTrue(station.item().is(IC2AutoItems.RE_BATTERY.get()), "a bateria ficou dentro");
        try (Transaction t = Transaction.openOuter()) {
            helper.assertValueEqual(storage.extract(ItemVariant.of(IC2AutoItems.RE_BATTERY.get()), 1, t), 1L, "e sai por funil também");
        }
        helper.assertTrue(station.node(Direction.DOWN) != null && station.node(Direction.NORTH) != null, "energia por baixo e por trás");
        helper.assertTrue(station.node(Direction.SOUTH) == null && station.node(Direction.UP) == null, "nem pela frente nem por cima");
        helper.succeed();
    }
}
