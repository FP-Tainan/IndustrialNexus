package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Hidratador ({@code HydratorTile}): a cada operação dá um "tick aleatório" em todas as plantas da área (na altura
 * da máquina) e mantém molhada a terra arada da área e da camada de baixo. 1.000 FE por operação a 10 FE/t.
 */
public class HydratorBlockEntity extends WorkingAreaMachineBlockEntity {
    public HydratorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.HYDRATOR.get(), pos, state, 1_000, 10, RangeType.UP, 4, 0, true);
    }

    @Override
    protected AABB adjustArea(AABB area) {
        return area.move(0, -1, 0);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        boolean ticked = false;
        for (BlockPos pos : areaPositions()) {
            BlockState state = serverLevel.getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock) {
                state.randomTick(serverLevel, pos, serverLevel.getRandom());
                ticked = true;
            }
            for (BlockPos soil : new BlockPos[]{pos, pos.below()}) {
                BlockState soilState = serverLevel.getBlockState(soil);
                if (soilState.getBlock() instanceof FarmlandBlock && soilState.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
                    serverLevel.setBlock(soil, soilState.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), 2);
                }
            }
        }
        return ticked ? 1 : 0;
    }
}
