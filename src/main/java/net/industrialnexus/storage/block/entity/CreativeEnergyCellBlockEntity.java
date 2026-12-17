package net.industrialnexus.storage.block.entity;

import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Célula de Energia Criativa: está sempre cheia. Só existe no modo criativo. */
public class CreativeEnergyCellBlockEntity extends EnergyCellBlockEntity {
    public CreativeEnergyCellBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.CREATIVE_ENERGY_CELL.get(), pos, state, CAPACITY);
    }

    @Override
    public void serverTick() {
        long missing = energy().capacity() - energy().stored();
        if (missing > 0) energy().add(missing);
    }
}
