package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.item.RobotWolfItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** O lobo autômato recusa comida e ovo e se conserta com martelo e chapa, antes de tudo o mais ({@code onWolfInteract} do IE). */
@Mixin(Mob.class)
public abstract class RobotWolfMixin {
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$robotWolf(Player player, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = RobotWolfItem.interact((Mob) (Object) this, player, hand);
        if (result != null) cir.setReturnValue(result);
    }
}
