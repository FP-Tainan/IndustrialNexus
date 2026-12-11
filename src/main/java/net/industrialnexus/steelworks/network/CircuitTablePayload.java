package net.industrialnexus.steelworks.network;

import java.util.Optional;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.logic.LogicCircuit;
import net.industrialnexus.steelworks.menu.CircuitTableMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * A instrução escolhida na tela da bancada de circuitos, do cliente para o servidor ({@code receiveMessageFromScreen}):
 * o operador, a saída e as entradas, ou nada se ainda falta escolher; e o nome do circuito (até 50 letras).
 */
public record CircuitTablePayload(int containerId, Optional<LogicCircuit.Instruction> instruction, String name) implements CustomPacketPayload {
    public static final Type<CircuitTablePayload> TYPE = new Type<>(Steelworks.id("circuit_table"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CircuitTablePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CircuitTablePayload::containerId,
            ByteBufCodecs.optional(LogicCircuit.Instruction.STREAM_CODEC), CircuitTablePayload::instruction,
            ByteBufCodecs.stringUtf8(50), CircuitTablePayload::name,
            CircuitTablePayload::new);

    /** Só vale para a tela da bancada que o jogador tem aberta. */
    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof CircuitTableMenu menu && menu.containerId == this.containerId && menu.stillValid(player)) {
            menu.receive(this.instruction.orElse(null), this.name);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
