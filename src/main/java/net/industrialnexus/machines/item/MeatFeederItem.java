package net.industrialnexus.machines.item;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.MachineTank;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Alimentador de carne ({@code MeatFeederItem}): guarda até 128.000 CL de carne líquida e, com fome, alimenta sozinho
 * quem estiver com ele no inventário, gastando 400 CL por naco de comida.
 */
public class MeatFeederItem extends Item {
    public static final long CAPACITY = 128_000 * MachineTank.MB;
    public static final long PER_MEAL = 400 * MachineTank.MB;

    public MeatFeederItem(Properties properties) {
        super(properties);
    }

    public static boolean isMeat(FluidVariant variant) {
        return variant.isOf(IMFluids.fluid(IMFluids.Kind.MEAT));
    }

    /** Alimenta o jogador com o que tem no alimentador; devolve se comeu. */
    public static boolean feed(ServerPlayer player, ItemStack stack) {
        FoodData food = player.getFoodData();
        if (!food.needsFood() && food.getSaturationLevel() >= 10.0F) return false;
        if (ItemFluidStorage.amount(stack) < PER_MEAL) return false;
        ItemFluidStorage.set(stack, ItemFluidStorage.fluid(stack), ItemFluidStorage.amount(stack) - PER_MEAL);
        food.eat(1, 1.0F);
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return ItemFluidStorage.amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * ItemFluidStorage.amount(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return IMFluids.Kind.MEAT.color;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.industrialnexus.meat_feeder",
                String.format(Locale.ROOT, "%,d", ItemFluidStorage.amount(stack) / MachineTank.MB),
                String.format(Locale.ROOT, "%,d", CAPACITY / MachineTank.MB)).withStyle(ChatFormatting.GRAY));
    }
}
