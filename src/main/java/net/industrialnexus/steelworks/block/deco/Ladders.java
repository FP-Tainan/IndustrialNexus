package net.industrialnexus.steelworks.block.deco;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** {@code IELadderBlock.applyLadderLogic}: quem está dentro de um bloco de subir escorrega devagar e sobe empurrando. */
public final class Ladders {
    private Ladders() {}

    public static void applyLadderLogic(Entity entity) {
        if (!(entity instanceof LivingEntity living) || living.onClimbable()) return;
        Vec3 motion = entity.getDeltaMovement();
        double max = 0.15F;
        motion = new Vec3(Math.clamp(motion.x, -max, max), Math.max(motion.y, -max), Math.clamp(motion.z, -max, max));
        entity.resetFallDistance();
        if (motion.y < 0.0 && entity instanceof Player && entity.isShiftKeyDown()) motion = new Vec3(motion.x, 0.0, motion.z);
        else if (entity.horizontalCollision) motion = new Vec3(motion.x, 0.2, motion.z);
        entity.setDeltaMovement(motion);
    }
}
