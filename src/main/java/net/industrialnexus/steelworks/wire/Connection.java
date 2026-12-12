package net.industrialnexus.steelworks.wire;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Um fio entre dois pontos ({@code Connection} do IE). A ponta A é sempre o ponto maior; os deslocamentos dizem onde o
 * fio prende dentro de cada bloco e são guardados com a ligação. O comprimento é a distância entre os blocos.
 */
public final class Connection {
    public static final Codec<Connection> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            WireType.CODEC.fieldOf("type").forGetter(Connection::type),
            ConnectionPoint.CODEC.fieldOf("a").forGetter(Connection::endA),
            ConnectionPoint.CODEC.fieldOf("b").forGetter(Connection::endB),
            Vec3.CODEC.fieldOf("offset_a").forGetter(Connection::offsetA),
            Vec3.CODEC.fieldOf("offset_b").forGetter(Connection::offsetB)
    ).apply(instance, Connection::new));
    public static final StreamCodec<ByteBuf, Connection> STREAM_CODEC = StreamCodec.composite(
            WireType.STREAM_CODEC, Connection::type,
            ConnectionPoint.STREAM_CODEC, Connection::endA,
            ConnectionPoint.STREAM_CODEC, Connection::endB,
            Vec3.STREAM_CODEC, Connection::offsetA,
            Vec3.STREAM_CODEC, Connection::offsetB,
            Connection::new);

    private final WireType type;
    private final ConnectionPoint endA;
    private final ConnectionPoint endB;
    private final Vec3 offsetA;
    private final Vec3 offsetB;
    private final double length;
    private @Nullable CatenaryData catenary;

    public Connection(WireType type, ConnectionPoint first, ConnectionPoint second, Vec3 firstOffset, Vec3 secondOffset) {
        if (first.equals(second)) throw new IllegalArgumentException("fio de um ponto para ele mesmo: " + first);
        this.type = type;
        if (first.compareTo(second) < 0) {
            this.endA = second;
            this.endB = first;
            this.offsetA = secondOffset;
            this.offsetB = firstOffset;
        } else {
            this.endA = first;
            this.endB = second;
            this.offsetA = firstOffset;
            this.offsetB = secondOffset;
        }
        this.length = Math.sqrt(this.endA.pos().distSqr(this.endB.pos()));
    }

    public WireType type() {
        return this.type;
    }

    public ConnectionPoint endA() {
        return this.endA;
    }

    public ConnectionPoint endB() {
        return this.endB;
    }

    public Vec3 offsetA() {
        return this.offsetA;
    }

    public Vec3 offsetB() {
        return this.offsetB;
    }

    public double length() {
        return this.length;
    }

    public boolean isEnd(ConnectionPoint point) {
        return point.equals(this.endA) || point.equals(this.endB);
    }

    public boolean touches(BlockPos pos) {
        return this.endA.pos().equals(pos) || this.endB.pos().equals(pos);
    }

    public ConnectionPoint other(ConnectionPoint point) {
        return point.equals(this.endA) ? this.endB : this.endA;
    }

    /** A ponta que fica em {@code pos} ({@code getEndFor}). */
    public ConnectionPoint endAt(BlockPos pos) {
        return this.endA.pos().equals(pos) ? this.endA : this.endB;
    }

    /** A ponta A em coordenadas do mundo. */
    public Vec3 worldStart() {
        return Vec3.atLowerCornerOf(this.endA.pos()).add(this.offsetA);
    }

    /** {@code transformPosition}: a posição contada a partir da ponta {@code from}. */
    public double transformPosition(double pos, ConnectionPoint from) {
        return this.endB.equals(from) ? 1.0 - pos : pos;
    }

    /** {@code getPoint}: o ponto do fio a {@code pos} da ponta {@code from}, a partir do canto do bloco dela. */
    public Vec3 point(double pos, ConnectionPoint from) {
        Vec3 basic = catenary().point(transformPosition(pos, from));
        return this.endB.equals(from) ? basic.add(Vec3.atLowerCornerOf(this.endA.pos().subtract(this.endB.pos()))) : basic;
    }

    /** {@code getSlope}: a inclinação a {@code pos} da ponta {@code from}, para quem sai dela. */
    public double slope(double pos, ConnectionPoint from) {
        double slope = catenary().slope(transformPosition(pos, from));
        return this.endB.equals(from) ? -slope : slope;
    }

    /** A curva, a partir do canto do bloco da ponta A. */
    public CatenaryData catenary() {
        if (this.catenary == null) {
            this.catenary = makeCatenary(this.offsetA,
                    Vec3.atLowerCornerOf(this.endB.pos().subtract(this.endA.pos())).add(this.offsetB), this.type.slack());
        }
        return this.catenary;
    }

    /**
     * A catenária pela folga ({@code makeCatenaryData} do IE): o fio tem o comprimento reto vezes a folga, e a forma
     * {@code y = a·cosh((x − x0)/a) + y0} que passa pelas duas pontas com esse comprimento. O parâmetro sai de
     * {@code sinh(l)/l = √(L² − dy²)/h}, por bissecção.
     */
    public static CatenaryData makeCatenary(Vec3 vecA, Vec3 vecB, double slack) {
        Vec3 delta = vecB.subtract(vecA);
        double horLength = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (Math.abs(delta.x) < 0.05 && Math.abs(delta.z) < 0.05) {
            return new CatenaryData(true, 0.0, 0.0, 1.0, delta, 0.0, vecA);
        }
        double wireLength = delta.length() * slack;
        double goal = Math.sqrt(wireLength * wireLength - delta.y * delta.y) / horLength;
        double lower = 0.0;
        double upper;
        for (upper = 1.0; Math.sinh(upper) / upper < goal; upper *= 2.0) lower = upper;
        for (int i = 0; i < 20; i++) {
            double middleL = (lower + upper) / 2.0;
            double middleVal = Math.sinh(middleL) / middleL;
            if (middleVal < goal) {
                lower = middleL;
            } else if (middleVal > goal) {
                upper = middleL;
            } else {
                lower = middleL;
                upper = middleL;
                break;
            }
        }
        double l = (lower + upper) / 2.0;
        double scale = horLength / (2.0 * l);
        double offsetX = (horLength - scale * Math.log((wireLength + delta.y) / (wireLength - delta.y))) * 0.5;
        double offsetY = (delta.y - wireLength * Math.cosh(l) / Math.sinh(l)) * 0.5;
        return new CatenaryData(false, offsetX, offsetY, scale, delta, horLength, vecA);
    }

    /** Mesmo par de pontas e mesmo tipo é a mesma ligação, como no IE (os deslocamentos não entram). */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Connection that
                && this.type == that.type && this.endA.equals(that.endA) && this.endB.equals(that.endB);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.type, this.endA, this.endB);
    }

    @Override
    public String toString() {
        return "Connection[" + this.type + ", " + this.endA + " ↔ " + this.endB + "]";
    }

    /** A curva ({@code CatenaryData} do IE); as posições vão de 0 (ponta A) a 1 (ponta B). */
    public record CatenaryData(boolean vertical, double offsetX, double offsetY, double scale, Vec3 delta, double horLength,
                               Vec3 vecA) {
        public double slope(double pos) {
            pos = Math.clamp(pos, 0.0, 1.0);
            return this.vertical ? Double.POSITIVE_INFINITY * Math.signum(this.delta.y)
                    : Math.sinh((pos * this.horLength - this.offsetX) / this.scale);
        }

        public Vec3 point(double pos) {
            if (pos == 1.0) return this.vecA.add(this.delta);
            double x = this.delta.x * pos;
            double y = this.vertical ? this.delta.y * pos
                    : this.scale * Math.cosh((this.horLength * pos - this.offsetX) / this.scale) + this.offsetY;
            double z = this.delta.z * pos;
            return this.vecA.add(x, y, z);
        }

        /** O ponto {@code index} dos 16 pedaços do desenho. */
        public Vec3 renderPoint(int index) {
            return point(index / 16.0);
        }
    }
}
