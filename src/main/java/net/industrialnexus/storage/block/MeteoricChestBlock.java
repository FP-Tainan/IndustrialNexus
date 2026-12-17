package net.industrialnexus.storage.block;

import net.industrialnexus.machines.machine.IMMachineBlock;
import net.industrialnexus.storage.block.entity.MeteoricChestBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Baú de Pedra Meteórica: um baú de 36 espaços que não se junta ao vizinho. A tampa não abre no desenho. */
public class MeteoricChestBlock extends IMMachineBlock {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public MeteoricChestBlock(Properties properties) {
        super(properties, MeteoricChestBlockEntity::new);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
