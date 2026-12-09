package net.industrialnexus.machines.item;

import net.industrialnexus.machines.conveyor.ConveyorBlockEntity;
import net.industrialnexus.machines.conveyor.ConveyorUpgradeType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Upgrade de esteira ({@code ItemConveyorUpgrade}): clique numa esteira plana para instalar. Os de lado vão no lado
 * para onde você está olhando; os de centro vão no meio.
 */
public class ConveyorUpgradeItem extends Item {
    private final ConveyorUpgradeType type;

    public ConveyorUpgradeItem(Properties properties, ConveyorUpgradeType type) {
        super(properties);
        this.type = type;
    }

    public ConveyorUpgradeType type() {
        return this.type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof ConveyorBlockEntity conveyor)) return InteractionResult.PASS;
        Player player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()) return InteractionResult.PASS;
        if (conveyor.type().isVertical()) return InteractionResult.PASS;
        Direction side = this.type.center ? Direction.DOWN : context.getHorizontalDirection();
        if (conveyor.hasUpgrade(side)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            conveyor.addUpgrade(this.type, side);
            if (player == null || !player.hasInfiniteMaterials()) context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.industrialnexus.conveyor_upgrade." + this.type.id).withStyle(ChatFormatting.GRAY));
    }
}
