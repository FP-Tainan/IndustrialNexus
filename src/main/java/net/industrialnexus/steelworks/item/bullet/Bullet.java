package net.industrialnexus.steelworks.item.bullet;

import java.util.UUID;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * Um tipo de cartucho ({@code BulletHandler.IBullet} do IE). O que o IE guardava como dado do cartucho (a cor do
 * sinalizador, a poção, o fogo de artifício) aqui fica nos componentes da própria pilha, que o tiro leva consigo.
 */
public interface Bullet {
    /** Quantos projéteis saem de um disparo (o chumbinho solta dez). */
    default int projectileCount(@Nullable Player shooter) {
        return 1;
    }

    /** Ajustes no projétil recém-criado (gravidade, alcance) ou outro no lugar dele. */
    default Entity projectile(@Nullable Player shooter, ItemStack bullet, Entity projectile, boolean charged) {
        return projectile;
    }

    /** O que acontece quando o projétil acerta um bloco ou alguém. */
    void onHitTarget(Level level, HitResult hit, @Nullable UUID shooter, Entity projectile, boolean headshot, ItemStack bullet);

    /** O que fica no tambor depois do disparo: a cápsula ou o estojo vazio. */
    ItemStack casing(ItemStack bullet);

    /** Se a torreta de bala aceita este cartucho. */
    default boolean validForTurret() {
        return false;
    }

    /** O som do disparo; {@code null} é o tiro do revólver. */
    default @Nullable SoundEvent sound() {
        return null;
    }

    /** {@code getTranslationKey}: o nome do cartucho (o frasco muda com a poção que leva). */
    default String descriptionId(ItemStack bullet, String base) {
        return base;
    }

    /** {@code addTooltip}: as linhas da dica que os componentes do jogo não escrevem sozinhos. */
    default void appendTooltip(ItemStack bullet, Consumer<Component> tooltip) {}
}
