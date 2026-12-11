package net.industrialnexus.steelworks.mineral;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Os veios minerais de uma dimensão ({@code ExcavatorHandler} do IE), salvos com ela. Um veio nasce na geração do
 * chunk onde o ruído passa do limite, se não encosta em outro; a mistura sai do sorteio pelo peso entre as que servem
 * a algum bioma da coluna, de baixo até a superfície. A geração roda em várias linhas de execução: tudo o que mexe na
 * lista é sincronizado.
 */
public final class Minerals extends SavedData {
    /** {@code excavator.yield}: quanto um veio dá até se esgotar. */
    public static final int YIELD = 38_400;
    /** {@code excavator.initial_depletion}: o veio já nasce gasto em até 20 %. */
    public static final double INITIAL_DEPLETION = 0.2;
    /** {@code excavator.chance}: o ruído tem de passar disto para nascer um veio no chunk. */
    public static final double NOISE_THRESHOLD = 0.9;

    public static final Codec<Minerals> CODEC = MineralVein.CODEC.listOf().fieldOf("veins").codec()
            .xmap(Minerals::new, Minerals::veins);
    /** O tipo de correção não importa: os dados são do mesmo jogo; o 26.4 só não aceita nulo. */
    public static final SavedDataType<Minerals> TYPE = new SavedDataType<>(Steelworks.id("steelworks_minerals"),
            Minerals::new, CODEC, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);

    /** {@code ExcavatorHandler.noiseGenerator}: a semente 1309 do IE, igual em todo mundo. */
    private static final SimplexNoise NOISE = new SimplexNoise(new WorldgenRandom(new LegacyRandomSource(1309L)));
    /** Os de cada dimensão, prontos antes da geração (que não pode abrir o armazenamento de outra linha). */
    private static final Map<ResourceKey<Level>, Minerals> LOADED = new ConcurrentHashMap<>();

    private final List<MineralVein> veins = new ArrayList<>();
    /** {@code MINERAL_INFO_CACHE}: a conta de cada coluna; some a cada veio novo. */
    private final Map<ColumnPos, WorldInfo> cache = new HashMap<>();
    /** {@code FeatureMineralVein.veinGeneratedChunks}: só na memória, como no IE. */
    private final Set<ChunkPos> generated = new HashSet<>();

    public Minerals() {
    }

    private Minerals(List<MineralVein> loaded) {
        this.veins.addAll(loaded);
    }

    public static void register() {
        ServerLevelEvents.LOAD.register((server, level) -> LOADED.put(level.dimension(), level.getDataStorage().computeIfAbsent(TYPE)));
        ServerLevelEvents.UNLOAD.register((server, level) -> LOADED.remove(level.dimension()));
    }

    public static Minerals get(ServerLevel level) {
        Minerals minerals = LOADED.get(level.dimension());
        if (minerals != null) return minerals;
        minerals = level.getDataStorage().computeIfAbsent(TYPE);
        LOADED.put(level.dimension(), minerals);
        return minerals;
    }

    /** Uma cópia da lista (é o que vai para o arquivo). */
    public synchronized List<MineralVein> veins() {
        return List.copyOf(this.veins);
    }

    /** {@code addVein}. */
    public synchronized void addVein(MineralVein vein) {
        this.veins.add(vein);
        this.cache.clear();
        setDirty();
    }

    /** Tira um veio (o IE não tem; serve às provas, que precisam de uma coluna só com o veio delas). */
    public synchronized void removeVein(MineralVein vein) {
        this.veins.remove(vein);
        this.cache.clear();
        setDirty();
    }

    /** {@code MineralVein.deplete}: um a mais tirado, até o limite. */
    public synchronized void deplete(MineralVein vein) {
        if (vein.isDepleted()) return;
        vein.setDepletion(vein.depletion() + 1);
        setDirty();
    }

    public synchronized void setDepletion(MineralVein vein, int depletion) {
        vein.setDepletion(depletion);
        setDirty();
    }

    /**
     * {@code getMineralWorldInfo}: os veios que cobrem a coluna, cada um com peso pela saturação (um no centro, zero na
     * borda), somando mil; os de mistura que não existe mais ficam de fora.
     */
    public synchronized WorldInfo info(ColumnPos column) {
        WorldInfo info = this.cache.get(column);
        if (info != null) return info;
        List<MineralVein> inside = new ArrayList<>();
        List<Double> saturations = new ArrayList<>();
        double total = 0;
        for (MineralVein vein : this.veins) {
            long dx = vein.pos().x() - column.x(), dz = vein.pos().z() - column.z();
            long d = dx * dx + dz * dz;
            double radiusSq = (double) vein.radius() * vein.radius();
            if (d < radiusSq) {
                double saturation = 1 - d / radiusSq;
                inside.add(vein);
                saturations.add(saturation);
                total += saturation;
            }
        }
        List<WorldInfo.Entry> entries = new ArrayList<>();
        for (int i = 0; i < inside.size(); i++) {
            if (inside.get(i).mineral() == null) continue;
            entries.add(new WorldInfo.Entry(inside.get(i), (int) (saturations.get(i) / total * 1000)));
        }
        info = new WorldInfo(List.copyOf(entries));
        this.cache.put(column, info);
        return info;
    }

