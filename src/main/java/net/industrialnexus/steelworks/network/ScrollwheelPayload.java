package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.ScrollwheelTool;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** A rodinha, ou a tecla de troca, com uma {@link ScrollwheelTool} na mão principal ({@code MessageScrollwheelItem}). */
public record ScrollwheelPayload(boolean forward) implements CustomPacketPayload {
    public static final Type<ScrollwheelPayload> TYPE = new Type<>(Steelworks.id("scrollwheel"));
    public static final StreamCodec<FriendlyByteBuf, ScrollwheelPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ScrollwheelPayload::forward, ScrollwheelPayload::new);

    public void apply(ServerPlayer player) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.getItem() instanceof ScrollwheelTool tool) tool.onScrollwheel(held, player, this.forward);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
