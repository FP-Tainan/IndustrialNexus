package net.industrialnexus.storage.item;

import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.energy.content.item.ElectricItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.storage.block.CableColor;
import net.industrialnexus.storage.block.DataCableBlock;
import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Aplicador de Cor: pinta cabos de dados sem gastar corante, só carga. Agachado, clicando no ar, troca a cor (a
 * primeira da roda é "limpar", que tira a tinta); clicando num cabo, pinta.
 */
public class ColorApplicatorItem extends ElectricItem {
    public static final long CAPACITY = EnergyUnits.fromCWh(4_000);
    public static final long PAINT_ENERGY = EnergyUnits.fromCWh(10);

    public ColorApplicatorItem(Properties properties) {
        super(properties, CAPACITY, 20_000, 220);
    }

    public static CableColor color(ItemStack stack) {
        Integer index = stack.get(ASComponents.APPLICATOR_COLOR.get());
        CableColor[] colors = CableColor.values();
        return index == null || index < 0 || index >= colors.length ? CableColor.NONE : colors[index];
    }

    /** Passa para a próxima cor da roda e devolve qual ficou. */
    public static CableColor cycle(ItemStack stack) {
        CableColor next = CableColor.values()[(color(stack).ordinal() + 1) % CableColor.values().length];
        stack.set(ASComponents.APPLICATOR_COLOR.get(), next.ordinal());
        return next;
    }

    private static Component name(CableColor color) {
        return Component.translatable(color == CableColor.NONE ? "tooltip.industrialnexus.color_applicator.clean" : "color.minecraft." + color.getSerializedName());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.color_applicator.color", name(cycle(player.getItemInHand(hand)))));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level.getBlockState(context.getClickedPos()).getBlock() instanceof DataCableBlock)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack stack = context.getItemInHand();
        if (EnergyItems.getStored(stack) < PAINT_ENERGY) {
            if (context.getPlayer() != null) context.getPlayer().sendOverlayMessage(Component.translatable("message.industrialnexus.entropy_manipulator.empty"));
            return InteractionResult.FAIL;
        }
        if (DataCableBlock.paint(level, context.getClickedPos(), color(stack))) EnergyItems.use(stack, PAINT_ENERGY);
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("message.industrialnexus.color_applicator.color", name(color(stack))).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
