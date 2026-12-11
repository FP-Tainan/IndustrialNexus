package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.client.CrateDisguiseClient;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** O caixote no tronco do jogador agachado ({@code IEBipedLayerRenderer} do IE, com o mesmo deslocamento). */
public class CrateWornLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public CrateWornLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        CrateDisguiseClient.Worn worn = CrateDisguiseClient.worn(state);
        if (worn == null || worn.incognito || worn.block.isEmpty()) return;
        pose.pushPose();
        pose.translate(-0.5F, -0.3F, -0.375F);
        worn.block.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
