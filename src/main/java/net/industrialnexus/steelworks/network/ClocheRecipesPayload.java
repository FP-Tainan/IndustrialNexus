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
 * As receitas e os fertilizantes da redoma, do servidor para o cliente, ao entrar e a cada recarga dos datapacks: a
 * planta se desenha pela receita, e as casas de semente, solo e fertilizante só aceitam o que serve.
 */
public record ClocheRecipesPayload(Map<Identifier, SWRecipes.ClocheJson> recipes,
                                   Map<Identifier, SWRecipes.FertilizerJson> fertilizers) implements CustomPacketPayload {
    public static final Type<ClocheRecipesPayload> TYPE = new Type<>(Steelworks.id("cloche_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClocheRecipesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.<ByteBuf, Identifier, SWRecipes.ClocheJson, Map<Identifier, SWRecipes.ClocheJson>>map(HashMap::new, Identifier.STREAM_CODEC, SWRecipes.ClocheJson.STREAM_CODEC),
            ClocheRecipesPayload::recipes,
            ByteBufCodecs.<ByteBuf, Identifier, SWRecipes.FertilizerJson, Map<Identifier, SWRecipes.FertilizerJson>>map(HashMap::new, Identifier.STREAM_CODEC, SWRecipes.FertilizerJson.STREAM_CODEC),
            ClocheRecipesPayload::fertilizers,
            ClocheRecipesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
