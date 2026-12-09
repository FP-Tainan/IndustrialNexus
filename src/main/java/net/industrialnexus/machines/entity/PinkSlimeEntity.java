package net.industrialnexus.machines.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.Level;

/**
 * Slime rosa ({@code EntityPinkSlime}): nasce do fluido de slime rosa e não aparece sozinho no mundo. Os pedaços que
 * saem quando ele se divide também são rosa, e o menor solta slime rosa (loot table {@code entities/pink_slime}).
 */
public class PinkSlimeEntity extends Slime {
    public PinkSlimeEntity(EntityType<? extends Slime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.END_ROD;
    }
}
