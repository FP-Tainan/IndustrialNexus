package net.industrialnexus.storage.menu;

import net.industrialnexus.storage.AdvancedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor → cliente, logo antes de abrir a tela de uma peça presa a um cabo: de que face é a peça. */
public record PartFacePayload(BlockPos pos, int face) implements CustomPacketPayload {
    public static final Type<PartFacePayload> TYPE = new Type<>(AdvancedStorage.id("part_face"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PartFacePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PartFacePayload::pos,
            ByteBufCodecs.VAR_INT, PartFacePayload::face,
            PartFacePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
