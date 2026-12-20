package net.industrialnexus.storage.disk;

import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Disco de armazenamento: guarda itens dentro dele mesmo (no componente {@code disk_contents}), até {@link #capacity()}
 * itens divididos em no máximo {@link #MAX_TYPES} tipos. Só funciona dentro de uma baia de discos ligada a uma rede.
 */
public class DiskItem extends Item {
    /** Tipos diferentes que cabem num disco, seja qual for o tamanho. */
    public static final int MAX_TYPES = 63;
    /** Itens por unidade de tamanho: um disco "1k" guarda 1.024 × 8 itens. */
    public static final long ITEMS_PER_KILO = 1_024L * 8L;

    private final int kilo;

    public DiskItem(Properties properties, int kilo) {
        super(properties);
        this.kilo = kilo;
    }

    /** Tamanho do disco, em "k" (1, 4, 16, 64, 256). */
    public int kilo() {
        return this.kilo;
    }

    /** Quantos itens cabem. */
    public long capacity() {
        return this.kilo * ITEMS_PER_KILO;
    }

    public static DiskContents contents(ItemStack stack) {
        DiskContents contents = stack.get(ASComponents.DISK_CONTENTS.get());
        return contents == null ? DiskContents.EMPTY : contents;
    }

    /** Um disco com coisa dentro não entra em outro disco: senão um disco pequeno guardaria uma rede inteira. */
    public static boolean isFilledDisk(ItemStack stack) {
        return stack.getItem() instanceof DiskItem && !contents(stack).entries().isEmpty();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        DiskContents contents = contents(stack);
        tooltip.accept(Component.translatable("tooltip.industrialnexus.storage_disk.items",
                String.format("%,d", contents.total()), String.format("%,d", capacity())).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.industrialnexus.storage_disk.types",
                contents.entries().size(), MAX_TYPES).withStyle(ChatFormatting.GRAY));
    }
}
