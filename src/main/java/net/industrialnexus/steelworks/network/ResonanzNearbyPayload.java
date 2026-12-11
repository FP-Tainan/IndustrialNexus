package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * A lista da tela do observador ressonante, do servidor para a tela aberta {@code containerId}, sempre que muda (o
 * {@code GenericContainerData} da lista no IE).
 */
public record ResonanzNearbyPayload(int containerId, List<ResonanzObserverBlockEntity.Nearby> entries) implements CustomPacketPayload {
    public static final Type<ResonanzNearbyPayload> TYPE = new Type<>(Steelworks.id("resonanz_nearby"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResonanzNearbyPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ResonanzNearbyPayload::containerId,
            ResonanzObserverBlockEntity.Nearby.STREAM_CODEC.apply(ByteBufCodecs.list()), ResonanzNearbyPayload::entries,
            ResonanzNearbyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
