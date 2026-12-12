package net.industrialnexus.steelworks.item;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** As qualidades guardadas numa peça ou num revólver ({@code REVOLVER_PERKS}), na ordem do IE: cadência, barulho, sorte. */
public record RevolverPerks(Map<RevolverPerk, Double> perks) {
    public static final RevolverPerks EMPTY = new RevolverPerks(Map.of());
    public static final Codec<RevolverPerks> CODEC = Codec.unboundedMap(RevolverPerk.CODEC, Codec.DOUBLE)
            .xmap(RevolverPerks::new, RevolverPerks::perks);
    public static final StreamCodec<ByteBuf, RevolverPerks> STREAM_CODEC = ByteBufCodecs.<ByteBuf, RevolverPerk, Double, Map<RevolverPerk, Double>>map(
            i -> new EnumMap<>(RevolverPerk.class), RevolverPerk.STREAM_CODEC, ByteBufCodecs.DOUBLE).map(RevolverPerks::new, RevolverPerks::perks);

    public RevolverPerks {
        EnumMap<RevolverPerk, Double> sorted = new EnumMap<>(RevolverPerk.class);
        sorted.putAll(perks);
        perks = Collections.unmodifiableMap(sorted);
    }

    public boolean isEmpty() {
        return this.perks.isEmpty();
    }

    /** As duas juntas, como na montagem ({@code mergedPerks.merge(..., concat)}). */
    public RevolverPerks merge(RevolverPerks other) {
        EnumMap<RevolverPerk, Double> out = new EnumMap<>(RevolverPerk.class);
        out.putAll(this.perks);
        other.perks.forEach((perk, value) -> out.merge(perk, value, perk::concat));
        return new RevolverPerks(out);
    }
}
