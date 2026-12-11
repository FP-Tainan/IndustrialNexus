package net.industrialnexus.steelworks.network;

import io.netty.buffer.ByteBuf;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Quem está incógnito ({@code MessageIncognitoSync} do IE): vai a todos os jogadores quando o disfarce fica completo e
 * quando ele acaba, para os outros clientes desenharem o caixote no lugar do jogador.
 */
public record IncognitoSyncPayload(int entityId, boolean incognito) implements CustomPacketPayload {
    public static final Type<IncognitoSyncPayload> TYPE = new Type<>(Steelworks.id("incognito_sync"));
    public static final StreamCodec<ByteBuf, IncognitoSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, IncognitoSyncPayload::entityId,
            ByteBufCodecs.BOOL, IncognitoSyncPayload::incognito,
            IncognitoSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
