package net.industrialnexus.storage.spatial;

import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Disco Espacial: guarda um cubo de blocos do mundo, de {@code size} de lado. Os blocos ficam salvos com o mundo. */
public class SpatialDiskItem extends Item {
    private final int size;

    public SpatialDiskItem(Properties properties, int size) {
        super(properties);
        this.size = size;
    }

    /** O lado do cubo, em blocos. */
    public int size() {
        return this.size;
    }

    /** O número do disco, ou zero se ele nunca foi usado. */
    public static long id(ItemStack stack) {
        Long id = stack.get(ASComponents.SPATIAL_ID.get());
        return id == null ? 0 : id;
    }

    /** Quantos blocos o disco guardava na última troca. */
    public static int stored(ItemStack stack) {
        Integer count = stack.get(ASComponents.SPATIAL_BLOCKS.get());
        return count == null ? 0 : count;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.industrialnexus.spatial_disk.size", this.size, this.size, this.size).withStyle(ChatFormatting.GRAY));
        tooltip.accept((stored(stack) == 0 ? Component.translatable("tooltip.industrialnexus.spatial_disk.empty")
                : Component.translatable("tooltip.industrialnexus.spatial_disk.stored", String.format("%,d", stored(stack)))).withStyle(ChatFormatting.GRAY));
    }
}
