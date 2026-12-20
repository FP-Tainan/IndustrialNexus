package net.industrialnexus.storage.item;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Disco de Visão: guarda uma lista de amostras (gravada na Bancada de Discos). Posto no painel de um terminal, a
 * grade passa a mostrar só os itens das amostras. Não guarda item nenhum.
 */
public class ViewDiskItem extends Item {
    public ViewDiskItem(Properties properties) {
        super(properties);
    }

    /** As amostras gravadas no disco (vazio se nada foi gravado). */
    public static List<ItemVariant> samples(ItemStack stack) {
        DiskContents memory = stack.get(ASComponents.CARD_MEMORY.get());
        List<ItemVariant> samples = new ArrayList<>();
        if (memory != null) for (DiskContents.Entry entry : memory.entries()) samples.add(entry.variant());
        return samples;
    }

    /** Grava as amostras no disco; lista vazia apaga. */
    public static void write(ItemStack stack, List<ItemVariant> samples) {
        if (samples.isEmpty()) {
            stack.remove(ASComponents.CARD_MEMORY.get());
            return;
        }
        List<DiskContents.Entry> entries = new ArrayList<>();
        for (int i = 0; i < samples.size(); i++) entries.add(new DiskContents.Entry(samples.get(i), i + 1));
        stack.set(ASComponents.CARD_MEMORY.get(), new DiskContents(entries));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        List<ItemVariant> samples = samples(stack);
        if (samples.isEmpty()) {
            tooltip.accept(Component.translatable("tooltip.industrialnexus.view_disk.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        for (int i = 0; i < Math.min(samples.size(), 6); i++) {
            tooltip.accept(samples.get(i).toStack().getHoverName().copy().withStyle(ChatFormatting.GRAY));
        }
        if (samples.size() > 6) tooltip.accept(Component.literal("+" + (samples.size() - 6)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
