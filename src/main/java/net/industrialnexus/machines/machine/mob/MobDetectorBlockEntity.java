package net.industrialnexus.machines.machine.mob;

import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Detector de mobs ({@code MobDetectorTile}): conta os mobs (não jogadores) na área atrás da máquina e emite esse
 * número como sinal de redstone pela frente. 100 FE por leitura a 10 FE/t.
 */
public class MobDetectorBlockEntity extends WorkingAreaMachineBlockEntity {
    private int redstoneSignal;

    public MobDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.MOB_DETECTOR.get(), pos, state, 100, 10, RangeType.FRONT, 5, 1, true);
    }

    @Override
    protected float work() {
        if (this.level == null) return 0;
        int signal = Math.min(15, this.level.getEntitiesOfClass(Mob.class, workingArea()).size());
        if (signal != this.redstoneSignal) {
            this.redstoneSignal = signal;
            Block block = getBlockState().getBlock();
            this.level.updateNeighborsAt(this.worldPosition, block, null);
            this.level.updateNeighborsAt(this.worldPosition.relative(facing()), block, null);
        }
        return 1;
    }

    public int redstoneSignal() {
        return this.redstoneSignal;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? this.redstoneSignal : 0;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(54, 30, menu -> Component.translatable("gui.industrialnexus.mob_detector.signal", menu.extra(0)));
    }
}
