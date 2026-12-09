package net.industrialnexus.machines.item;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.storage.BlackHoleContents;
import net.industrialnexus.machines.registry.IMComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.Locale;
import java.util.function.Consumer;

/** Item da unidade e do tanque de buraco negro: mostra o que tem guardado dentro. */
public class BlackHoleStorageItem extends BlockItem {
    public BlackHoleStorageItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        BlackHoleContents.StoredItems items = stack.get(IMComponents.BLACK_HOLE_UNIT.get());
        if (items != null && !items.variant().isBlank()) {
            tooltip.accept(Component.translatable("tooltip.industrialnexus.black_hole.item", items.variant().toStack().getHoverName()).withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("tooltip.industrialnexus.black_hole.amount", String.format(Locale.ROOT, "%,d", items.amount())).withStyle(ChatFormatting.GRAY));
        }
        BlackHoleContents.StoredFluid fluid = stack.get(IMComponents.BLACK_HOLE_TANK.get());
        if (fluid != null && !fluid.variant().isBlank()) {
            tooltip.accept(Component.translatable("tooltip.industrialnexus.black_hole.fluid", FluidVariantAttributes.getName(fluid.variant())).withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("tooltip.industrialnexus.black_hole.fluid_amount", String.format(Locale.ROOT, "%,d", fluid.amount() / MachineTank.MB)).withStyle(ChatFormatting.GRAY));
        }
    }
}
