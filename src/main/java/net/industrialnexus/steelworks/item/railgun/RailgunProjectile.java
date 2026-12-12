package net.industrialnexus.steelworks.item.railgun;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * O que o canhão elétrico sabe fazer com uma munição ({@code RailgunHandler.IRailgunProjectile} do IE): que projétil sai,
 * quanto pesa, quanto fere, o que o acerto faz e a chance de a vareta se partir ao bater num bloco.
 */
public interface RailgunProjectile {
    /** O projétil que sai; o normal é o tiro do canhão já pronto ({@code defaultProjectile}). */
    default Entity projectile(@Nullable Player shooter, ItemStack ammo, Entity defaultProjectile) {
        return defaultProjectile;
    }

    /** O peso: a gravidade do tiro é 0,005 vezes isto. */
    default double gravity() {
        return 1.0;
    }

    default double damage(Level level, Entity target, @Nullable UUID shooter, Entity projectile) {
        return 0.0;
    }

    /** Uma fonte de dano própria; nula usa a do canhão. */
    default @Nullable DamageSource damageSource(Level level, Entity target, @Nullable UUID shooter, Entity projectile) {
        return null;
    }

    default void onHitTarget(Level level, HitResult target, @Nullable UUID shooter, Entity projectile) {}

    default double breakChance(@Nullable UUID shooter, ItemStack ammo) {
        return 0.25;
    }

    default boolean validForTurret() {
        return false;
    }

    /**
     * As cores do tiro em voo ({@code RailgunRenderColors}): anéis ao longo da vareta, cada um com o mesmo número de
     * faixas de lado a lado; o primeiro é a ponta, o último o fim.
     */
    final class RenderColors {
        private final int[][] rings;

        public RenderColors(int[]... rings) {
            if (rings.length == 0) throw new IllegalArgumentException("o tiro do canhão precisa de ao menos um anel");
            for (int[] ring : rings) {
                if (ring.length != rings[0].length) throw new IllegalArgumentException("todos os anéis do tiro precisam da mesma largura");
            }
            this.rings = rings;
        }

        /** Um anel só. */
        public RenderColors(int... colour) {
            this(new int[][] {colour});
        }

        public int ringCount() {
            return this.rings.length;
        }

        public int gradientLength() {
            return this.rings[0].length;
        }

        public int ring(int lengthIdx, int widthIdx) {
            return this.rings[lengthIdx][widthIdx];
        }

        public int front(int widthIdx) {
            return this.rings[0][widthIdx];
        }

        public int back(int widthIdx) {
            return this.rings[this.rings.length - 1][widthIdx];
        }
    }

    /** A munição comum ({@code StandardRailgunProjectile}): dano e peso fixos, serve nas torretas, com as suas cores. */
    class Standard implements RailgunProjectile {
        private final double damage;
        private final double gravity;
        private @Nullable RenderColors colours;

        public Standard(double damage, double gravity) {
            this.damage = damage;
            this.gravity = gravity;
        }

        public Standard colours(RenderColors colours) {
            this.colours = colours;
            return this;
        }

        public @Nullable RenderColors colours() {
            return this.colours;
        }

        @Override
        public double gravity() {
            return this.gravity;
        }

        @Override
        public double damage(Level level, Entity target, @Nullable UUID shooter, Entity projectile) {
            return this.damage;
        }

        @Override
        public boolean validForTurret() {
            return true;
        }
    }
}
