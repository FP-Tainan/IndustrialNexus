package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.entity.BarrelMinecart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DetectorRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * O gancho do NeoForge que o IE usa ({@code AbstractMinecart.getComparatorLevel}): sem carrinho de comando nem com
 * baú no trilho detector, o carrinho com barril do Steelworks dá ao comparador o quanto está cheio.
 */
@Mixin(DetectorRailBlock.class)
public abstract class DetectorRailBlockMixin {
    @Inject(method = "getAnalogOutputSignal", at = @At("RETURN"), cancellable = true)
    private void industrialnexus$barrelCart(BlockState state, Level level, BlockPos pos, Direction direction, CallbackInfoReturnable<Integer> info) {
        if (info.getReturnValueI() != 0 || !state.getValue(DetectorRailBlock.POWERED)) return;
        // a mesma caixa do trilho ({@code getSearchBB})
        AABB box = new AABB(pos.getX() + 0.2, pos.getY(), pos.getZ() + 0.2, pos.getX() + 0.8, pos.getY() + 0.8, pos.getZ() + 0.8);
        List<BarrelMinecart> carts = level.getEntitiesOfClass(BarrelMinecart.class, box, cart -> true);
        if (!carts.isEmpty()) info.setReturnValue(carts.get(0).comparator());
    }
}
