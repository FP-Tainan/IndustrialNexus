package net.industrialnexus.machines.machine.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Conteúdo guardado no item da unidade e do tanque de buraco negro (sobrevive a quebrar o bloco). */
public final class BlackHoleContents {
    /** Até 2.147.483.647 itens ou CL, como no original. */
    public static final long CAPACITY = Integer.MAX_VALUE;

    public record StoredItems(ItemVariant variant, long amount) {
        public static final Codec<StoredItems> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemVariant.CODEC.fieldOf("variant").forGetter(StoredItems::variant),
                Codec.LONG.fieldOf("amount").forGetter(StoredItems::amount)).apply(instance, StoredItems::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, StoredItems> STREAM_CODEC = StreamCodec.composite(
                ItemVariant.PACKET_CODEC, StoredItems::variant, ByteBufCodecs.VAR_LONG, StoredItems::amount, StoredItems::new);
    }

    /** Quantidade em gotas do Fabric. */
    public record StoredFluid(FluidVariant variant, long amount) {
        public static final Codec<StoredFluid> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                FluidVariant.CODEC.fieldOf("variant").forGetter(StoredFluid::variant),
                Codec.LONG.fieldOf("amount").forGetter(StoredFluid::amount)).apply(instance, StoredFluid::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, StoredFluid> STREAM_CODEC = StreamCodec.composite(
                FluidVariant.PACKET_CODEC, StoredFluid::variant, ByteBufCodecs.VAR_LONG, StoredFluid::amount, StoredFluid::new);
    }

    private BlackHoleContents() {}
}
