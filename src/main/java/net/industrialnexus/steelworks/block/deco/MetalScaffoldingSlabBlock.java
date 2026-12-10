package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Laje de andaime ({@code BlockIESlab.isLadder}): sobe-se pela metade em que ela está. */
public class MetalScaffoldingSlabBlock extends SlabBlock {
    public MetalScaffoldingSlabBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        super.entityInside(state, level, pos, entity, effects, intersects);
        double y = entity.position().y() - pos.getY();
        boolean climb = switch (state.getValue(TYPE)) {
            case TOP -> 0.5 < y && y < 1.0;
            case BOTTOM -> 0.0 < y && y < 0.5;
            case DOUBLE -> true;
        };
        if (climb) Ladders.applyLadderLogic(entity);
    }
}
