package net.industrialnexus.steelworks.item.bullet;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.entity.RevolverShotFlare;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O cartucho sinalizador ({@code FlareBullet}): troca o tiro por um sinalizador da cor dele. A cor vem tingida como o
 * couro ({@code dyed_color}), na bancada com corantes; de fábrica, um vermelho alaranjado.
 */
public class FlareBullet implements Bullet {
    @Override
    public Entity projectile(@Nullable Player shooter, ItemStack bullet, Entity projectile, boolean charged) {
        Vec3 motion = projectile.getDeltaMovement();
        RevolverShotFlare flare = shooter != null
                ? new RevolverShotFlare(projectile.level(), shooter, motion.x * 1.5, motion.y * 1.5, motion.z * 1.5, bullet)
                : new RevolverShotFlare(projectile.level(), projectile.getX(), projectile.getY(), projectile.getZ(), 0.0, 0.0, 0.0, bullet);
        flare.setDeltaMovement(motion);
        // como no IE: o tiro trocado recebe o «carregado» da criação, que é sempre falso; os tubos elétricos não passam
        flare.setElectro(charged);
        return flare;
    }

    @Override
    public void onHitTarget(Level level, HitResult hit, @Nullable UUID shooter, Entity projectile, boolean headshot, ItemStack bullet) {}

    @Override
    public ItemStack casing(ItemStack bullet) {
        return new ItemStack(SWItems.EMPTY_SHELL.get());
    }

    @Override
    public boolean validForTurret() {
        return true;
    }

    /** {@code flareColour}: a cor em hexadecimal, pintada dela mesma. */
    @Override
    public void appendTooltip(ItemStack bullet, Consumer<Component> tooltip) {
        int colour = DyedItemColor.getOrDefault(bullet, RevolverShotFlare.DEFAULT_COLOUR) & 0xFFFFFF;
        tooltip.accept(Component.translatable("desc.industrialnexus.bullet.flare_colour").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("#" + String.format(Locale.ROOT, "%06X", colour)).withStyle(style -> style.withColor(TextColor.fromRgb(colour)))));
    }
}
