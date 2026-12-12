package net.industrialnexus.steelworks.network;

import io.netty.buffer.ByteBuf;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** A lista de nomes da torreta, do servidor para a tela aberta {@code containerId} sempre que muda ({@code STRINGS} do IE). */
public record TurretTargetsPayload(int containerId, List<String> targets) implements CustomPacketPayload {
    public static final Type<TurretTargetsPayload> TYPE = new Type<>(Steelworks.id("turret_targets"));
    public static final StreamCodec<ByteBuf, TurretTargetsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TurretTargetsPayload::containerId,
            ByteBufCodecs.stringUtf8(512).apply(ByteBufCodecs.list()), TurretTargetsPayload::targets,
            TurretTargetsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
