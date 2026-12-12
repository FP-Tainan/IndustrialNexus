package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.PlatedShieldItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * A luva magnética ({@code MessageMagnetEquip}): com uma casa do inventário, o escudo dela vai para a mão esquerda; com
 * -1, o escudo da mão esquerda volta para onde estava.
 */
public record MagnetEquipPayload(int fetchSlot) implements CustomPacketPayload {
    public static final Type<MagnetEquipPayload> TYPE = new Type<>(Steelworks.id("magnet_equip"));
    public static final StreamCodec<FriendlyByteBuf, MagnetEquipPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, MagnetEquipPayload::fetchSlot, MagnetEquipPayload::new);

    public void apply(ServerPlayer player) {
        PlatedShieldItem.magnetEquip(player, this.fetchSlot);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
