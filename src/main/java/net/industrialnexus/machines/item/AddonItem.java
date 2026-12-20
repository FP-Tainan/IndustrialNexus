package net.industrialnexus.machines.item;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Addons instalados nos slots da aba direita da GUI: alcance (+1 a +12 de raio nas máquinas com área, um por
 * máquina), velocidade (níveis 1 e 2, no lugar dos upgrades da TeslaCoreLib) e tosquia de folhas (coletor de plantas) e filtro de adultos
 * (separador de filhotes e abatedouro).
 */
public class AddonItem extends Item {
    public enum Type { RANGE, SPEED, LEAF_SHEARING, ADULT_FILTER, ENERGY_FIELD, FORTUNE, ITEM_TRANSFER, FLUID_TRANSFER, REDSTONE_CONTROL, FILTER_CAPACITY, FILTER_INVERTER, FUZZY_MATCH }

    private final Type type;
    private final int tier;

    public AddonItem(Properties properties, Type type, int tier) {
        super(properties.stacksTo(1));
        this.type = type;
        this.tier = tier;
    }

    public Type type() {
        return this.type;
    }

    public int tier() {
        return this.tier;
    }

    public boolean canInstall(MachineBlockEntity machine) {
        return machine.addonTier(this.type) == 0 && machine.acceptsAddon(this.type);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(switch (this.type) {
            case RANGE -> Component.translatable("tooltip.industrialnexus.range_addon", this.tier).withStyle(ChatFormatting.GRAY);
            case SPEED -> Component.translatable("tooltip.industrialnexus.speed_upgrade", this.tier).withStyle(ChatFormatting.GRAY);
            case LEAF_SHEARING -> Component.translatable("tooltip.industrialnexus.leaf_shearing").withStyle(ChatFormatting.GRAY);
            case ADULT_FILTER -> Component.translatable("tooltip.industrialnexus.adult_filter").withStyle(ChatFormatting.GRAY);
            case ENERGY_FIELD -> Component.translatable("tooltip.industrialnexus.energy_field_addon").withStyle(ChatFormatting.GRAY);
            case FORTUNE -> Component.translatable("tooltip.industrialnexus.fortune_addon").withStyle(ChatFormatting.GRAY);
            case ITEM_TRANSFER, FLUID_TRANSFER -> Component.translatable("tooltip.industrialnexus.transfer_addon").withStyle(ChatFormatting.GRAY);
            case REDSTONE_CONTROL -> Component.translatable("tooltip.industrialnexus.redstone_card").withStyle(ChatFormatting.GRAY);
            case FILTER_CAPACITY -> Component.translatable("tooltip.industrialnexus.capacity_card").withStyle(ChatFormatting.GRAY);
            case FILTER_INVERTER -> Component.translatable("tooltip.industrialnexus.inverter_card").withStyle(ChatFormatting.GRAY);
            case FUZZY_MATCH -> Component.translatable("tooltip.industrialnexus.fuzzy_card").withStyle(ChatFormatting.GRAY);
        });
    }
}
