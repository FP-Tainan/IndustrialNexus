package net.industrialnexus.storage.menu;

import net.industrialnexus.storage.AdvancedStorage;
import net.industrialnexus.storage.disk.DiskContents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Servidor → cliente: o que ainda está na fila de fabricação da rede (item que sai e quantos faltam sair). */
public record TerminalQueuePayload(int containerId, List<DiskContents.Entry> queue) implements CustomPacketPayload {
    public static final Type<TerminalQueuePayload> TYPE = new Type<>(AdvancedStorage.id("terminal_queue"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalQueuePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerminalQueuePayload::containerId,
            DiskContents.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), TerminalQueuePayload::queue,
            TerminalQueuePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
