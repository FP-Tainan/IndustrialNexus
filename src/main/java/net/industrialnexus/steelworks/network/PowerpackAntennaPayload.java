package net.industrialnexus.steelworks.network;

import java.util.UUID;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * A antena da mochila presa a um fio ({@code MessagePowerpackAntenna}), avisada a todos: o jogador, se soltou, e as duas
 * pontas do fio, para o cliente achar a ligação e curvar a antena até ela.
 */
public record PowerpackAntennaPayload(UUID player, boolean remove, BlockPos from, BlockPos to) implements CustomPacketPayload {
    public static final Type<PowerpackAntennaPayload> TYPE = new Type<>(Steelworks.id("powerpack_antenna"));
    public static final StreamCodec<FriendlyByteBuf, PowerpackAntennaPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, PowerpackAntennaPayload::player,
            ByteBufCodecs.BOOL, PowerpackAntennaPayload::remove,
            BlockPos.STREAM_CODEC, PowerpackAntennaPayload::from,
            BlockPos.STREAM_CODEC, PowerpackAntennaPayload::to,
            PowerpackAntennaPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
