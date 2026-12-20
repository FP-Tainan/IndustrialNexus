package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

/** Tanque de Pedra Meteórica: 16 baldes de um fluido só; balde na mão enche ou esvazia, canos entram por qualquer face. */
public class MeteoricTankBlockEntity extends MachineBlockEntity {
    public static final int CAPACITY_MB = 16_000;
    private final MachineTank tank;

    public MeteoricTankBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.METEORIC_TANK.get(), pos, state, 0);
        this.tank = addTank("tank", CAPACITY_MB, DyeColor.BLUE, 80, 20, fluid -> true, true, true);
    }

    public MachineTank tank() {
        return this.tank;
    }

    @Override
    public void serverTick() {
    }
}
