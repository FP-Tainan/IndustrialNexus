package net.industrialnexus.steelworks.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Eletrodo de grafite ({@code GraphiteElectrodeItem} do IE): o forno a arco gasta um ponto por tique de trabalho, e a
 * dica mostra a integridade que resta. Desvio: o IE empilha até 16; aqui, como todo item que se gasta, um só.
 */
public class GraphiteElectrodeItem extends Item {
    /** {@code arcfurnace_electrodeDamage}: oito dias de jogo seguidos. */
    public static final int LIFETIME = 96_000;

    public GraphiteElectrodeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        float integrity = 1.0F - (float) stack.getDamageValue() / Math.max(1, stack.getMaxDamage());
        tooltip.accept(Component.translatable("desc.industrialnexus.steelworks.electrode_integrity", String.format("%.2f", 100.0F * integrity))
                .withStyle(ChatFormatting.GRAY));
    }
}
