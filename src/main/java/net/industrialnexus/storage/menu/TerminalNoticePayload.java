package net.industrialnexus.storage.menu;

import net.industrialnexus.storage.AdvancedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor → cliente: um aviso para a tela do terminal aberto (a resposta a um pedido de fabricação). */
public record TerminalNoticePayload(int containerId, Component notice) implements CustomPacketPayload {
    public static final Type<TerminalNoticePayload> TYPE = new Type<>(AdvancedStorage.id("terminal_notice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalNoticePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerminalNoticePayload::containerId,
            ComponentSerialization.STREAM_CODEC, TerminalNoticePayload::notice,
            TerminalNoticePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
