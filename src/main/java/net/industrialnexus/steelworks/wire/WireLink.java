package net.industrialnexus.steelworks.wire;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A primeira ponta guardada no rolo ({@code WireLink} do IE): o ponto e o mundo. */
public record WireLink(ConnectionPoint point, ResourceKey<Level> dimension) {
    public static final Codec<WireLink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConnectionPoint.CODEC.fieldOf("point").forGetter(WireLink::point),
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(WireLink::dimension)
    ).apply(instance, WireLink::new));
    public static final StreamCodec<ByteBuf, WireLink> STREAM_CODEC = StreamCodec.composite(
            ConnectionPoint.STREAM_CODEC, WireLink::point,
            ResourceKey.streamCodec(Registries.DIMENSION), WireLink::dimension,
            WireLink::new);
}
