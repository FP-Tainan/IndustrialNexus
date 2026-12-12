package net.industrialnexus.steelworks.entity.illager;

import net.industrialnexus.steelworks.item.BulletItem;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * O revólver do Comando ({@code RevolverAttackGoal} do IE): entre 6 e 9 segundos de escudo, baixa-o e atira, um tiro a
 * cada 1 a 2 segundos, até gastar o tambor (4 balas; 8 nos ataques com sorte); de escudo erguido, recarrega uma bala por
 * segundo, com o som da recarga ao fim.
 */
public class RevolverAttackGoal<T extends Commando> extends ShieldCombatGoal<T> {
    private int bulletCount = 0;
    private int maxBullets;

    public RevolverAttackGoal(T mob, float attackRadius, int maxBullets) {
        super(mob, attackRadius, new IntRange(120, 180), new IntRange(20, 40));
        this.maxBullets = maxBullets;
    }

    public void setMaxBullets(int maxBullets) {
        this.maxBullets = maxBullets;
    }

    public int maxBullets() {
        return this.maxBullets;
    }

    /** As balas gastas do tambor, que voltam uma por segundo de escudo erguido. */
    public int bulletCount() {
        return this.bulletCount;
    }

    @Override
    protected boolean isHoldingWeapon() {
        return this.mob.isHolding(stack -> stack.getItem() instanceof RevolverItem);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.combatState == State.STRAFE && this.bulletCount > 0 && this.mob.tickCount % 20 == 0 && --this.bulletCount == 0) {
            this.mob.level().playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), RevolverItem.RELOAD, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (this.combatState == State.ATTACK && !this.mob.isAiming()) this.mob.setAiming(true);
        if (this.combatState != State.ATTACK && this.mob.isAiming()) this.mob.setAiming(false);
    }

    /** As balas do Comando, como as do IE, saem sem dono (o IE só passa o atirador quando é jogador). */
    @Override
    boolean performAttack() {
        ItemStack revolver = this.mob.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack bullet = this.mob.getRevolverAmmo();
        // no IE, um Comando sem munição (que nunca passou pelo finalizeSpawn) derruba o jogo aqui; este só não atira
        if (bullet.getItem() instanceof BulletItem bulletItem && this.mob.level() instanceof ServerLevel level) {
            RevolverItem.fireProjectile(level, this.mob, revolver, bulletItem, bullet);
        }
        this.bulletCount++;
        return this.bulletCount >= this.maxBullets;
    }
}
