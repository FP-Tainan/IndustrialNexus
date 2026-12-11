package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Um raio da bobina de Tesla, do servidor para quem vê o pedaço ({@code sendRenderPacket} e {@code sendFreePacket} do
 * IE): até a criatura {@code entity}, ou, com {@code entity} negativo, a faísca solta até o ponto {@code tL}/{@code tV}/
 * {@code tH}.
 */
public record TeslaZapPayload(BlockPos pos, int entity, double tL, double tV, double tH) implements CustomPacketPayload {
    public static final Type<TeslaZapPayload> TYPE = new Type<>(Steelworks.id("tesla_zap"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TeslaZapPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, TeslaZapPayload::pos,
            ByteBufCodecs.VAR_INT, TeslaZapPayload::entity,
            ByteBufCodecs.DOUBLE, TeslaZapPayload::tL,
            ByteBufCodecs.DOUBLE, TeslaZapPayload::tV,
            ByteBufCodecs.DOUBLE, TeslaZapPayload::tH,
            TeslaZapPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
