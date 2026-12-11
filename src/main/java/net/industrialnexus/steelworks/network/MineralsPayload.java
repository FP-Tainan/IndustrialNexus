package net.industrialnexus.steelworks.network;

import io.netty.buffer.ByteBuf;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * As misturas minerais, do servidor para o cliente, ao entrar e a cada recarga dos datapacks: o testemunho se desenha
 * pelos minérios delas e a dica dele conta o rendimento pela chance de rejeito (no IE o cliente tem as receitas todas).
 */
public record MineralsPayload(Map<Identifier, SWRecipes.MineralJson> minerals) implements CustomPacketPayload {
    public static final Type<MineralsPayload> TYPE = new Type<>(Steelworks.id("minerals"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MineralsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.<ByteBuf, Identifier, SWRecipes.MineralJson, Map<Identifier, SWRecipes.MineralJson>>map(HashMap::new, Identifier.STREAM_CODEC, SWRecipes.MineralJson.STREAM_CODEC),
            MineralsPayload::minerals, MineralsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
