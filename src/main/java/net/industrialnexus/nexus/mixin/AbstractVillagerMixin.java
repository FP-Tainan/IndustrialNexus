package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.village.SWVillagers;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fatia 8q: depois de cada troca, a peça de revólver e o mapa de veio se refazem (o {@code TradeWithVillagerEvent} do IE). */
@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerMixin {
    @Inject(method = "notifyTrade", at = @At("TAIL"))
    private void industrialnexus$steelworksReroll(MerchantOffer offer, CallbackInfo ci) {
        SWVillagers.onTrade((AbstractVillager) (Object) this, offer);
    }
}
