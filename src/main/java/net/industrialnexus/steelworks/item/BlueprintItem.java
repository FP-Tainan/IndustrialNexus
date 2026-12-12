package net.industrialnexus.steelworks.item;

import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Planta do engenheiro ({@code EngineersBlueprintItem}): na prancheta, mostra as receitas da sua categoria. A categoria
 * vai no componente {@link SWComponents#BLUEPRINT}.
 */
public class BlueprintItem extends Item {
    /** As categorias que já têm receitas portadas, na ordem da aba do criativo. */
    public static final List<String> CATEGORIES = List.of("components", "molds", "warning_sign", "bullet", "specialBullet", "bannerpatterns",
            "automatons");

    /** O Shift está apertado; o cliente troca, o servidor não mostra dicas. */
    public static BooleanSupplier shiftDown = () -> false;

    public BlueprintItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static String category(ItemStack stack) {
        String category = stack.get(SWComponents.BLUEPRINT.get());
        return category == null ? "" : category;
    }

    /** Uma planta de {@code category} ({@code BlueprintCraftingRecipe.getTypedBlueprint}). */
    public static ItemStack typed(Item item, String category) {
        ItemStack stack = new ItemStack(item);
        stack.set(SWComponents.BLUEPRINT.get(), category);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        String category = category(stack);
        if (category.isEmpty()) return;
        tooltip.accept(Component.translatableWithFallback("desc.industrialnexus.blueprint." + category, category).withStyle(ChatFormatting.GRAY));
        List<SWRecipes.Blueprint> recipes = SWRecipes.blueprints(category);
        if (recipes.isEmpty()) return;
        if (shiftDown.getAsBoolean()) {
            tooltip.accept(Component.translatable("desc.industrialnexus.blueprint.creates1").withStyle(ChatFormatting.GRAY));
            for (SWRecipes.Blueprint recipe : recipes) {
                tooltip.accept(Component.literal(" ").append(recipe.output().getHoverName()).withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            tooltip.accept(Component.translatable("desc.industrialnexus.blueprint.creates0").withStyle(ChatFormatting.GRAY));
        }
    }
}
