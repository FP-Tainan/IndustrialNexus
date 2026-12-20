package net.industrialnexus.storage.item;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.storage.block.WirelessAccessPointBlock;
import net.industrialnexus.storage.menu.WirelessTerminalMenu;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Terminal Sem Fio: clicado num Ponto de Acesso Sem Fio, fica vinculado a ele; usado em qualquer outro lugar, abre o
 * terminal da rede daquele ponto, se o jogador estiver na mesma dimensão e dentro do alcance.
 */
public class WirelessTerminalItem extends Item {
    public WirelessTerminalItem(Properties properties) {
        super(properties);
    }

    /** O ponto de acesso a que este aparelho está vinculado, ou nulo. */
    public static @Nullable GlobalPos link(ItemStack stack) {
        return stack.get(ASComponents.LINKED_POINT.get());
    }

    /** O jogador está na dimensão do ponto e dentro do alcance, e o ponto ainda existe? */
    public static boolean reaches(Player player, BlockPos point) {
        return player.level().getBlockState(point).getBlock() instanceof WirelessAccessPointBlock
                && player.distanceToSqr(point.getX() + 0.5, point.getY() + 0.5, point.getZ() + 0.5)
                <= (double) WirelessAccessPointBlock.RANGE * WirelessAccessPointBlock.RANGE;
    }

    /** O jogador tem na mão um terminal sem fio vinculado a este ponto, nesta dimensão? */
    public static boolean holdsLinkedTo(Player player, BlockPos point) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            GlobalPos link = stack.getItem() instanceof WirelessTerminalItem ? link(stack) : null;
            if (link != null && link.pos().equals(point) && link.dimension().equals(player.level().dimension())) return true;
        }
        return false;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof WirelessAccessPointBlock)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            context.getItemInHand().set(ASComponents.LINKED_POINT.get(), GlobalPos.of(level.dimension(), pos.immutable()));
            if (context.getPlayer() != null) {
                context.getPlayer().sendOverlayMessage(Component.translatable("message.industrialnexus.wireless_terminal.linked"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        Component problem = problem(serverPlayer, player.getItemInHand(hand));
        if (problem != null) {
            player.sendOverlayMessage(problem);
            return InteractionResult.FAIL;
        }
        BlockPos point = link(player.getItemInHand(hand)).pos();
        serverPlayer.openMenu(new ExtendedMenuProvider<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer opener) {
                return point;
            }

            @Override
            public Component getDisplayName() {
                return getName(player.getItemInHand(hand));
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return new WirelessTerminalMenu(containerId, inventory, point);
            }
        });
        return InteractionResult.SUCCESS;
    }

    /** Por que o aparelho não abre agora, ou nulo se abre. */
    public static @Nullable Component problem(ServerPlayer player, ItemStack stack) {
        GlobalPos link = link(stack);
        if (link == null) return Component.translatable("message.industrialnexus.wireless_terminal.unlinked");
        if (!link.dimension().equals(player.level().dimension()) || !reaches(player, link.pos())) {
            return Component.translatable("message.industrialnexus.wireless_terminal.out_of_range");
        }
        StorageNetwork network = StorageNetworks.find(player.level(), link.pos());
        if (network == null || !network.online()) return Component.translatable("gui.industrialnexus.terminal.offline");
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        GlobalPos link = link(stack);
        tooltip.accept((link == null
                ? Component.translatable("message.industrialnexus.wireless_terminal.unlinked")
                : Component.translatable("tooltip.industrialnexus.wireless_terminal.linked",
                        link.pos().getX(), link.pos().getY(), link.pos().getZ())).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.industrialnexus.wireless_terminal.range",
                WirelessAccessPointBlock.RANGE).withStyle(ChatFormatting.GRAY));
    }
}
