package net.industrialnexus.steelworks.network;

import io.netty.buffer.ByteBuf;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.menu.TurretMenu;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Um botão da tela da torreta, do cliente para o servidor ({@code MessageContainerUpdate}): a chave, o número (a linha a
 * tirar, ou 1/0 da caixa) e o nome a pôr na lista.
 */
public record TurretConfigPayload(int containerId, String key, int value, String name) implements CustomPacketPayload {
    public static final Type<TurretConfigPayload> TYPE = new Type<>(Steelworks.id("turret_config"));
    public static final StreamCodec<ByteBuf, TurretConfigPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TurretConfigPayload::containerId,
            ByteBufCodecs.stringUtf8(32), TurretConfigPayload::key,
            ByteBufCodecs.VAR_INT, TurretConfigPayload::value,
            ByteBufCodecs.stringUtf8(TurretMenu.MAX_NAME), TurretConfigPayload::name,
            TurretConfigPayload::new);

    /** Só vale para a tela da torreta que o jogador tem aberta. */
    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TurretMenu menu && menu.containerId == this.containerId && menu.stillValid(player)) {
            menu.receive(this.key, this.value, this.name);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
