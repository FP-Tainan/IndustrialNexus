package net.industrialnexus.nexus.mixin;

import net.industrialnexus.steelworks.logic.CrateDisguise;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Ninguém mira o jogador de disfarce completo ({@code CrateItem.preventTargeting} do IE). */
@Mixin(Mob.class)
public abstract class MobMixin {
    @ModifyVariable(method = "setTarget", at = @At("HEAD"), argsOnly = true)
    private @Nullable LivingEntity industrialnexus$incognito(@Nullable LivingEntity target) {
        return CrateDisguise.hidden(target) ? null : target;
    }
}