    public static WorldInfo info(ServerLevel level, BlockPos pos) {
        return get(level).info(new ColumnPos(pos.getX(), pos.getZ()));
    }

    /** {@code getRandomMineral}: um dos veios da coluna, sorteado pelo peso; nulo se não há nenhum. */
    public static @Nullable MineralVein randomVein(ServerLevel level, BlockPos pos) {
        return info(level, pos).random(level.getRandom());
    }

    /** {@code generatePotentialVein}: uma vez por chunk. */
    public void generatePotentialVein(WorldGenLevel level, ChunkPos chunk, RandomSource random) {
        synchronized (this) {
            if (!this.generated.add(chunk)) return;
        }
        int xStart = chunk.getMinBlockX(), zStart = chunk.getMinBlockZ();
        ColumnPos pos = null;
        double maxNoise = 0;
        for (int xx = 0; xx < 16; xx++) {
            for (int zz = 0; zz < 16; zz++) {
                double noise = NOISE.get((xStart + xx) * 0.0625, (zStart + zz) * 0.0625) * 0.55;
                double chance = Math.abs(noise) / 0.55;
                if (chance > NOISE_THRESHOLD && chance > maxNoise) {
                    pos = new ColumnPos(xStart + xx, zStart + zz);
                    maxNoise = chance;
                }
            }
        }
        if (pos == null) return;
        int radius = 12 + random.nextInt(32);
        // os biomas da coluna, do fundo do mundo até a superfície
        Set<Holder<Biome>> biomes = new LinkedHashSet<>();
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.x(), pos.z());
        // um por quarto de bloco na altura, como os biomas são guardados ({@code getNoiseBiomeAtPosition} em cada y no IE)
        for (int y = QuartPos.toBlock(QuartPos.fromBlock(level.getMinY())); y <= surface; y += 4) biomes.add(level.getBiome(pos.x(), y, pos.z()));
        synchronized (this) {
            for (MineralVein vein : this.veins) {
                long dx = vein.pos().x() - pos.x(), dz = vein.pos().z() - pos.z();
                long dSq = dx * dx + dz * dz;
                if (dSq < (long) vein.radius() * vein.radius() || dSq < (long) radius * radius) return;
            }
            SWRecipes.MineralMix chosen = select(biomes, random);
            if (chosen == null) return;
            MineralVein vein = new MineralVein(pos, chosen.id(), radius);
            if (INITIAL_DEPLETION > 0) vein.setDepletion((int) (YIELD * random.nextDouble() * INITIAL_DEPLETION));
            addVein(vein);
        }
    }

    /** {@code MineralSelection}: o sorteio pelo peso entre as misturas que servem a algum dos biomas. */
    static SWRecipes.@Nullable MineralMix select(Set<Holder<Biome>> biomes, RandomSource random) {
        List<SWRecipes.MineralMix> valid = new ArrayList<>();
        int total = 0;
        for (SWRecipes.MineralMix mix : SWRecipes.MINERAL.all()) {
            for (Holder<Biome> biome : biomes) {
                if (mix.validBiome(biome)) {
                    valid.add(mix);
                    total += mix.weight();
                    break;
                }
            }
        }
        if (total <= 0) return null;
        int weight = random.nextInt(total);
        for (SWRecipes.MineralMix mix : valid) {
            weight -= mix.weight();
            if (weight < 0) return mix;
        }
        return null;
    }

    /** {@code MineralWorldInfo}: os veios de uma coluna com os pesos. */
    public record WorldInfo(List<Entry> veins) {
        public record Entry(MineralVein vein, int weight) {
        }

        public int totalWeight() {
            int total = 0;
            for (Entry entry : this.veins) total += entry.weight();
            return total;
        }

        public @Nullable MineralVein random(RandomSource random) {
            int total = totalWeight();
            if (total == 0) return null;
            int weight = random.nextInt(total);
            for (Entry entry : this.veins) {
                weight -= entry.weight();
                if (weight < 0) return entry.vein();
            }
            return null;
        }
    }
}
