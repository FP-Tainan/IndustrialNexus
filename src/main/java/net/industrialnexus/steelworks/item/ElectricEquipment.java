package net.industrialnexus.steelworks.item;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Equipamento que reage a choque ({@code IElectricEquipment}): o traje de Faraday, e depois o gancho de fio e a lâmpada
 * fluorescente. Cada choque passa por tudo o que o bicho veste e segura, com um mapa comum a todas as peças.
 */
public interface ElectricEquipment {
    /** Nível do fio de cobre, de electrum e de aço desencapados ({@code ShockingWire}: {@code 0,5 · (1 + ordem)}). */
    static float wireLevel(int ordinal) {
        return 0.5F * (1 + ordinal);
    }

    /** Bobina de Tesla em meia força ({@code TC_LOW}) e em força total ({@code TC_HIGH}). */
    float TESLA_LOW = 0.25F;
    float TESLA_HIGH = 2.0F;
    /** O campo da bobina, para quem não levou o raio ({@code TC_FIELD}). */
    float TESLA_FIELD = -1.0F;

    /** Um choque: o dano, que as peças podem mudar, e o nível da fonte. {@code damage} nulo é o campo, sem raio. */
    final class Strike {
        public float damage;
        public final float level;
        public final boolean hurts;

        public Strike(float damage, float level, boolean hurts) {
            this.damage = damage;
            this.level = level;
            this.hurts = hurts;
        }
    }

    void onStrike(ItemStack equipped, EquipmentSlot slot, LivingEntity owner, Map<String, Object> cache, Strike strike);

    /** {@code IElectricEquipment.applyToEntity} com um {@code ElectricDamageSource}: devolve o dano que sobra. */
    static float strike(LivingEntity entity, float damage, float level) {
        Strike strike = new Strike(damage, level, true);
        apply(entity, strike);
        return strike.damage;
    }

    /** O campo da bobina de Tesla, sem dano. */
    static void field(LivingEntity entity, float level) {
        apply(entity, new Strike(0.0F, level, false));
    }

    private static void apply(LivingEntity entity, Strike strike) {
        Map<String, Object> cache = new HashMap<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof ElectricEquipment equipment) {
                equipment.onStrike(stack, slot, entity, cache, strike);
            }
        }
    }
}
