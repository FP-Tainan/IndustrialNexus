package net.industrialnexus.nexus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Debaixo d'água, a furadeira sem o tanque de ar não dá drop ({@code handleUnderwaterDrill} do IE, no evento
 * {@code HarvestCheck}); como no IE, isso também a deixa lenta nos blocos que pedem ferramenta.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "hasCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$drownedDrill(BlockState state, CallbackInfoReturnable<Boolean> info) {
        if (MiningDrillItem.drownedOut((Player) (Object) this)) info.setReturnValue(false);
    }
}
