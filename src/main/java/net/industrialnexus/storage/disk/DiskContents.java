package net.industrialnexus.storage.disk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/** O que um disco de armazenamento guarda: uma lista de tipos de item, cada um com a sua quantidade. */
public record DiskContents(List<Entry> entries) {
    public static final DiskContents EMPTY = new DiskContents(List.of());

    public static final Codec<DiskContents> CODEC = Entry.CODEC.listOf().xmap(DiskContents::new, DiskContents::entries);
    public static final StreamCodec<RegistryFriendlyByteBuf, DiskContents> STREAM_CODEC =
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(DiskContents::new, DiskContents::entries);

    public DiskContents {
        entries = List.copyOf(entries);
    }

    /** Soma das quantidades de todos os tipos. */
    public long total() {
        long total = 0;
        for (Entry entry : this.entries) total += entry.amount();
        return total;
    }

    /** Um tipo de item e quantos dele há. */
    public record Entry(ItemVariant variant, long amount) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemVariant.CODEC.fieldOf("variant").forGetter(Entry::variant),
                Codec.LONG.fieldOf("amount").forGetter(Entry::amount)).apply(instance, Entry::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ItemVariant.PACKET_CODEC, Entry::variant, ByteBufCodecs.VAR_LONG, Entry::amount, Entry::new);
    }
}
