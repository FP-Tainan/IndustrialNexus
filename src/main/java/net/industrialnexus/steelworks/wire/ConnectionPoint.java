package net.industrialnexus.steelworks.wire;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Comparator;

/**
 * Onde um fio prende ({@code ConnectionPoint} do IE): o bloco e o índice do ponto nele. Conectores e relés têm um ponto
 * só (0); os transformadores têm dois, um para cada fio.
 */
public record ConnectionPoint(BlockPos pos, int index) implements Comparable<ConnectionPoint> {
    public static final Codec<ConnectionPoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(ConnectionPoint::pos),
            Codec.INT.optionalFieldOf("index", 0).forGetter(ConnectionPoint::index)
    ).apply(instance, ConnectionPoint::new));
    public static final StreamCodec<ByteBuf, ConnectionPoint> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ConnectionPoint::pos,
            ByteBufCodecs.VAR_INT, ConnectionPoint::index,
            ConnectionPoint::new);
    /** A ordem do IE: a posição ({@code Vec3i.compareTo}: y, depois z, depois x) e o índice. */
    private static final Comparator<ConnectionPoint> ORDER =
            Comparator.comparing(ConnectionPoint::pos).thenComparingInt(ConnectionPoint::index);

    public ConnectionPoint(BlockPos pos, int index) {
        this.pos = pos.immutable();
        this.index = index;
    }

    @Override
    public int compareTo(ConnectionPoint other) {
        return ORDER.compare(this, other);
    }
}
