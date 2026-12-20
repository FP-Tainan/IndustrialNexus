package net.industrialnexus.storage.disk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/** O que um disco de fluidos guarda: uma lista de fluidos, cada um com a sua quantidade em gotas (81.000 por balde). */
public record FluidContents(List<Entry> entries) {
    public static final FluidContents EMPTY = new FluidContents(List.of());

    public static final Codec<FluidContents> CODEC = Entry.CODEC.listOf().xmap(FluidContents::new, FluidContents::entries);
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidContents> STREAM_CODEC =
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(FluidContents::new, FluidContents::entries);

    public FluidContents {
        entries = List.copyOf(entries);
    }

    public long total() {
        long total = 0;
        for (Entry entry : this.entries) total += entry.amount();
        return total;
    }

    /** Um fluido e quantas gotas dele há. */
    public record Entry(FluidVariant variant, long amount) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                FluidVariant.CODEC.fieldOf("variant").forGetter(Entry::variant),
                Codec.LONG.fieldOf("amount").forGetter(Entry::amount)).apply(instance, Entry::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                FluidVariant.PACKET_CODEC, Entry::variant, ByteBufCodecs.VAR_LONG, Entry::amount, Entry::new);
    }
}
