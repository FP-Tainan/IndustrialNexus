package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.machine.storage.BlackHoleLabelBlock;
import net.industrialnexus.machines.machine.storage.BlackHoleLabelBlockEntity;
import net.industrialnexus.machines.machine.storage.BlackHoleUnitBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;

/** Etiqueta de buraco negro: mostra o conteúdo da unidade e tira itens dela. */
public class LabelGameTest {
    private static final BlockPos UNIT = new BlockPos(1, 1, 1);

    /** A etiqueta grudada na unidade mostra o item e a quantidade, e o clique tira uma pilha. */
    @GameTest(maxTicks = 40)
    public void labelShowsAndTakes(GameTestHelper helper) {
        helper.setBlock(UNIT, IMBlocks.BLACK_HOLE_UNIT.get());
        BlockPos labelPos = UNIT.south();
        helper.setBlock(labelPos, IMBlocks.BLACK_HOLE_LABEL.get().defaultBlockState().setValue(BlackHoleLabelBlock.FACING, Direction.NORTH));
        BlackHoleUnitBlockEntity unit = helper.getBlockEntity(UNIT, BlackHoleUnitBlockEntity.class);
        BlackHoleLabelBlockEntity label = helper.getBlockEntity(labelPos, BlackHoleLabelBlockEntity.class);
        try (Transaction transaction = Transaction.openOuter()) {
            unit.itemStorage(null).insert(ItemVariant.of(Items.COBBLESTONE), 1_000, transaction);
            transaction.commit();
        }
        if (!label.displayItem().is(Items.COBBLESTONE)) helper.fail("a etiqueta deveria mostrar pedregulho");
        if (label.amount() != 1_000) helper.fail("a etiqueta deveria mostrar 1.000, mostra " + label.amount());
        label.take(helper.makeMockServerPlayerInLevel(), 1);
        if (label.amount() != 1_000 - 64) helper.fail("o clique deveria tirar uma pilha, ficou " + label.amount());
        helper.succeed();
    }

    /** Contagem em pilhas, abreviada e em baldes. */
    @GameTest(maxTicks = 20)
    public void labelFormats(GameTestHelper helper) {
        String stacks = BlackHoleLabelBlockEntity.format(130, BlackHoleLabelBlockEntity.Format.STACKS, false);
        if (!stacks.equals("2 x64 +2")) helper.fail("pilhas deveria ser '2 x64 +2', é '" + stacks + "'");
        String shortened = BlackHoleLabelBlockEntity.format(1_500, BlackHoleLabelBlockEntity.Format.SHORT, false);
        if (!shortened.startsWith("1.5K")) helper.fail("abreviado deveria ser 1.5K, é '" + shortened + "'");
        String buckets = BlackHoleLabelBlockEntity.format(64_000, BlackHoleLabelBlockEntity.Format.STACKS, true);
        if (!buckets.equals("64 B")) helper.fail("fluido deveria virar baldes, é '" + buckets + "'");
        helper.succeed();
    }
}
