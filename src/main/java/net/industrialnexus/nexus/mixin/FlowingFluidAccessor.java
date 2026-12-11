package net.industrialnexus.nexus.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Se o fluido refaz fonte sozinho (a água, pela regra do jogo): a bomba do Steelworks só esvazia de bloco em bloco o
 * que não refaz, e tira sem fim do que refaz ({@code FluidState.canConvertToSource} do NeoForge).
 */
@Mixin(FlowingFluid.class)
public interface FlowingFluidAccessor {
    @Invoker("canConvertToSource")
    boolean industrialnexus$canConvertToSource(ServerLevel level);
}
