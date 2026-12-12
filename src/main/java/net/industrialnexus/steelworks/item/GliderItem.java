package net.industrialnexus.steelworks.item;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Planador dobrável ({@code GliderItem}): vestido no peito, plana como o élitro, sem foguete. Gasta mais que o élitro:
 * um ponto a cada segundo planando, três se vai rápido demais (com o aviso e o rangido); conserta-se com tecido de
 * cânhamo.
 */
public class GliderItem extends Item {
    /** O rangido de quem plana rápido demais ({@code IESounds.glider}). */
    public static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("glider"));
    public static final TagKey<Item> FABRIC_HEMP = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "fabric_hemp"));

    public GliderItem(Properties properties) {
        super(properties.stacksTo(1).durability(216).repairable(FABRIC_HEMP)
                .component(DataComponents.GLIDER, Unit.INSTANCE)
                .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).setEquipSound(SoundEvents.ARMOR_EQUIP_GENERIC)
                        .setDamageOnHurt(false).setSwappable(false).build())
                .dispensed(DispenseBehaviorIds.EQUIPMENT));
    }

    /** {@code use}: veste se o peito está vazio; com outra coisa no peito, não troca. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        EquipmentSlot slot = player.getEquipmentSlotForItem(held);
        if (!player.getItemBySlot(slot).isEmpty()) return InteractionResult.FAIL;
        player.setItemSlot(slot, held.copy());
        if (!level.isClientSide()) player.awardStat(Stats.ITEM_USED.get(this));
        held.setCount(0);
        return InteractionResult.SUCCESS;
    }

    /**
     * {@code elytraFlightTick} (no servidor, no lugar do desgaste do élitro): a cada meio segundo vê a velocidade; acima de
     * 1,5 bloco por tique avisa, e de três em três segundos range. O desgaste vem a cada segundo, com um a mais se ele
     * acabou de chegar ao fim.
     */
    public static void flightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        int next = flightTicks + 1;
        if (next % 10 != 0) return;
        double speed = entity.getDeltaMovement().length();
        int damage = speed > 1.5 ? 3 : 1;
        if (damage > 1 && entity instanceof Player player) {
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.glider.too_fast"));
        }
        if (damage > 1 && (next + 40) % 60 == 0) {
            entity.level().playSound(null, entity, SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (next % 20 == 0) {
            stack.hurtAndBreak(damage, entity, EquipmentSlot.CHEST);
            if (damage > 1 && stack.nextDamageWillBreak()) stack.hurtAndBreak(1, entity, EquipmentSlot.CHEST);
        }
        entity.gameEvent(GameEvent.ELYTRA_GLIDE);
    }
}
