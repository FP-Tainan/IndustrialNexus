package net.industrialnexus.steelworks.mineral;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ColumnPos;
import org.jetbrains.annotations.Nullable;

/**
 * Veio mineral ({@code MineralVein} do IE): um círculo no mapa, com a mistura dele e quanto já se tirou. O que passa de
 * {@link Minerals#YIELD} está esgotado.
 */
public final class MineralVein {
    public static final Codec<MineralVein> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("x").forGetter(v -> v.pos.x()),
            Codec.INT.fieldOf("z").forGetter(v -> v.pos.z()),
            Identifier.CODEC.fieldOf("mineral").forGetter(MineralVein::mineralId),
            Codec.INT.fieldOf("radius").forGetter(MineralVein::radius),
            Codec.INT.optionalFieldOf("depletion", 0).forGetter(MineralVein::depletion)
    ).apply(i, (x, z, mineral, radius, depletion) -> {
        MineralVein vein = new MineralVein(new ColumnPos(x, z), mineral, radius);
        vein.depletion = depletion;
        return vein;
    }));

    private final ColumnPos pos;
    private final Identifier mineral;
    private final int radius;
    private int depletion;

    public MineralVein(ColumnPos pos, Identifier mineral, int radius) {
        this.pos = pos;
        this.mineral = mineral;
        this.radius = radius;
    }

    public ColumnPos pos() {
        return this.pos;
    }

    public Identifier mineralId() {
        return this.mineral;
    }

    /** A mistura; nula se ela saiu dos datapacks. */
    public SWRecipes.@Nullable MineralMix mineral() {
        return SWRecipes.mineral(this.mineral);
    }

    public int radius() {
        return this.radius;
    }

    public int depletion() {
        return this.depletion;
    }

    void setDepletion(int depletion) {
        this.depletion = depletion;
    }

    /**
     * {@code getFailChance}: a chance de a caçamba voltar com rejeito por estar longe do centro — zero no centro, um na
     * borda, numa curva suave (3d² − 2d³ do quadrado da distância relativa).
     */
    public double failChance(BlockPos at) {
        double dx = at.getX() - this.pos.x(), dz = at.getZ() - this.pos.z();
        double d = (dx * dx + dz * dz) / ((double) this.radius * this.radius);
        return d * d * (-2 * d + 3);
    }

    public boolean isDepleted() {
        return Minerals.YIELD > 0 && this.depletion >= Minerals.YIELD;
    }
}
