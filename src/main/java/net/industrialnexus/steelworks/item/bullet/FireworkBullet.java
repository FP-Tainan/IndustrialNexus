package net.industrialnexus.steelworks.item.bullet;

import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O cartucho de fogos ({@code FireworkBullet}): dispara um foguete de verdade, com as cargas do foguete que o encheu
 * (o componente {@code fireworks}, que a dica do jogo já mostra), a 1,6 por tique e no baque surdo do explosivo.
 */
public class FireworkBullet implements Bullet {
    /** O que o cartucho vazio leva: um foguete de voo 1 sem cargas. */
    public static final Fireworks DEFAULT = new Fireworks(1, List.of());

    @Override
    public Entity projectile(@Nullable Player shooter, ItemStack bullet, Entity projectile, boolean charged) {
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, bullet.getOrDefault(DataComponents.FIREWORKS, DEFAULT));
        FireworkRocketEntity firework = new FireworkRocketEntity(projectile.level(), rocket, projectile.getX(), projectile.getY(), projectile.getZ(), true);
        Vec3 motion = projectile.getDeltaMovement();
        firework.shoot(motion.x, motion.y, motion.z, 1.6F, 1.0F);
        return firework;
    }

    @Override
    public void onHitTarget(Level level, HitResult hit, @Nullable UUID shooter, Entity projectile, boolean headshot, ItemStack bullet) {}

    @Override
    public ItemStack casing(ItemStack bullet) {
        return new ItemStack(SWItems.EMPTY_SHELL.get());
    }

    @Override
    public @Nullable SoundEvent sound() {
        return Bullets.FIRE_THUMP;
    }

    @Override
    public boolean validForTurret() {
        return true;
    }
}
