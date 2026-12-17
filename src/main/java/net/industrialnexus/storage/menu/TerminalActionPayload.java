package net.industrialnexus.storage.menu;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.AdvancedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Cliente → servidor: um clique na grade do terminal. {@code variant} é o item da casa clicada (vazio numa casa sem
 * nada). O servidor decide tudo; o cliente só diz onde clicou.
 */
public record TerminalActionPayload(int containerId, int action, Optional<ItemVariant> variant) implements CustomPacketPayload {
    /** Botão esquerdo: com item no cursor, guarda tudo; sem, pega uma pilha. */
    public static final int LEFT = 0;
    /** Botão direito: com item no cursor, guarda um; sem, pega meia pilha. */
    public static final int RIGHT = 1;
    /** Shift + clique: manda uma pilha direto para o inventário. */
    public static final int SHIFT = 2;

    /** Ctrl + botão esquerdo: pede a fabricação de um. */
    public static final int CRAFT_ONE = 3;
    /** Ctrl + botão direito: pede a fabricação de uma pilha. */
    public static final int CRAFT_STACK = 4;
    /** O botão da aba de estado: cancela a fila de fabricação da rede. */
    public static final int CANCEL_QUEUE = 5;

    public static final Type<TerminalActionPayload> TYPE = new Type<>(AdvancedStorage.id("terminal_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerminalActionPayload::containerId,
            ByteBufCodecs.VAR_INT, TerminalActionPayload::action,
            ByteBufCodecs.optional(ItemVariant.PACKET_CODEC), TerminalActionPayload::variant,
            TerminalActionPayload::new);

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == this.containerId) {
            menu.click(player, this.action, this.variant.orElse(ItemVariant.blank()));
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
