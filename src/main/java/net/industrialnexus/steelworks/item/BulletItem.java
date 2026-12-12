package net.industrialnexus.steelworks.item;

import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.entity.RevolverShot;
import net.industrialnexus.steelworks.item.bullet.Bullet;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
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

    /** O nome que o tipo dá (o frasco de arremesso, o persistente). */
    @Override
    public Component getName(ItemStack stack) {
        String id = this.type.descriptionId(stack, this.getDescriptionId());
        return id.equals(this.getDescriptionId()) ? super.getName(stack) : Component.translatable(id);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        this.type.appendTooltip(stack, tooltip);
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
