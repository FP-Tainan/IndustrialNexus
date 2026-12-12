package net.industrialnexus.nexus.mixin;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Quantos bichos o projétil atravessa: o disco de serra do canhão elétrico corta três ({@code AbstractArrowAccess} do IE). */
@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {
    @Invoker("setPierceLevel")
    void industrialnexus$setPierceLevel(byte level);
}
