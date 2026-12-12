package net.industrialnexus.steelworks.item.bullet;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.entity.RevolverShotHoming;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** O cartucho teleguiado ({@code HomingBullet}): 10 de dano, num tiro que procura o alvo sozinho. */
public class HomingBullet extends DamagingBullet {
    public HomingBullet() {
        super(Bullets.REVOLVER_HOMING, Bullets.REVOLVER_HOMING_TURRET, () -> 10.0, false, false, () -> new ItemStack(SWItems.EMPTY_CASING.get()));
    }

    @Override
    public Entity projectile(@Nullable Player shooter, ItemStack bullet, Entity projectile, boolean charged) {
        Vec3 motion = projectile.getDeltaMovement();
        RevolverShotHoming shot = shooter != null
                ? new RevolverShotHoming(projectile.level(), shooter, motion.x * 1.5, motion.y * 1.5, motion.z * 1.5, bullet)
                : new RevolverShotHoming(projectile.level(), projectile.getX(), projectile.getY(), projectile.getZ(), 0.0, 0.0, 0.0, bullet);
        shot.setDeltaMovement(motion);
        // como no IE: o tiro trocado recebe o «carregado» da criação, que é sempre falso; os tubos elétricos não passam
        shot.setElectro(charged);
        return shot;
    }
}
