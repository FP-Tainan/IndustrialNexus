package net.industrialnexus.steelworks.item.bullet;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.entity.RevolverShot;
import net.industrialnexus.steelworks.entity.RevolverShotHoming;
import net.industrialnexus.steelworks.entity.WolfpackShot;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O cartucho matilha ({@code WolfpackBullet}): fere com 4 e, onde acerta, solta seis tiros teleguiados em roda, que
 * perseguem quem levou o tiro. Os lobos de quem atirou, num raio de 32 blocos, ganham velocidade e força II por 10
 * segundos e vão atrás do alvo (ou de quem o dono feriu por último).
 */
public class WolfpackBullet extends DamagingBullet {
    public WolfpackBullet() {
        super(Bullets.REVOLVER_WOLFPACK, Bullets.REVOLVER_WOLFPACK_TURRET, () -> 4.0, false, false, () -> new ItemStack(SWItems.EMPTY_SHELL.get()));
    }

    @Override
    public void onHitTarget(Level level, HitResult hit, @Nullable UUID shooterId, Entity projectile, boolean headshot, ItemStack bullet) {
        super.onHitTarget(level, hit, shooterId, projectile, headshot, bullet);
        if (!(level instanceof ServerLevel server)) return;
        Entity shooter = shooter(server, shooterId, projectile);
        LivingEntity livingHit = hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity living ? living : null;
        ItemStack shotBullet = projectile instanceof RevolverShot shot ? shot.bullet() : bullet;
        Vec3 axis = projectile.getDeltaMovement().scale(-1.0);
        int split = 6;
        for (int i = 0; i < split; i++) {
            Vec3 dir = ringDirection(i * (360.0F / split), axis);
            WolfpackShot part = shooter instanceof LivingEntity living
                    ? new WolfpackShot(server, living, dir.x * 1.5, dir.y * 1.5, dir.z * 1.5, shotBullet)
                    : new WolfpackShot(server, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, shotBullet);
            if (livingHit != null) part.targetOverride = livingHit;
            part.setPos(hit.getLocation().x + dir.x, hit.getLocation().y + dir.y, hit.getLocation().z + dir.z);
            part.setDeltaMovement(dir.scale(0.375));
            server.addFreshEntity(part);
        }
        if (shooter instanceof Player player) empowerWolves(server, hit, player, livingHit);
    }

    /**
     * {@code Matrix4.rotate(angle, v)} aplicado em (0, 1, 0), como o IE faz: o ângulo vai em radianos (0, 60, 120...
     * tomados como radianos, não graus) e o eixo é o movimento sem normalizar. Daí a roda não ser uma roda de verdade; é
     * a conta do IE.
     */
    static Vec3 ringDirection(double angle, Vec3 axis) {
        double c = Math.cos(angle), s = Math.sin(angle), mc = 1.0 - c;
        double x = axis.x, y = axis.y, z = axis.z;
        return new Vec3(x * y * mc - z * s, y * y * mc + c, y * z * mc + x * s);
    }

    /** {@code empowerWolves}. */
    public static void empowerWolves(ServerLevel level, HitResult hit, Player player, @Nullable LivingEntity hitTarget) {
        LivingEntity possibleTarget = hitTarget != null ? hitTarget : player.getLastHurtMob();
        AABB box = new AABB(hit.getLocation(), hit.getLocation()).inflate(32.0);
        for (Wolf wolf : level.getEntitiesOfClass(Wolf.class, box, wolf -> RevolverShotHoming.isAllied(player, wolf))) {
            if (player.equals(wolf.getOwner()) && possibleTarget != null && wolf.getTarget() == null
                    && !RevolverShotHoming.isAllied(player, possibleTarget)) {
                wolf.setTarget(possibleTarget);
            }
            wolf.addEffect(new MobEffectInstance(MobEffects.SPEED, 200));
            wolf.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 1));
        }
    }
}
