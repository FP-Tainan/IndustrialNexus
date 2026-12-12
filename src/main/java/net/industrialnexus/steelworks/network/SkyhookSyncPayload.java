package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * O gancho, do servidor para quem vai pendurado ({@code MessageSkyhookSync} do IE): o fio, a ponta de partida, a posição
 * e a velocidade, para o cliente correr a mesma física sem se perder.
 */
public record SkyhookSyncPayload(Connection connection, int entity, ConnectionPoint start, double linePos, double speed)
        implements CustomPacketPayload {
    public static final Type<SkyhookSyncPayload> TYPE = new Type<>(Steelworks.id("skyhook_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SkyhookSyncPayload> CODEC = StreamCodec.composite(
            Connection.STREAM_CODEC, SkyhookSyncPayload::connection,
            ByteBufCodecs.VAR_INT, SkyhookSyncPayload::entity,
            ConnectionPoint.STREAM_CODEC, SkyhookSyncPayload::start,
            ByteBufCodecs.DOUBLE, SkyhookSyncPayload::linePos,
            ByteBufCodecs.DOUBLE, SkyhookSyncPayload::speed,
            SkyhookSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
