package net.industrialnexus.steelworks.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.entity.BannerPattern;

import java.util.function.Consumer;

/**
 * Figura para estandarte do IE ({@code BannerPatternItem} da 1.21): leva ao tear as figuras da etiqueta dela. A 26.4
 * tirou do jogo a linha cinza com o nome da figura; aqui ela fica, como no IE. Empilha até 64, como lá.
 */
public class BannerPatternItem extends Item {
    public BannerPatternItem(Properties properties, TagKey<BannerPattern> patterns) {
        super(properties.delayedComponent(DataComponents.PROVIDES_BANNER_PATTERNS, context -> context.getOrThrow(patterns)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
