package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.machine.storage.BlackHoleContents;
import net.industrialnexus.machines.machine.storage.BlackHoleControllerBlockEntity;
import net.industrialnexus.machines.machine.storage.BlackHoleTankBlockEntity;
import net.industrialnexus.machines.machine.storage.BlackHoleUnitBlockEntity;
import net.industrialnexus.machines.machine.storage.ItemSplitterBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMComponents;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/** Sessão 11: unidade, tanque e controlador de buraco negro, e divisor de itens. */
public class StorageGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** 1.000 pedregulhos entram, terra não; a saída fica com uma pilha cheia. */
    @GameTest(maxTicks = 40)
    public void unitStoresOneItemType(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BLACK_HOLE_UNIT.get());
        BlackHoleUnitBlockEntity unit = helper.getBlockEntity(POS, BlackHoleUnitBlockEntity.class);
        try (Transaction transaction = Transaction.openOuter()) {
            long cobblestone = unit.itemStorage(null).insert(ItemVariant.of(Items.COBBLESTONE), 1_000, transaction);
            long dirt = unit.itemStorage(null).insert(ItemVariant.of(Items.DIRT), 10, transaction);
            if (cobblestone != 1_000) helper.fail("deveria aceitar 1.000 pedregulhos, aceitou " + cobblestone);
            if (dirt != 0) helper.fail("não deveria aceitar outro item");
            transaction.commit();
        }
        helper.succeedWhen(() -> {
            if (unit.total() != 1_000) helper.fail("total deveria ser 1.000, é " + unit.total());
            if (unit.output().getItem(0).getCount() != 64) helper.fail("a saída deveria ter uma pilha cheia");
        });
    }

    /** Quebrada, a unidade vira item com o conteúdo. */
    @GameTest(maxTicks = 40)
    public void unitKeepsContentsWhenBroken(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BLACK_HOLE_UNIT.get());
        BlackHoleUnitBlockEntity unit = helper.getBlockEntity(POS, BlackHoleUnitBlockEntity.class);
        try (Transaction transaction = Transaction.openOuter()) {
            unit.itemStorage(null).insert(ItemVariant.of(Items.COBBLESTONE), 500, transaction);
            transaction.commit();
        }
        BlockPos absolute = helper.absolutePos(POS);
        helper.getLevel().destroyBlock(absolute, true);
        helper.succeedWhen(() -> {
            boolean found = false;
            for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(2))) {
                BlackHoleContents.StoredItems stored = item.getItem().get(IMComponents.BLACK_HOLE_UNIT.get());
                found |= item.getItem().is(IMItems.BLACK_HOLE_UNIT.get()) && stored != null && stored.amount() == 500;
            }
            if (!found) helper.fail("sem o item da unidade com 500 pedregulhos");
        });
    }

    /** O tanque guarda muito mais que um tanque comum. */
    @GameTest(maxTicks = 20)
    public void tankHoldsManyBuckets(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BLACK_HOLE_TANK.get());
        BlackHoleTankBlockEntity tank = helper.getBlockEntity(POS, BlackHoleTankBlockEntity.class);
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = tank.fluidStorage(null).insert(FluidVariant.of(Fluids.WATER), 100 * FluidConstants.BUCKET, transaction);
            if (inserted != 100 * FluidConstants.BUCKET) helper.fail("deveria aceitar 100 baldes");
            transaction.commit();
        }
        if (tank.tank().amountMb() != 100_000) helper.fail("deveria ter 100.000 CL, tem " + tank.tank().amountMb());
        helper.succeed();
    }

    /** O controlador tira itens de uma unidade guardada nele e atualiza o item. */
    @GameTest(maxTicks = 20)
    public void controllerAccessesStoredUnits(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BLACK_HOLE_CONTROLLER.get());
        BlackHoleControllerBlockEntity controller = helper.getBlockEntity(POS, BlackHoleControllerBlockEntity.class);
        ItemStack unitItem = new ItemStack(IMItems.BLACK_HOLE_UNIT.get());
        unitItem.set(IMComponents.BLACK_HOLE_UNIT.get(), new BlackHoleContents.StoredItems(ItemVariant.of(Items.COBBLESTONE), 10));
        controller.units().container().setItem(0, unitItem);
        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = controller.itemStorage(null).extract(ItemVariant.of(Items.COBBLESTONE), 4, transaction);
            if (extracted != 4) helper.fail("deveria tirar 4, tirou " + extracted);
            transaction.commit();
        }
        BlackHoleContents.StoredItems stored = controller.units().getItem(0).get(IMComponents.BLACK_HOLE_UNIT.get());
        if (stored == null || stored.amount() != 6) helper.fail("a unidade deveria ficar com 6");
        helper.succeed();
    }

    /** Com tamanho 2, o divisor deixa 2 itens no primeiro slot do baú e passa para o seguinte. */
    @GameTest(maxTicks = 80)
    public void splitterFillsSlotsInFront(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ITEM_SPLITTER.get());
        helper.setBlock(POS.north(), Blocks.CHEST);
        ItemSplitterBlockEntity splitter = helper.getBlockEntity(POS, ItemSplitterBlockEntity.class);
        splitter.setSize(2);
        splitter.input().container().setItem(0, new ItemStack(Items.DIRT, 10));
        helper.succeedWhen(() -> {
            ChestBlockEntity chest = helper.getBlockEntity(POS.north(), ChestBlockEntity.class);
            if (chest.getItem(0).getCount() != 2) helper.fail("o primeiro slot deveria ter 2");
            if (chest.getItem(1).getCount() < 1) helper.fail("o segundo slot ainda vazio");
        });
    }
}
