package net.industrialnexus.machines.machine;

import net.minecraft.world.level.block.entity.BlockEntity;

/** Block entity que hospeda máquinas dentro dele (peças presas a um cabo): diz qual delas a tela aberta mostra. */
public interface MachineHost {
    MachineBlockEntity hostedMachine();

    static MachineBlockEntity resolve(BlockEntity blockEntity) {
        return blockEntity instanceof MachineHost host ? host.hostedMachine() : (MachineBlockEntity) blockEntity;
    }
}
