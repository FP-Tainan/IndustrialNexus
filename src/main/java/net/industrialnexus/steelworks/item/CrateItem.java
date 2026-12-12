package net.industrialnexus.steelworks.item;

import java.util.function.Consumer;
import net.industrialnexus.steelworks.logic.CrateDisguise;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Item dos caixotes ({@code CrateItem} do IE): um por pilha, com a frase do IE na dica. Vazio, veste-se no peito
 * ({@code getEquipmentSlot}); com algo dentro, não. No peito, agachado, faz o disfarce ({@link CrateDisguise}).
 */
public class CrateItem extends BlockItem {
    public CrateItem(Block block, Properties properties) {
        super(block, properties);
    }

    /**
     * O peito só aceita o caixote vazio. Na 26.4 o lugar de vestir é o componente {@code equippable} do item; o caixote
     * cheio perde o componente (e o vazio volta a ter o de fábrica).
     */
    public static ItemStack updateEquippable(ItemStack stack) {
        if (!(stack.getItem() instanceof CrateItem)) return stack;
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        boolean filled = contents != null && contents.nonEmptyItems().iterator().hasNext();
        var standard = stack.getItem().components().get(DataComponents.EQUIPPABLE);
        if (filled && stack.has(DataComponents.EQUIPPABLE)) stack.remove(DataComponents.EQUIPPABLE);
        else if (!filled && standard != null && !stack.has(DataComponents.EQUIPPABLE)) stack.set(DataComponents.EQUIPPABLE, standard);
        return stack;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        updateEquippable(stack);
        if (slot == EquipmentSlot.CHEST && entity instanceof ServerPlayer player) CrateDisguise.tickWorn(player);
    }

    /** {@code CrateBlock} é um {@code IEEntityBlock} com {@code fitsIntoContainer} falso: o caixote não vai dentro de outro recipiente. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("desc.industrialnexus.steelworks.flavour.crate").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
