package net.industrialnexus.machines.item;

import net.industrialnexus.machines.registry.IMComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Addon de transferência ({@code ItemStackTransferAddon} / {@code FluidTransferAddon}): instalado numa máquina, a cada
 * 10 ticks empurra ou puxa do vizinho daquele lado. Clique no ar para girar o lado, ou numa face de bloco para
 * escolher aquela face. Com Eficiência move mais: 2^(nível+1) itens (×100 CL nos de fluido).
 */
public class TransferAddonItem extends AddonItem {
    public static final int INTERVAL = 10;

    private final boolean fluid;
    private final boolean push;

    public TransferAddonItem(Properties properties, boolean fluid, boolean push) {
        super(properties, fluid ? Type.FLUID_TRANSFER : Type.ITEM_TRANSFER, 1);
        this.fluid = fluid;
        this.push = push;
    }

    public boolean fluid() {
        return this.fluid;
    }

    public boolean push() {
        return this.push;
    }

    public static Direction side(ItemStack stack) {
        Direction side = stack.get(IMComponents.TRANSFER_SIDE.get());
        return side == null ? Direction.DOWN : side;
    }

    public static void setSide(ItemStack stack, Direction side) {
        stack.set(IMComponents.TRANSFER_SIDE.get(), side);
    }

    /** Quantidade por transferência: 2 sem encantamento, dobrando a cada nível de Eficiência. */
    public static int transferAmount(Level level, ItemStack stack) {
        int efficiency = EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), stack);
        return 1 << (efficiency + 1);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) setSide(stack, Direction.from3DDataValue((side(stack).get3DDataValue() + 1) % 6));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            if (!context.getLevel().isClientSide()) setSide(context.getItemInHand(), context.getClickedFace());
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.industrialnexus.transfer_addon.side",
                Component.translatable("gui.industrialnexus.side." + side(stack).getSerializedName())).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable(this.push ? "tooltip.industrialnexus.transfer_addon.push"
                : "tooltip.industrialnexus.transfer_addon.pull").withStyle(ChatFormatting.GRAY));
    }
}
