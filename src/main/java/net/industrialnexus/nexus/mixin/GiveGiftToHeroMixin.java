package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.village.SWVillagers;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.behavior.GiveGiftToHero;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fatia 8q: o presente ao herói da aldeia das profissões do Steelworks (o IE põe no mapa {@code GIFTS}, que na 26.4 é imutável). */
@Mixin(GiveGiftToHero.class)
public abstract class GiveGiftToHeroMixin {
    @Inject(method = "getLootTableToThrow", at = @At("HEAD"), cancellable = true)
    private static void industrialnexus$steelworksGift(Villager villager, CallbackInfoReturnable<ResourceKey<LootTable>> cir) {
        if (villager.isBaby()) return;
        ResourceKey<LootTable> gift = SWVillagers.heroGift(villager.getVillagerData().profession());
        if (gift != null) cir.setReturnValue(gift);
    }
}
