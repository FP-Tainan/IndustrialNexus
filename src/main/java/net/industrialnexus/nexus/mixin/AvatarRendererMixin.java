package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.client.CrateDisguiseClient;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O caixote vestido entra no estado de desenho do jogador (fatia 7ac); pendurado no gancho, ele não senta (fatia 8j). */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void industrialnexus$crate(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo info) {
        CrateDisguiseClient.extract(entity, state);
        net.industrialnexus.steelworks.client.PowerpackClient.extract(entity, state);
        // {@code shouldRiderSit} do gancho: pendurado, de pé
        if (entity.getVehicle() instanceof net.industrialnexus.steelworks.entity.SkylineHook) state.isPassenger = false;
    }
}
