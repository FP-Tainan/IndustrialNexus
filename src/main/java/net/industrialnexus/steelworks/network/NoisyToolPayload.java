package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * O barulho da ferramenta de outro jogador ({@code MessageNoisyToolHarvestUpdate} e {@code MessageNoisyToolAttack}
 * do IE): começou, parou ou largou de cavar um bloco, ou deu um golpe. O próprio jogador ouve a sua sem recado.
 */
public record NoisyToolPayload(int entityId, int action, BlockPos pos) implements CustomPacketPayload {
    public static final int START = 0, STOP = 1, ABORT = 2, ATTACK = 3;
    public static final Type<NoisyToolPayload> TYPE = new Type<>(Steelworks.id("noisy_tool"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NoisyToolPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NoisyToolPayload::entityId,
            ByteBufCodecs.VAR_INT, NoisyToolPayload::action,
            BlockPos.STREAM_CODEC, NoisyToolPayload::pos,
            NoisyToolPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
