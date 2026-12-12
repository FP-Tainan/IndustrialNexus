package net.industrialnexus.steelworks.item;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.entity.RevolverShot;
import net.industrialnexus.steelworks.item.bullet.Bullet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Um cartucho ({@code BulletItem}): o tipo dele diz o que o tiro faz e o que fica no tambor. */
public class BulletItem extends Item {
    private final Bullet type;

    public BulletItem(Bullet type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public Bullet type() {
        return this.type;
    }

    /** {@code createBullet}: o projétil sai um passo à frente do ponto de partida, na direção dada, levando o cartucho. */
    public Entity createBullet(Level level, @Nullable Player shooter, Vec3 start, Vec3 direction, ItemStack bullet, boolean electro) {
        RevolverShot shot = new RevolverShot(level, start.x + direction.x, start.y + direction.y, start.z + direction.z,
                direction.x, direction.y, direction.z, bullet.copyWithCount(1));
        shot.setElectro(electro);
        shot.setOwner(shooter);
        return this.type.projectile(shooter, bullet, shot, false);
    }
}
