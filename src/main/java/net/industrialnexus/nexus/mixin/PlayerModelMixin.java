package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.client.CrateDisguiseClient;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dentro do caixote, sem cabeça, chapéu, braços e mangas ({@code enableUpperBody} do IE). O jogo não mexe na cabeça
 * ao montar a pose, então ela volta a aparecer aqui para o próximo jogador desenhado.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void industrialnexus$crate(AvatarRenderState state, CallbackInfo info) {
        PlayerModel model = (PlayerModel) (Object) this;
        if (CrateDisguiseClient.worn(state) != null) {
            model.head.visible = false;
            model.hat.visible = false;
            model.leftArm.visible = false;
            model.rightArm.visible = false;
            model.leftSleeve.visible = false;
            model.rightSleeve.visible = false;
        } else {
            model.head.visible = true;
        }
        // a furadeira (e o lança-químicos) se segura com as duas mãos: o outro braço vai à frente ({@code IEBipedRotations})
        if (state.rightHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.MiningDrillItem
                || state.rightHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.ChemthrowerItem) {
            model.leftArm.xRot = -0.87266F;
            model.leftArm.yRot = 0.5236F;
        } else if (state.leftHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.MiningDrillItem
                || state.leftHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.ChemthrowerItem) {
            model.rightArm.xRot = -0.87266F;
            model.rightArm.yRot = -0.5236F;
        }
        // a serra circular também, com o outro braço mais aberto
        if (state.rightHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.BuzzsawItem) {
            model.leftArm.xRot = -0.87266F;
            model.leftArm.yRot = 0.78539F;
        } else if (state.leftHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.BuzzsawItem) {
            model.rightArm.xRot = -0.87266F;
            model.rightArm.yRot = -0.78539F;
        }
        // o canhão elétrico ergue o braço que o segura
        if (state.rightHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.RailgunItem) model.rightArm.xRot = -0.87266F;
        if (state.leftHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.RailgunItem) model.leftArm.xRot = -0.87266F;
        // o revólver aponta para onde a cabeça olha
        if (state.rightHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.RevolverItem) {
            model.rightArm.xRot = -1.39626F + model.head.xRot;
            model.rightArm.yRot = -0.08726F + model.head.yRot;
        }
        if (state.leftHandItemStack.getItem() instanceof net.industrialnexus.steelworks.item.RevolverItem) {
            model.leftArm.xRot = -1.39626F + model.head.xRot;
            model.leftArm.yRot = 0.08726F + model.head.yRot;
        }
    }
}
