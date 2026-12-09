package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.storage.ItemSplitterBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;

/** Trava dos slots das máquinas e o fertilizante jogado por dispenser. */
public class LockAndDispenserGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Travado, o slot só aceita o item que estava nele; o slot vazio na hora da trava fecha. */
    @GameTest(maxTicks = 20)
    public void lockKeepsSlotItems(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ITEM_SPLITTER.get());
        ItemSplitterBlockEntity splitter = helper.getBlockEntity(POS, ItemSplitterBlockEntity.class);
        splitter.input().container().setItem(0, new ItemStack(Items.DIRT, 4));
        if (!splitter.input().canInsert(1, new ItemStack(Items.STONE))) helper.fail("solto, deveria aceitar qualquer coisa");
        splitter.onButton(MachineBlockEntity.BUTTON_LOCK_ALL, null);
        if (!splitter.input().locked()) helper.fail("o botão deveria travar");
        if (!splitter.input().canInsert(0, new ItemStack(Items.DIRT))) helper.fail("travado, o slot da terra deveria aceitar terra");
        if (splitter.input().canInsert(0, new ItemStack(Items.STONE))) helper.fail("travado, o slot da terra não deveria aceitar pedra");
        if (splitter.input().canInsert(1, new ItemStack(Items.DIRT))) helper.fail("slot vazio na hora da trava deveria ficar fechado");
        splitter.onButton(MachineBlockEntity.BUTTON_LOCK_ALL, null);
        if (splitter.input().locked()) helper.fail("o botão deveria destravar");
        helper.succeed();
    }

    /** O dispenser com fertilizante faz o trigo crescer. */
    @GameTest(maxTicks = 60)
    public void dispenserUsesFertilizer(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.NORTH));
        helper.getBlockEntity(POS, DispenserBlockEntity.class).setItem(0, new ItemStack(IMItems.FERTILIZER.get(), 8));
        helper.setBlock(POS.north().below(), Blocks.FARMLAND);
        helper.setBlock(POS.north(), Blocks.WHEAT);
        helper.setBlock(POS.east(), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            if (helper.getBlockState(POS.north()).getValue(CropBlock.AGE) <= 0) helper.fail("o trigo ainda não cresceu");
        });
    }
}
