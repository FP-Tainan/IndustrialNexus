package net.industrialnexus.machines.item;

import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.machines.machine.world.EnergyFieldProviderBlockEntity;
import net.industrialnexus.machines.registry.IMComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Addon de campo de energia ({@code EnergyFieldAddon}): clique num provedor de campo de energia para ligar. Instalado
 * numa máquina dentro da área do provedor, recarrega sozinho (até 500 FE/t) e passa a energia para a máquina (até
 * 256 FE/t). Guarda até 100.000 FE.
 */
public class EnergyFieldAddonItem extends AddonItem {
    public static final long CAPACITY = Voltages.energy(100_000);
    /** Por ciclo de 2 ticks. */
    public static final long TO_MACHINE = Voltages.energy(512);
    public static final long FROM_PROVIDER = Voltages.energy(1_000);

    public EnergyFieldAddonItem(Properties properties) {
        super(properties, Type.ENERGY_FIELD, 1);
    }

    public static long stored(ItemStack stack) {
        return stack.getOrDefault(IMComponents.STORED_ENERGY.get(), 0L);
    }

    public static void setStored(ItemStack stack, long energy) {
        stack.set(IMComponents.STORED_ENERGY.get(), Math.clamp(energy, 0L, CAPACITY));
    }

    public static @Nullable BlockPos linkedPos(ItemStack stack) {
        return stack.get(IMComponents.LINKED_POS.get());
    }

    public static void link(ItemStack stack, BlockPos provider) {
        stack.set(IMComponents.LINKED_POS.get(), provider.immutable());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof EnergyFieldProviderBlockEntity)) return InteractionResult.PASS;
        if (!context.getLevel().isClientSide()) link(context.getItemInHand(), context.getClickedPos());
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * stored(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x00CCCC;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.industrialnexus.energy_field_charge",
                stored(stack) / EnergyUnits.TICKS_PER_HOUR, CAPACITY / EnergyUnits.TICKS_PER_HOUR).withStyle(ChatFormatting.GRAY));
        BlockPos linked = linkedPos(stack);
        tooltip.accept(linked == null
                ? Component.translatable("tooltip.industrialnexus.energy_field_right_click").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.industrialnexus.energy_field_linked", linked.getX(), linked.getY(), linked.getZ()).withStyle(ChatFormatting.GRAY));
    }
}
