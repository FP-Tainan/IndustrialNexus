package net.industrialnexus.storage.block;

import net.industrialnexus.machines.machine.IMMachineBlock;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.storage.network.NetworkBlock;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Aparelho de rede com a tela genérica das máquinas (controlador e baia de discos). */
public class StorageMachineBlock extends IMMachineBlock implements NetworkBlock {
    public StorageMachineBlock(Properties properties, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory) {
        super(properties, factory);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(state.getBlock())) StorageNetworks.changed(level);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        StorageNetworks.changed(level);
    }
}
