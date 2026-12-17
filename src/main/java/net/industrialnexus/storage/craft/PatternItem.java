package net.industrialnexus.storage.craft;

import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** Padrão gravado: guarda uma receita de bancada ({@link CraftPattern}) para os montadores da rede. */
public class PatternItem extends Item {
    public PatternItem(Properties properties) {
        super(properties);
    }

    public static @Nullable CraftPattern pattern(ItemStack stack) {
        return stack.getItem() instanceof PatternItem ? stack.get(ASComponents.PATTERN.get()) : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        CraftPattern pattern = pattern(stack);
        if (pattern == null) return;
        tooltip.accept(Component.translatable("tooltip.industrialnexus.pattern.makes", pattern.output().amount(),
                pattern.output().variant().toStack().getHoverName()).withStyle(ChatFormatting.GRAY));
        if (pattern.processing()) tooltip.accept(Component.translatable("tooltip.industrialnexus.pattern.processing").withStyle(ChatFormatting.BLUE));
        pattern.needs().forEach((variant, amount) -> tooltip.accept(Component.translatable("tooltip.industrialnexus.pattern.uses",
                amount, variant.toStack().getHoverName()).withStyle(ChatFormatting.DARK_GRAY)));
    }
}
