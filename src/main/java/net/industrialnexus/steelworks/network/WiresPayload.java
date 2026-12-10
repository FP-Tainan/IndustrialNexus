package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.wire.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * Os fios do mundo do jogador, para o desenho: todos ({@code replace}) ao entrar, ao trocar de mundo e ao renascer, e
 * depois só o que entrou ou saiu.
 */
public record WiresPayload(boolean replace, List<Connection> added, List<Connection> removed) implements CustomPacketPayload {
    public static final Type<WiresPayload> TYPE = new Type<>(Steelworks.id("wires"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WiresPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WiresPayload::replace,
            Connection.STREAM_CODEC.apply(ByteBufCodecs.list()), WiresPayload::added,
            Connection.STREAM_CODEC.apply(ByteBufCodecs.list()), WiresPayload::removed,
            WiresPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
