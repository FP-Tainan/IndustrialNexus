package net.industrialnexus.storage.world;

import com.mojang.serialization.MapCodec;
import net.industrialnexus.storage.registry.ASBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Meteorito: uma bola de Pedra Meteórica meio enterrada na superfície, com um Quartzo Ressonante Brotador no miolo,
 * cercado de blocos de quartzo. O que havia por cima (árvores, neve) é limpo, como uma cratera rasa. Não cai na água.
 */
public class MeteoriteFeature implements Feature {
    public static final MapCodec<MeteoriteFeature> CODEC = MapCodec.unit(MeteoriteFeature::new);

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (origin.getY() < level.getMinY() + 12) return false;
        if (!level.getFluidState(origin).isEmpty() || !level.getFluidState(origin.below()).isEmpty()) return false;
        int before = random.nextInt(2);   // o mesmo sorteio que o build faz primeiro: o raio
        boolean built = build(level, net.minecraft.util.RandomSource.create(before), origin, 3 + before);
        if (built && level.getLevel().dimension() == net.minecraft.world.level.Level.OVERWORLD) MeteoriteStore.queue(center(origin, 3 + before));
        return built;
    }

    /** Monta o meteorito com o topo aparecendo em {@code origin}; devolve o lugar do miolo pela posição do brotador. */
    public boolean build(WorldGenLevel level, RandomSource random, BlockPos origin) {
        return build(level, random, origin, 3 + random.nextInt(2));
    }

    private boolean build(WorldGenLevel level, RandomSource random, BlockPos origin, int radius) {
        BlockPos center = origin.below(radius - 1);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        // a cratera: limpa o que há por cima, abrindo um pouco a cada camada
        for (int dy = 1; dy <= radius + 2; dy++) {
            double reach = radius + 0.5 + dy * 0.7;
            int span = (int) Math.ceil(reach);
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    if (dx * dx + dz * dz > reach * reach) continue;
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState there = level.getBlockState(cursor);
                    if (!there.isAir() && !there.is(Blocks.BEDROCK) && !there.hasBlockEntity()) setBlock(level, cursor, Blocks.AIR.defaultBlockState());
                }
            }
        }
        // a bola
        BlockState stone = ASBlocks.METEORIC_STONE.get().defaultBlockState();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radius * radius + 1) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState there = level.getBlockState(cursor);
                    if (there.is(Blocks.BEDROCK) || there.hasBlockEntity()) continue;
                    setBlock(level, cursor, stone);
                }
            }
        }
        // o miolo
        setBlock(level, center, ASBlocks.BUDDING_QUARTZ.get().defaultBlockState());
        for (Direction direction : Direction.values()) {
            setBlock(level, center.relative(direction), ASBlocks.RESONANT_QUARTZ_BLOCK.get().defaultBlockState());
        }
        return true;
    }

    /** Onde fica o miolo de um meteorito de raio {@code radius} com o topo em {@code origin}. */
    public static BlockPos center(BlockPos origin, int radius) {
        return origin.below(radius - 1);
    }
}
