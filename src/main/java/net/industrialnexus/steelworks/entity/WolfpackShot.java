package net.industrialnexus.steelworks.entity;

import net.industrialnexus.steelworks.item.bullet.Bullets;
import net.industrialnexus.steelworks.item.bullet.WolfpackBullet;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Um dos seis tiros que a matilha solta ({@code WolfpackShotEntity}): teleguiado mais lento (começa aos 15 tiques e vira
 * 0,1875 por tique), fere com 8 sem respeitar o tempo de invulnerabilidade e atiça os lobos de quem atirou.
 */
public class WolfpackShot extends RevolverShotHoming {
    /** {@code bulletDamage_WolfpackPart}. */
    public static final float DAMAGE = 8.0F;

    public WolfpackShot(EntityType<? extends WolfpackShot> type, Level level) {
        super(type, level);
        this.trackCountdown = 15;
        this.redirectionSpeed = 0.1875;
    }

    public WolfpackShot(Level level, double x, double y, double z, double ax, double ay, double az, ItemStack bullet) {
        super(SWEntities.WOLFPACK_SHOT.get(), level, x, y, z, ax, ay, az, bullet);
        this.trackCountdown = 15;
        this.redirectionSpeed = 0.1875;
    }

    public WolfpackShot(Level level, LivingEntity shooter, double ax, double ay, double az, ItemStack bullet) {
        super(SWEntities.WOLFPACK_SHOT.get(), level, shooter, ax, ay, az, bullet);
        this.trackCountdown = 15;
        this.redirectionSpeed = 0.1875;
    }

    @Override
    protected void onHit(HitResult hit) {
        if (this.level() instanceof ServerLevel server && hit instanceof EntityHitResult entityHit) {
            Entity target = entityHit.getEntity();
            net.industrialnexus.steelworks.item.bullet.DamagingBullet.resetHurt(target);
            Entity shooter = this.getOwner();
            target.hurtServer(server, Bullets.WOLFPACK.source(server, this, shooter), DAMAGE);
            if (shooter instanceof Player player) {
                WolfpackBullet.empowerWolves(server, hit, player, target instanceof LivingEntity living ? living : null);
            }
        }
        this.discard();
    }
}
