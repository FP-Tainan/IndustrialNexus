package net.industrialnexus.steelworks.network;

import io.netty.buffer.ByteBuf;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.menu.CrateMenu;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** O nome escrito no alto da tela do caixote, do cliente para o servidor ({@code MessageContainerUpdate}; até 30 letras). */
public record CrateNamePayload(int containerId, String name) implements CustomPacketPayload {
    public static final int MAX_LENGTH = 30;
    public static final Type<CrateNamePayload> TYPE = new Type<>(Steelworks.id("crate_name"));
    public static final StreamCodec<ByteBuf, CrateNamePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CrateNamePayload::containerId,
            ByteBufCodecs.stringUtf8(MAX_LENGTH), CrateNamePayload::name,
            CrateNamePayload::new);

    /** Só vale para a tela do caixote que o jogador tem aberta. */
    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof CrateMenu menu && menu.containerId == this.containerId && menu.stillValid(player)) {
            menu.rename(this.name);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
