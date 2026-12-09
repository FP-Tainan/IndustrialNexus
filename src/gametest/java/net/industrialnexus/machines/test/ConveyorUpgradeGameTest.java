package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.conveyor.ConveyorBlockEntity;
import net.industrialnexus.machines.conveyor.ConveyorUpgrade;
import net.industrialnexus.machines.conveyor.ConveyorUpgradeType;
import net.industrialnexus.machines.registry.IMBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Sessão 12b: upgrades de extração, inserção, detecção e o filtro. */
public class ConveyorUpgradeGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 2);

    private static ItemEntity dropOnBelt(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        Vec3 at = helper.absoluteVec(new Vec3(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack);
        item.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    /** A extração tira itens do baú ao norte e solta na esteira. */
    @GameTest(maxTicks = 80)
    public void extractionPullsFromChest(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CONVEYOR.get());
        helper.setBlock(POS.north(), Blocks.CHEST);
        helper.getBlockEntity(POS.north(), ChestBlockEntity.class).setItem(0, new ItemStack(Items.DIRT, 8));
        ConveyorBlockEntity conveyor = helper.getBlockEntity(POS, ConveyorBlockEntity.class);
        if (!conveyor.addUpgrade(ConveyorUpgradeType.EXTRACTION, Direction.NORTH)) helper.fail("deveria instalar a extração");
        helper.succeedWhen(() -> {
            if (helper.getBlockEntity(POS.north(), ChestBlockEntity.class).getItem(0).getCount() >= 8) helper.fail("o baú ainda cheio");
            if (helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(3)).isEmpty()) helper.fail("sem item solto");
        });
    }

    /** A inserção põe no baú o item que a esteira leva até ele. */
    @GameTest(maxTicks = 80)
    public void insertionFillsChest(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CONVEYOR.get());
        helper.setBlock(POS.north(), Blocks.CHEST);
        ConveyorBlockEntity conveyor = helper.getBlockEntity(POS, ConveyorBlockEntity.class);
        conveyor.addUpgrade(ConveyorUpgradeType.INSERTION, Direction.NORTH);
        dropOnBelt(helper, POS, new ItemStack(Items.DIRT, 3));
        helper.succeedWhen(() -> {
            if (helper.getBlockEntity(POS.north(), ChestBlockEntity.class).getItem(0).getCount() != 3) helper.fail("o baú ainda sem a terra");
        });
    }

    /** A detecção dá sinal 15 com um item parado no meio. */
    @GameTest(maxTicks = 40)
    public void detectionEmitsRedstone(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CONVEYOR.get());
        ConveyorBlockEntity conveyor = helper.getBlockEntity(POS, ConveyorBlockEntity.class);
        conveyor.addUpgrade(ConveyorUpgradeType.DETECTION, Direction.DOWN);
        ItemEntity item = dropOnBelt(helper, POS, new ItemStack(Items.DIRT));
        conveyor.entityFilter().add(item.getId());
        helper.succeedWhen(() -> {
            if (conveyor.redstonePower() != 15) helper.fail("sinal deveria ser 15, é " + conveyor.redstonePower());
        });
    }

    /** Lista branca com terra no filtro: aceita terra e recusa pedra; lista negra vazia aceita tudo. */
    @GameTest(maxTicks = 20)
    public void filterWhitelistAndBlacklist(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.CONVEYOR.get());
        ConveyorBlockEntity conveyor = helper.getBlockEntity(POS, ConveyorBlockEntity.class);
        conveyor.addUpgrade(ConveyorUpgradeType.DROPPING, Direction.DOWN);
        ConveyorUpgrade upgrade = conveyor.upgrade(Direction.DOWN);
        if (!upgrade.acceptsItem(new ItemStack(Items.STONE))) helper.fail("lista negra vazia deveria aceitar tudo");
        upgrade.filter().setItem(0, new ItemStack(Items.DIRT));
        upgrade.handleButton(ConveyorUpgrade.BUTTON_WHITELIST);
        if (!upgrade.acceptsItem(new ItemStack(Items.DIRT))) helper.fail("lista branca deveria aceitar terra");
        if (upgrade.acceptsItem(new ItemStack(Items.STONE))) helper.fail("lista branca deveria recusar pedra");
        ConveyorUpgrade.Data saved = upgrade.save();
        if (!saved.whitelist() || !saved.filter().get(0).is(Items.DIRT)) helper.fail("os dados salvos deveriam ter o filtro");
        helper.succeed();
    }
}
