package net.industrialnexus.ic2.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * O leite no mundo. É o fluido do IC2, que o Industrial Foregoing também usa (a coletora de recursos de
 * animais enche o tanque dele), e traz de lá o costume de tirar os efeitos de quem entra, como beber leite.
 */
public class MilkBlock extends LiquidBlock {
    public MilkBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        super.entityInside(state, level, pos, entity, effects, intersects);
        if (!level.isClientSide() && entity instanceof LivingEntity living) living.removeAllEffects();
    }
}
