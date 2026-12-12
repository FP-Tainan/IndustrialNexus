package net.industrialnexus.steelworks.item.tool;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.steelworks.network.NoisyToolPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * O lado do servidor de {@code NoisyToolSoundHandler}: conta a quem vê o jogador quando ele cava com a ferramenta
 * ligada ({@code harvestCheck}) e quando alguém com ela na mão fere ({@code serverSideAttackCheck}).
 */
public final class NoisyToolNetwork {
    private NoisyToolNetwork() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NoisyToolPayload.TYPE, NoisyToolPayload.CODEC);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (source.getEntity() instanceof LivingEntity holder && NoisyTool.isAbleNoisyTool(holder.getMainHandItem())) {
                send(holder, new NoisyToolPayload(holder.getId(), NoisyToolPayload.ATTACK, BlockPos.ZERO));
            }
            return true;
        });
    }

    /** Do começo de cada ação de cavar do jogador; no criativo não há barulho. */
    public static void harvest(ServerPlayer player, ServerboundPlayerActionPacket.Action action, BlockPos pos) {
        int kind = switch (action) {
            case START_DESTROY_BLOCK -> NoisyToolPayload.START;
            case STOP_DESTROY_BLOCK -> NoisyToolPayload.STOP;
            case ABORT_DESTROY_BLOCK -> NoisyToolPayload.ABORT;
            default -> -1;
        };
        if (kind < 0 || player.isCreative() || !NoisyTool.isAbleNoisyTool(player.getMainHandItem())) return;
        send(player, new NoisyToolPayload(player.getId(), kind, pos.immutable()));
    }

    private static void send(Entity holder, NoisyToolPayload payload) {
        for (ServerPlayer watcher : PlayerLookup.tracking(holder)) {
            if (watcher != holder) ServerPlayNetworking.send(watcher, payload);
        }
    }
}
