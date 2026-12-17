package net.industrialnexus.storage.item;

import net.industrialnexus.storage.block.entity.BusBlockEntity;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.registry.ASComponents;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Cartão de Memória: agachado, num barramento, plano ou emissor, copia o filtro dele; em pé, cola o filtro copiado
 * (o que havia no filtro de destino some: são amostras, não estoque). As melhorias não vão junto.
 */
public class MemoryCardItem extends Item {
    public MemoryCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.getBlockEntity(context.getClickedPos()) instanceof net.industrialnexus.storage.block.entity.TunnelBlockEntity tunnel) {
            if (!level.isClientSide()) linkTunnel(context.getItemInHand(), tunnel, context.getPlayer());
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof BusBlockEntity bus)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        ItemStack card = context.getItemInHand();
        if (player != null && player.isShiftKeyDown()) {
            copy(card, bus);
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.memory_card.copied"));
            return InteractionResult.SUCCESS;
        }
        boolean pasted = paste(card, bus);
        if (player != null) player.sendOverlayMessage(Component.translatable(
                pasted ? "message.industrialnexus.memory_card.pasted" : "message.industrialnexus.memory_card.empty"));
        return pasted ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    /**
     * Num túnel: agachado, o cartão copia a frequência (criando uma se o túnel não tinha) e o túnel vira a entrada;
     * em pé, cola a frequência gravada e o túnel vira uma saída.
     */
    public static void linkTunnel(ItemStack card, net.industrialnexus.storage.block.entity.TunnelBlockEntity tunnel, @org.jetbrains.annotations.Nullable Player player) {
        if (player != null && player.isShiftKeyDown()) {
            long frequency = tunnel.frequency() != 0 ? tunnel.frequency() : 1 + (tunnel.getLevel().getRandom().nextLong() & Long.MAX_VALUE);
            tunnel.link(frequency, false);
            card.set(ASComponents.BRIDGE_FREQUENCY.get(), frequency);
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.memory_card.tunnel_copied"));
            return;
        }
        Long frequency = card.get(ASComponents.BRIDGE_FREQUENCY.get());
        if (frequency == null) {
            if (player != null) player.sendOverlayMessage(Component.translatable("message.industrialnexus.memory_card.empty"));
            return;
        }
        tunnel.link(frequency, true);
        if (player != null) player.sendOverlayMessage(Component.translatable("message.industrialnexus.memory_card.tunnel_pasted"));
    }

    /** Grava no cartão o filtro do barramento. */
    public static void copy(ItemStack card, BusBlockEntity bus) {
        List<DiskContents.Entry> entries = new ArrayList<>();
        for (int slot = 0; slot < BusBlockEntity.FILTER_SLOTS; slot++) {
            ItemStack sample = bus.filterSlots().getItem(slot);
            if (!sample.isEmpty()) entries.add(new DiskContents.Entry(ItemVariant.of(sample), slot + 1));
        }
        card.set(ASComponents.CARD_MEMORY.get(), new DiskContents(entries));
    }

    /** Põe no barramento o filtro gravado; falso se o cartão não tem nada gravado. */
    public static boolean paste(ItemStack card, BusBlockEntity bus) {
        DiskContents memory = card.get(ASComponents.CARD_MEMORY.get());
        if (memory == null) return false;
        for (int slot = 0; slot < BusBlockEntity.FILTER_SLOTS; slot++) bus.filterSlots().container().setItem(slot, ItemStack.EMPTY);
        for (DiskContents.Entry entry : memory.entries()) {
            int slot = (int) entry.amount() - 1;
            if (slot >= 0 && slot < BusBlockEntity.FILTER_SLOTS) bus.filterSlots().container().setItem(slot, entry.variant().toStack());
        }
        bus.setChanged();
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        DiskContents memory = stack.get(ASComponents.CARD_MEMORY.get());
        tooltip.accept((memory == null ? Component.translatable("message.industrialnexus.memory_card.empty")
                : Component.translatable("tooltip.industrialnexus.memory_card.samples", memory.entries().size())).withStyle(ChatFormatting.GRAY));
    }
}
