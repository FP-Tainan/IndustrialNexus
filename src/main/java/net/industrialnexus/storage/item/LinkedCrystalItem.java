package net.industrialnexus.storage.item;

import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Cristal vinculado: usar uma pilha de dois na mão grava nos dois a mesma frequência, e eles viram um par. Cada um vai
 * numa Ponte de Longa Distância, e as duas pontes passam a ser uma rede só.
 */
public class LinkedCrystalItem extends Item {
    public LinkedCrystalItem(Properties properties) {
        super(properties);
    }

    /** A frequência gravada no cristal, ou 0 se ele ainda não tem par (ou nem é um cristal). */
    public static long frequency(ItemStack stack) {
        if (!(stack.getItem() instanceof LinkedCrystalItem)) return 0;
        Long frequency = stack.get(ASComponents.BRIDGE_FREQUENCY.get());
        return frequency == null ? 0 : frequency;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (frequency(stack) != 0) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (stack.getCount() != 2) {
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.linked_crystal.need_two"));
            return InteractionResult.FAIL;
        }
        long frequency;
        do frequency = level.getRandom().nextLong(); while (frequency == 0);
        stack.set(ASComponents.BRIDGE_FREQUENCY.get(), frequency);
        player.sendOverlayMessage(Component.translatable("message.industrialnexus.linked_crystal.paired"));
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return frequency(stack) != 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        long frequency = frequency(stack);
        tooltip.accept((frequency == 0
                ? Component.translatable("tooltip.industrialnexus.linked_crystal.unpaired")
                : Component.translatable("tooltip.industrialnexus.linked_crystal.paired",
                        String.format("%04X", frequency & 0xFFFF))).withStyle(ChatFormatting.GRAY));
    }
}
