package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.conveyor.ConveyorBlock;
import net.industrialnexus.machines.conveyor.ConveyorBlockEntity;
import net.industrialnexus.machines.conveyor.ConveyorType;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Sessão 12a: esteira empurrando, fluido escorrendo, rampas e cor. */
public class ConveyorGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Um item em cima da esteira (virada para o norte) anda para o norte. */
    @GameTest(maxTicks = 40)
    public void itemMovesAlongBelt(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CONVEYOR.get());
        Vec3 start = helper.absoluteVec(new Vec3(1.5, 1.1, 1.5));
        ItemEntity item = new ItemEntity(helper.getLevel(), start.x, start.y, start.z, new ItemStack(Items.DIRT));
        item.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(item);
        helper.succeedWhen(() -> {
            if (item.getZ() > start.z - 0.5) helper.fail("o item ainda não andou para o norte");
        });
    }

    /** O fluido da esteira de trás escorre para a da frente. */
    @GameTest(maxTicks = 40)
    public void fluidFlowsForward(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CONVEYOR.get());
        helper.setBlock(POS.south(), IMBlocks.CONVEYOR.get());
        ConveyorBlockEntity front = helper.getBlockEntity(POS, ConveyorBlockEntity.class);
        ConveyorBlockEntity back = helper.getBlockEntity(POS.south(), ConveyorBlockEntity.class);
        try (Transaction transaction = Transaction.openOuter()) {
            back.tank().insert(FluidVariant.of(Fluids.WATER), ConveyorBlockEntity.TANK_CAPACITY, transaction);
            transaction.commit();
        }
        helper.succeedWhen(() -> {
            if (front.tank().amount <= 0) helper.fail("a esteira da frente ainda sem fluido");
        });
    }

    /** Esteira acima na frente = subida; acima atrás = descida. */
    @GameTest(maxTicks = 20)
    public void rampTypeFromNeighbours(GameTestHelper helper) {
        helper.setBlock(POS.above().north(), IMBlocks.CONVEYOR.get());
        BlockPos other = POS.east(2);
        helper.setBlock(other.above().south(), IMBlocks.CONVEYOR.get());
        ConveyorType up = ConveyorBlock.computeType(helper.getLevel(), helper.absolutePos(POS), Direction.NORTH, ConveyorType.FLAT);
        ConveyorType down = ConveyorBlock.computeType(helper.getLevel(), helper.absolutePos(other), Direction.NORTH, ConveyorType.FLAT);
        if (up != ConveyorType.UP) helper.fail("deveria ser subida, é " + up);
        if (down != ConveyorType.DOWN) helper.fail("deveria ser descida, é " + down);
        helper.succeed();
    }

    /** A cor do item vai para a esteira e volta para o item. */
    @GameTest(maxTicks = 20)
    public void colorComesFromItem(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CONVEYOR.get());
        ConveyorBlockEntity conveyor = helper.getBlockEntity(POS, ConveyorBlockEntity.class);
        ItemStack stack = new ItemStack(IMItems.CONVEYOR.get());
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(0xB02E26));
        conveyor.applyComponentsFromItemStack(stack);
        if (conveyor.color() != 0xB02E26) helper.fail("a cor deveria vir do item");
        DyedItemColor collected = conveyor.collectComponents().get(DataComponents.DYED_COLOR);
        if (collected == null || collected.rgb() != 0xB02E26) helper.fail("a cor deveria voltar para o item");
        helper.succeed();
    }
}
