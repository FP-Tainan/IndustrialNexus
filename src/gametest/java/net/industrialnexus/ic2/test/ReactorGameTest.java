package net.industrialnexus.ic2.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.reactor.ReactorComponentItem;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.ic2.registry.IC2AutoItems;
import net.industrialnexus.ic2.registry.IC2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Reator nuclear: energia, calor, ventoinha, câmaras e barra esgotada. */
public class ReactorGameTest {
    private static int data(MachineBlockEntity machine, int field) {
        var data = machine.getContainerData();
        return (data.get(field * 2) & 0xFFFF) | ((data.get(field * 2 + 1) & 0xFFFF) << 16);
    }

    private static MachineBlockEntity reactor(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, IC2AutoBlocks.NUCLEAR_REACTOR.get());
        helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
        return helper.getBlockEntity(pos, MachineBlockEntity.class);
    }

    /** Uma barra de urânio com redstone gera energia e, sem refrigeração, esquenta o reator. */
    @GameTest(maxTicks = 80)
    public void uraniumRodMakesPowerAndHeat(GameTestHelper helper) {
        MachineBlockEntity reactor = reactor(helper, new BlockPos(1, 1, 1));
        reactor.getInventory().setItem(0, new ItemStack(IC2AutoItems.URANIUM_FUEL_ROD.get()));
        helper.succeedWhen(() -> {
            if (reactor.getStoredEnergy() <= 0) helper.fail("o reator deveria gerar energia");
            if (data(reactor, MachineBlockEntity.DATA_HEAT) <= 0) helper.fail("a barra sem refrigeração deveria esquentar o reator");
        });
    }

    /** Uma ventoinha ao lado da barra tira todo o calor. */
    @GameTest(maxTicks = 100)
    public void ventKeepsReactorCool(GameTestHelper helper) {
        MachineBlockEntity reactor = reactor(helper, new BlockPos(1, 1, 1));
        reactor.getInventory().setItem(0, new ItemStack(IC2AutoItems.URANIUM_FUEL_ROD.get()));
        reactor.getInventory().setItem(1, new ItemStack(IC2AutoItems.HEAT_VENT.get()));
        helper.runAfterDelay(65, () -> {
            if (data(reactor, MachineBlockEntity.DATA_HEAT) != 0) helper.fail("a ventoinha deveria manter o reator frio");
            if (!reactor.getInventory().getItem(1).is(IC2AutoItems.HEAT_VENT.get())) helper.fail("a ventoinha não deveria derreter");
            if (reactor.getStoredEnergy() <= 0) helper.fail("deveria gerar energia");
            helper.succeed();
        });
    }

    /** Cada câmara encostada soma uma coluna à grade. */
    @GameTest(maxTicks = 60)
    public void chambersAddColumns(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        MachineBlockEntity reactor = reactor(helper, pos);
        helper.setBlock(pos.east(), IC2AutoBlocks.REACTOR_CHAMBER.get());
        helper.setBlock(pos.west(), IC2AutoBlocks.REACTOR_CHAMBER.get());
        helper.succeedWhen(() -> {
            if ((data(reactor, MachineBlockEntity.DATA_MODE) & 15) != 5) helper.fail("duas câmaras deveriam dar 5 colunas");
        });
    }

    /**
     * O "Primeiro reator" do livro-guia: barra dupla no meio da segunda linha e uma ventilação de cada
     * lado. As 24 de calor se dividem em 6 por ventilação, que joga fora 6: o casco fica frio e saem 10.000 CW.
     */
    @GameTest(maxTicks = 260)
    public void guideFirstReactorStaysCold(GameTestHelper helper) {
        MachineBlockEntity reactor = reactor(helper, new BlockPos(1, 1, 1));
        // grade de 9 colunas na memória: linha × 9 + coluna
        reactor.getInventory().setItem(9 + 1, new ItemStack(IC2AutoItems.DUAL_URANIUM_FUEL_ROD.get()));
        int[] vents = {1, 9, 11, 19};
        for (int slot : vents) reactor.getInventory().setItem(slot, new ItemStack(IC2AutoItems.HEAT_VENT.get()));
        helper.runAfterDelay(230, () -> {
            int heat = data(reactor, MachineBlockEntity.DATA_HEAT);
            int power = data(reactor, MachineBlockEntity.DATA_PROGRESS);
            if (heat != 0) helper.fail("o casco deveria ficar frio, está em " + heat);
            if (power != 10_000) helper.fail("deveria dar 10.000 CW, deu " + power);
            for (int slot : vents) {
                if (!reactor.getInventory().getItem(slot).is(IC2AutoItems.HEAT_VENT.get())) helper.fail("a ventilação do espaço " + slot + " derreteu");
            }
            helper.succeed();
        });
    }

    /** Os números do capítulo "Energia e calor": energia e calor de cada barra sozinha, sem refrigeração. */
    private static void rodNumbers(GameTestHelper helper, ItemStack rod, boolean reflector, int power, int heatPerCycle) {
        MachineBlockEntity reactor = reactor(helper, new BlockPos(1, 1, 1));
        reactor.getInventory().setItem(0, rod);
        if (reflector) reactor.getInventory().setItem(1, new ItemStack(IC2AutoItems.NEUTRON_REFLECTOR.get()));
        // no primeiro ciclo o casco sai de zero, então o calor dele é o calor de um ciclo
        helper.succeedWhen(() -> {
            int heat = data(reactor, MachineBlockEntity.DATA_HEAT);
            int cw = data(reactor, MachineBlockEntity.DATA_PROGRESS);
            if (cw != power || heat != heatPerCycle) {
                helper.fail("esperava " + power + " CW e " + heatPerCycle + " de calor, deu " + cw + " CW e " + heat);
            }
        });
    }

    @GameTest(maxTicks = 60)
    public void guideSingleRodNumbers(GameTestHelper helper) {
        rodNumbers(helper, new ItemStack(IC2AutoItems.URANIUM_FUEL_ROD.get()), false, 2_500, 4);
    }

    @GameTest(maxTicks = 60)
    public void guideDualRodNumbers(GameTestHelper helper) {
        rodNumbers(helper, new ItemStack(IC2AutoItems.DUAL_URANIUM_FUEL_ROD.get()), false, 10_000, 24);
    }

    @GameTest(maxTicks = 60)
    public void guideQuadRodNumbers(GameTestHelper helper) {
        rodNumbers(helper, new ItemStack(IC2AutoItems.QUAD_URANIUM_FUEL_ROD.get()), false, 30_000, 96);
    }

    @GameTest(maxTicks = 60)
    public void guideRodWithReflectorNumbers(GameTestHelper helper) {
        rodNumbers(helper, new ItemStack(IC2AutoItems.URANIUM_FUEL_ROD.get()), true, 5_000, 12);
    }

    /** A barra no fim da vida vira barra esgotada. */
    @GameTest(maxTicks = 60)
    public void rodDepletes(GameTestHelper helper) {
        MachineBlockEntity reactor = reactor(helper, new BlockPos(1, 1, 1));
        ItemStack rod = new ItemStack(IC2AutoItems.URANIUM_FUEL_ROD.get());
        ReactorComponentItem.setDamage(rod, 19_999);
        reactor.getInventory().setItem(0, rod);
        helper.succeedWhen(() -> {
            if (!reactor.getInventory().getItem(0).is(IC2Items.DEPLETED_URANIUM_FUEL_ROD.get())) helper.fail("deveria sobrar a barra esgotada");
        });
    }
}
