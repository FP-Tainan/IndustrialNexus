package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.client.CrateDisguiseClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O caixote do disfarce completo não tem sombra ({@code setRenderShadow(false)} do IE). */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "extractShadow", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$incognito(EntityRenderState state, Minecraft minecraft, Level level, CallbackInfo info) {
        CrateDisguiseClient.Worn worn = CrateDisguiseClient.worn(state);
        if (worn != null && worn.incognito) {
            state.shadowRadius = 0.0F;
            state.shadowPieces.clear();
            info.cancel();
        }
    }
}
