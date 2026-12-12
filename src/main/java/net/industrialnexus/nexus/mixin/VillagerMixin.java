package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.village.SWVillagers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fatia 8q: as profissões do Steelworks trocam pela lista do IE em código (o {@code VillagerTradesEvent}), não pelos
 * conjuntos de trocas em dados da 26.4 — três das trocas do IE não cabem lá.
 */
@Mixin(Villager.class)
public abstract class VillagerMixin {
    @Shadow
    private void updateSpecialPrices(Player player) {
    }

    @Inject(method = "updateTrades", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$steelworksTrades(ServerLevel level, CallbackInfo ci) {
        Villager self = (Villager) (Object) this;
        if (!SWVillagers.addTrades(self)) return;
        // o fim do updateTrades da 26.4: o preço especial de quem está trocando já vale para as novas
        Player trading = self.getTradingPlayer();
        if (trading != null) this.updateSpecialPrices(trading);
        ci.cancel();
    }
}
