package net.industrialnexus.storage.item;

import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.energy.content.item.ElectricItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Cajado Carregado: uma arma de mão que bate forte enquanto tem carga, e gasta um pouco dela a cada golpe. */
public class ChargedStaffItem extends ElectricItem {
    public static final long CAPACITY = EnergyUnits.fromCWh(4_000);
    public static final long HIT_ENERGY = EnergyUnits.fromCWh(40);
    public static final float DAMAGE_BONUS = 6.0F;

    public ChargedStaffItem(Properties properties) {
        super(properties, CAPACITY, 20_000, 220);
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        ItemStack weapon = source.getWeaponItem();
        return weapon != null && weapon.getItem() == this && EnergyItems.getStored(weapon) >= HIT_ENERGY ? DAMAGE_BONUS : 0.0F;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        EnergyItems.use(stack, HIT_ENERGY);
    }
}
