package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.client.ScrollwheelClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A rodinha no jogo, antes de trocar de casa na barra: agachado com a serra circular ela troca de lâmina. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/ScrollWheelHandler;onMouseScroll(DD)Lorg/joml/Vector2i;"), cancellable = true)
    private void industrialnexus$toolScroll(long window, double xOffset, double yOffset, CallbackInfo info) {
        if (ScrollwheelClient.onScroll(yOffset)) info.cancel();
    }
}
