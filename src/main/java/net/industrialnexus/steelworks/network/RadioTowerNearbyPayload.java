package net.industrialnexus.steelworks.network;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * As torres que a torre de rádio ouve, já na escala da tela (a mais longe com comprimento 1), do servidor para a tela
 * aberta {@code containerId} sempre que mudam (o {@code RADIO_TOWER_NEARBY} do IE).
 */
public record RadioTowerNearbyPayload(int containerId, List<Vec3> positions) implements CustomPacketPayload {
    public static final Type<RadioTowerNearbyPayload> TYPE = new Type<>(Steelworks.id("radio_tower_nearby"));
    public static final StreamCodec<ByteBuf, RadioTowerNearbyPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RadioTowerNearbyPayload::containerId,
            Vec3.STREAM_CODEC.apply(ByteBufCodecs.list()), RadioTowerNearbyPayload::positions,
            RadioTowerNearbyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
