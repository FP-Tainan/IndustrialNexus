package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.logic.CrateDisguise;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Incógnito encurta a distância em que os bichos enxergam ({@code CrateItem.adjustVisibility} do IE). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
    private void industrialnexus$incognito(ServerLevel level, Entity looking, CallbackInfoReturnable<Double> info) {
        double factor = CrateDisguise.visibility((LivingEntity) (Object) this);
        if (factor != 1.0) info.setReturnValue(info.getReturnValueD() * factor);
    }
}
