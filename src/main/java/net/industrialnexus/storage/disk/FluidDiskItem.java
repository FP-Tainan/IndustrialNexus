package net.industrialnexus.storage.disk;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Disco de fluidos: guarda fluidos dentro dele mesmo (no componente {@code fluid_contents}), até {@link #capacity()}
 * gotas divididas em no máximo {@link #MAX_TYPES} fluidos. Vai na mesma baia dos discos de itens.
 */
public class FluidDiskItem extends Item {
    /** Fluidos diferentes que cabem num disco. */
    public static final int MAX_TYPES = 9;
    /** Baldes por unidade de tamanho: um disco "1k" guarda 64 baldes. */
    public static final long BUCKETS_PER_KILO = 64;

    private final int kilo;

    public FluidDiskItem(Properties properties, int kilo) {
        super(properties);
        this.kilo = kilo;
    }

    /** Quantas gotas cabem. */
    public long capacity() {
        return this.kilo * BUCKETS_PER_KILO * FluidConstants.BUCKET;
    }

    public static FluidContents contents(ItemStack stack) {
        FluidContents contents = stack.get(ASComponents.FLUID_CONTENTS.get());
        return contents == null ? FluidContents.EMPTY : contents;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        FluidContents contents = contents(stack);
        tooltip.accept(Component.translatable("tooltip.industrialnexus.fluid_disk.buckets",
                String.format("%,d", contents.total() / FluidConstants.BUCKET),
                String.format("%,d", capacity() / FluidConstants.BUCKET)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.industrialnexus.storage_disk.types",
                contents.entries().size(), MAX_TYPES).withStyle(ChatFormatting.GRAY));
    }
}
