package net.industrialnexus.steelworks.entity.illager;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.level.Level;

/**
 * A base dos illagers do IE ({@code EngineerIllager}): o que leva na cabeça (o estandarte do capitão) sempre cai, o resto
 * nunca; de braços cruzados, ou para o alto quando comemora.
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
}
