package net.industrialnexus.machines.machine.world;

import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.IMMachineBlock;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Perfuratriz laser ({@code LaserDrillTile}): ligada a uma base laser dois blocos atrás (com um bloco de espaço),
 * manda 1 de trabalho por operação. Várias perfuratrizes podem apontar para a mesma base. 3.000 FE a 100 FE/t.
 */
public class LaserDrillBlockEntity extends ElectricMachineBlockEntity {
    public LaserDrillBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.LASER_DRILL.get(), pos, state, 3_000, 100);
    }

    public @Nullable LaserBaseBlockEntity laserBase() {
        if (this.level == null) return null;
        BlockState state = getBlockState();
        Direction facing = state.hasProperty(IMMachineBlock.FACING) ? state.getValue(IMMachineBlock.FACING) : Direction.NORTH;
        return this.level.getBlockEntity(this.worldPosition.relative(facing.getOpposite(), 2)) instanceof LaserBaseBlockEntity base ? base : null;
    }

    @Override
    protected float work() {
        LaserBaseBlockEntity base = laserBase();
        if (base == null) return 0;
        base.increaseWork();
        return 1;
    }
}
