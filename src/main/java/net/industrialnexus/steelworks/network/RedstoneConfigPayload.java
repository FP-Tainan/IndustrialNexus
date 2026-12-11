package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Um botão da tela de um conector de redstone, do cliente para o servidor ({@code MessageBlockEntitySync} do IE com
 * uma chave só): {@code ioMode}, {@code redstoneChannel}, {@code redstoneChannelSending} ou {@code outputThreshold}.
 */
public record RedstoneConfigPayload(BlockPos pos, String key, int value) implements CustomPacketPayload {
    public static final Type<RedstoneConfigPayload> TYPE = new Type<>(Steelworks.id("redstone_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RedstoneConfigPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RedstoneConfigPayload::pos,
            ByteBufCodecs.stringUtf8(32), RedstoneConfigPayload::key,
            ByteBufCodecs.VAR_INT, RedstoneConfigPayload::value,
            RedstoneConfigPayload::new);

    /** Só vale para um conector ao alcance da mão de quem mandou. */
    public void apply(ServerPlayer player) {
        if (!player.isWithinBlockInteractionRange(this.pos, 1.0)) return;
        if (player.level().getBlockEntity(this.pos) instanceof RedstoneConnectorBlockEntity connector) connector.configure(this.key, this.value);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
