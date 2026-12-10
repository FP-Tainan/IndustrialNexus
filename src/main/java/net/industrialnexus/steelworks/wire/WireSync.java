package net.industrialnexus.steelworks.wire;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.steelworks.network.WiresPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Leva os fios do servidor aos jogadores: todos ao chegar num mundo, e cada mudança a quem está nele. */
public final class WireSync {
    private WireSync() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(WiresPayload.TYPE, WiresPayload.CODEC);
        ServerPlayerEvents.JOIN.register(WireSync::sendAll);
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> sendAll(player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> sendAll(newPlayer));
    }

    public static void sendAll(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, WiresPayload.TYPE)) return;
        List<Connection> all = List.copyOf(WireNetwork.get(player.level()).all());
        ServerPlayNetworking.send(player, new WiresPayload(true, all, List.of()));
    }

    static void changed(ServerLevel level, Connection connection, boolean added) {
        WiresPayload payload = added ? new WiresPayload(false, List.of(connection), List.of())
                : new WiresPayload(false, List.of(), List.of(connection));
        for (ServerPlayer player : level.players()) {
            if (ServerPlayNetworking.canSend(player, WiresPayload.TYPE)) ServerPlayNetworking.send(player, payload);
        }
    }
}
