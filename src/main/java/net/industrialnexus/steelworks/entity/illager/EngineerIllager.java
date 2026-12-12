package net.industrialnexus.steelworks.entity.illager;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A base dos illagers do IE ({@code EngineerIllager}): o que leva na cabeça (o estandarte do capitão) sempre cai, o resto
 * nunca; braços soltos, ou para o alto quando comemora; e o escudo derrubado por quem bate com machado.
 */
public abstract class EngineerIllager extends AbstractIllager {
    protected EngineerIllager(EntityType<? extends AbstractIllager> type, Level level) {
        super(type, level);
        // {@code getEquipmentDropChance}: 2 na cabeça (cai sempre, sem estrago), 0 no resto
        for (EquipmentSlot slot : EquipmentSlot.values()) this.setDropChance(slot, slot == EquipmentSlot.HEAD ? 2.0F : 0.0F);
    }

    @Override
    public IllagerArmPose getArmPose() {
        return this.isCelebrating() ? IllagerArmPose.CELEBRATING : IllagerArmPose.NEUTRAL;
    }

    /**
     * {@code blockUsingShield}: a arma de quem bate derruba o escudo (o {@code canDisableShield} do NeoForge; na 26.4, o
     * mesmo teste que o jogador faz: segundos de escudo derrubado maiores que zero, os do machado).
     */
    @Override
    protected void blockUsingItem(ServerLevel level, LivingEntity attacker, DamageSource source, float damage, boolean fullyBlocked) {
        super.blockUsingItem(level, attacker, source, damage, fullyBlocked);
        if (attacker.getSecondsToDisableBlocking() > 0.0F) this.disableShield();
    }

    public void disableShield() {
        ShieldCombatGoal<?> goal = this.shieldGoal();
        if (goal != null) goal.disableShield();
    }

    /** O combate de escudo, se este illager tem um (o Fuzileiro não tem). */
    public @Nullable ShieldCombatGoal<?> shieldGoal() {
        for (WrappedGoal goal : this.goalSelector.getAvailableGoals()) {
            if (goal.getGoal() instanceof ShieldCombatGoal<?> shieldGoal) return shieldGoal;
        }
        return null;
    }
}
