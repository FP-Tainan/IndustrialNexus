package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.block.WatermillBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O gancho do IE ({@code WaterwheelBoundsMixin}): a água em cima de uma roda d'água não escorre ao longo do eixo, só
 * no plano da roda, para cair pelo aro.
 */
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
    @Inject(method = "canPassThrough", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$waterwheelBounds(BlockGetter level, BlockPos from, BlockState fromState, Direction direction,
                                                 BlockPos to, BlockState toState, FluidState toFluid, CallbackInfoReturnable<Boolean> info) {
        if (direction.getAxis() == Direction.Axis.Y) return;
        BlockState below = level.getBlockState(from.below());
        if (below.is(SWBlocks.WATERMILL.get()) && below.getValue(WatermillBlock.FACING).getAxis() == direction.getAxis()) {
            info.setReturnValue(false);
        }
    }
}
