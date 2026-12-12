package net.industrialnexus.steelworks.item;

import java.util.Map;
import java.util.function.Consumer;

import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Cano, tambor ou cão do revólver ({@code RevolverpartItem}). Os feitos na bancada são comuns; os achados ou comprados
 * trazem qualidades, que dão nome e cor à peça e passam para o revólver montado.
 */
public class RevolverPartItem extends Item {
    public RevolverPartItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        RevolverPerks perks = stack.get(SWComponents.REVOLVER_PERKS.get());
        return perks != null ? RevolverPerk.formattedName(name, perks.perks()) : name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        for (Map.Entry<RevolverPerk, Double> entry : stack.getOrDefault(SWComponents.REVOLVER_PERKS.get(), RevolverPerks.EMPTY).perks().entrySet()) {
            tooltip.accept(Component.literal("  ").append(entry.getKey().display(entry.getValue())));
        }
    }
}
