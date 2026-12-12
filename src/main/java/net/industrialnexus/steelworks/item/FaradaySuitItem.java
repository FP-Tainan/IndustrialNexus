package net.industrialnexus.steelworks.item;

import java.util.Map;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;

/**
 * Traje de Faraday ({@code FaradaySuitItem}). Com as quatro peças, o choque de fio e o da bobina em meia força não
 * fazem nada; o da bobina em força total derrete o traje: cada peça soma 20% ao dano e perde 2 de durabilidade.
 */
public class FaradaySuitItem extends Item implements ElectricEquipment {
    private final ArmorType type;

    public FaradaySuitItem(ArmorType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public void onStrike(ItemStack equipped, EquipmentSlot slot, LivingEntity owner, Map<String, Object> cache, Strike strike) {
        if (!strike.hurts) return;
        if (strike.level < 1.75F) {
            int worn = (Integer) cache.getOrDefault("faraday", 0) | 1 << bit();
            cache.put("faraday", worn);
            if (worn == 15) strike.damage = 0.0F;
        } else {
            strike.damage *= 1.2F;
            if (!(owner instanceof Player player) || !player.getAbilities().instabuild) equipped.hurtAndBreak(2, owner, slot);
        }
    }

    /** A ordem do {@code ArmorItem.Type} da 1.21: capacete, peitoral, calças, botas. */
    private int bit() {
        return switch (this.type) {
            case HELMET -> 0;
            case CHESTPLATE -> 1;
            case LEGGINGS -> 2;
            case BOOTS -> 3;
            case BODY -> 4;
        };
    }
}
