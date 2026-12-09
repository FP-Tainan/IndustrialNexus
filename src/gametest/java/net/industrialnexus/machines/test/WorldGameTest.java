package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.item.EnergyFieldAddonItem;
import net.industrialnexus.machines.machine.world.BlockDestroyerBlockEntity;
import net.industrialnexus.machines.machine.world.BlockPlacerBlockEntity;
import net.industrialnexus.machines.machine.world.EnergyFieldProviderBlockEntity;
import net.industrialnexus.machines.machine.world.FluidPumpBlockEntity;
import net.industrialnexus.machines.machine.world.LaserBaseBlockEntity;
import net.industrialnexus.machines.machine.world.LaserDrillBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Sessão 10: quebrador, colocador, bomba, laser e campo de energia. */
public class WorldGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** A pedra atrás do quebrador vira pedregulho na saída. */
    @GameTest(maxTicks = 60)
    public void blockDestroyerBreaksBlockBehind(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BLOCK_DESTROYER.get());
        helper.setBlock(POS.south(), Blocks.STONE);
        BlockDestroyerBlockEntity destroyer = helper.getBlockEntity(POS, BlockDestroyerBlockEntity.class);
        destroyer.energy().setStored(destroyer.energy().capacity());
        helper.succeedWhen(() -> {
            if (!helper.getBlockState(POS.south()).isAir()) helper.fail("a pedra ainda está lá");
            if (!destroyer.output().getItem(0).is(Items.COBBLESTONE)) helper.fail("sem pedregulho na saída");
        });
    }

    /** A terra do inventário vai para o espaço atrás do colocador. */
    @GameTest(maxTicks = 60)
    public void blockPlacerPlacesBlock(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BLOCK_PLACER.get());
        BlockPlacerBlockEntity placer = helper.getBlockEntity(POS, BlockPlacerBlockEntity.class);
        placer.energy().setStored(placer.energy().capacity());
        placer.input().container().setItem(0, new ItemStack(Items.DIRT, 2));
        helper.succeedWhen(() -> {
            if (!helper.getBlockState(POS.south()).is(Blocks.DIRT)) helper.fail("ainda sem terra colocada");
        });
    }

    /** A fonte de água embaixo da bomba vai para o tanque e vira pedregulho. */
    @GameTest(maxTicks = 100)
    public void fluidPumpDrainsSource(GameTestHelper helper) {
        BlockPos pump = new BlockPos(1, 3, 1);
        helper.setBlock(pump.below(2), Blocks.STONE);
        helper.setBlock(pump.below(), Blocks.WATER);
        helper.setBlock(pump, IMBlocks.FLUID_PUMP.get());
        FluidPumpBlockEntity pumpEntity = helper.getBlockEntity(pump, FluidPumpBlockEntity.class);
        pumpEntity.energy().setStored(pumpEntity.energy().capacity());
        helper.succeedWhen(() -> {
            if (pumpEntity.tank().amountMb() < 1_000) helper.fail("ainda sem água no tanque");
            if (!helper.getBlockState(pump.below()).is(Blocks.COBBLESTONE)) helper.fail("a fonte deveria virar pedregulho");
        });
    }

    /** A perfuratriz manda trabalho para a base dois blocos atrás. */
    @GameTest(maxTicks = 100)
    public void laserDrillFeedsBase(GameTestHelper helper) {
        BlockPos basePos = POS.south(2);
        helper.setBlock(basePos, IMBlocks.LASER_BASE.get());
        helper.setBlock(POS, IMBlocks.LASER_DRILL.get());
        LaserDrillBlockEntity drill = helper.getBlockEntity(POS, LaserDrillBlockEntity.class);
        LaserBaseBlockEntity base = helper.getBlockEntity(basePos, LaserBaseBlockEntity.class);
        drill.energy().setStored(drill.energy().capacity());
        drill.addons().setItem(0, new ItemStack(IMItems.SPEED_UPGRADE_2.get()));
        helper.succeedWhen(() -> {
            if (drill.laserBase() != base) helper.fail("a perfuratriz deveria achar a base");
            if (base.currentWork() <= 0) helper.fail("a base ainda sem trabalho");
        });
    }

    /** Com 100 de trabalho, a base sorteia um minério da profundidade 12. */
    @GameTest(maxTicks = 40)
    public void laserBaseProducesOre(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.LASER_BASE.get());
        LaserBaseBlockEntity base = helper.getBlockEntity(POS, LaserBaseBlockEntity.class);
        base.setDepth(12);
        for (int i = 0; i < LaserBaseBlockEntity.WORK_NEEDED; i++) base.increaseWork();
        helper.succeedWhen(() -> {
            if (base.output().isEmpty()) helper.fail("ainda sem minério");
            if (base.currentWork() != 0) helper.fail("o trabalho deveria zerar");
        });
    }

    /** O addon ligado ao provedor carrega a máquina sem fio. */
    @GameTest(maxTicks = 60)
    public void energyFieldChargesMachine(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.ENERGY_FIELD_PROVIDER.get());
        BlockPos machinePos = POS.east(2);
        helper.setBlock(machinePos, IMBlocks.BLOCK_DESTROYER.get());
        EnergyFieldProviderBlockEntity provider = helper.getBlockEntity(POS, EnergyFieldProviderBlockEntity.class);
        BlockDestroyerBlockEntity machine = helper.getBlockEntity(machinePos, BlockDestroyerBlockEntity.class);
        provider.energy().setStored(provider.energy().capacity());
        ItemStack addon = new ItemStack(IMItems.ENERGY_FIELD_ADDON.get());
        EnergyFieldAddonItem.link(addon, helper.absolutePos(POS));
        if (!machine.canInstallAddon(addon)) helper.fail("a máquina deveria aceitar o addon");
        machine.addons().setItem(0, addon);
        helper.succeedWhen(() -> {
            if (machine.energy().stored() <= 0) helper.fail("a máquina ainda sem energia");
            if (provider.energy().stored() >= provider.energy().capacity()) helper.fail("o provedor deveria gastar energia");
        });
    }
}
