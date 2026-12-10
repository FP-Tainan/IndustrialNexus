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
 * As receitas de planta, do servidor para o cliente, ao entrar e a cada recarga dos datapacks: a prancheta mostra as
 * saídas que faltam e desenha as plantas sobre a mesa (no IE o cliente tem as receitas todas).
 */
public record BlueprintRecipesPayload(Map<Identifier, SWRecipes.BlueprintJson> recipes) implements CustomPacketPayload {
    public static final Type<BlueprintRecipesPayload> TYPE = new Type<>(Steelworks.id("blueprint_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BlueprintRecipesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.<ByteBuf, Identifier, SWRecipes.BlueprintJson, Map<Identifier, SWRecipes.BlueprintJson>>map(HashMap::new, Identifier.STREAM_CODEC, SWRecipes.BlueprintJson.STREAM_CODEC),
            BlueprintRecipesPayload::recipes, BlueprintRecipesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
