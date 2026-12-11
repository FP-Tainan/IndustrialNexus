package net.industrialnexus.steelworks.mineral;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * {@code FeatureMineralVein}: não põe bloco nenhum; na geração de cada chunk, de todo bioma, pede a
 * {@link Minerals#generatePotentialVein} que veja se nasce um veio ali.
 */
public final class MineralVeinFeature implements Feature {
    public static final MineralVeinFeature INSTANCE = new MineralVeinFeature();
    public static final MapCodec<MineralVeinFeature> CODEC = MapCodec.unit(INSTANCE);

    private MineralVeinFeature() {
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        Minerals.get(level.getLevel()).generatePotentialVein(level, ChunkPos.containing(origin), random);
        return true;
    }
}
