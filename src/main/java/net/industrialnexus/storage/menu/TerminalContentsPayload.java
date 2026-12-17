package net.industrialnexus.storage.menu;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.AdvancedStorage;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.disk.FluidContents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Servidor → cliente: tudo o que a rede do terminal aberto guarda, o que ela sabe fabricar, e se está ligada. Vai inteiro a cada mudança. */
public record TerminalContentsPayload(int containerId, boolean online, List<DiskContents.Entry> entries,
                                      List<ItemVariant> craftable, List<FluidContents.Entry> fluids) implements CustomPacketPayload {
    public static final Type<TerminalContentsPayload> TYPE = new Type<>(AdvancedStorage.id("terminal_contents"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalContentsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerminalContentsPayload::containerId,
            ByteBufCodecs.BOOL, TerminalContentsPayload::online,
            DiskContents.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), TerminalContentsPayload::entries,
            ItemVariant.PACKET_CODEC.apply(ByteBufCodecs.list()), TerminalContentsPayload::craftable,
            FluidContents.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), TerminalContentsPayload::fluids,
            TerminalContentsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
