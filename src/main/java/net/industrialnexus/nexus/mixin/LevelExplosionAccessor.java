package net.industrialnexus.nexus.mixin;

import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** As partículas de bloco das explosões do jogo, para o estrondo do barril de pólvora do Steelworks ser igual. */
@Mixin(Level.class)
public interface LevelExplosionAccessor {
    @Accessor("DEFAULT_EXPLOSION_BLOCK_PARTICLES")
    static WeightedList<ExplosionParticleInfo> industrialnexus$blockParticles() {
        throw new AssertionError();
    }
}
