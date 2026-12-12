package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.industrialnexus.steelworks.client.ScrollwheelClient;
import net.industrialnexus.steelworks.client.ZoomClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A rodinha no jogo, antes de trocar de casa na barra: agachado com a serra circular ela troca de lâmina; com a luneta
 * ligada, troca de degrau. E a luneta deixa o mouse mais lento ({@code onPlayerTurn} do IE).
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/ScrollWheelHandler;onMouseScroll(DD)Lorg/joml/Vector2i;"), cancellable = true)
    private void industrialnexus$toolScroll(long window, double xOffset, double yOffset, CallbackInfo info) {
        if (ScrollwheelClient.onScroll(yOffset)) info.cancel();
    }

    @ModifyExpressionValue(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;",
            ordinal = 0))
    private Object industrialnexus$zoomSensitivity(Object sensitivity) {
        return ZoomClient.zooming() ? (Object) ZoomClient.sensitivity((Double) sensitivity) : sensitivity;
    }
}
