package net.industrialnexus.storage.world;

import com.mojang.serialization.Codec;
import net.industrialnexus.storage.AdvancedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Onde caíram os meteoritos do mundo comum, para a Bússola de Meteorito. A geração do terreno roda fora da linha do
 * servidor, então o meteorito só deixa o lugar numa fila; quem consulta a lista esvazia a fila antes.
 */
public final class MeteoriteStore extends SavedData {
    public static final Codec<MeteoriteStore> CODEC = Codec.LONG.listOf().fieldOf("meteorites").codec()
            .xmap(MeteoriteStore::new, store -> new ArrayList<>(store.positions));
    public static final SavedDataType<MeteoriteStore> TYPE = new SavedDataType<>(AdvancedStorage.id("meteorite_store"),
            MeteoriteStore::new, CODEC, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);
    private static final Queue<Long> PENDING = new ConcurrentLinkedQueue<>();

    private final Set<Long> positions = new HashSet<>();

    public MeteoriteStore() {
    }

    private MeteoriteStore(List<Long> loaded) {
        this.positions.addAll(loaded);
    }

    /** Chamado pela geração do terreno: anota para depois. */
    public static void queue(BlockPos center) {
        PENDING.add(center.asLong());
    }

    public static MeteoriteStore of(ServerLevel level) {
        MeteoriteStore store = level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
        for (Long pos = PENDING.poll(); pos != null; pos = PENDING.poll()) store.add(BlockPos.of(pos));
        return store;
    }

    public void add(BlockPos center) {
        if (this.positions.add(center.asLong())) setDirty();
    }

    public int size() {
        return this.positions.size();
    }

    /** O meteorito mais perto de {@code from} dentro de {@code range} blocos (na horizontal), ou nulo. */
    public @Nullable BlockPos nearest(BlockPos from, int range) {
        BlockPos best = null;
        long bestDistance = (long) range * range;
        for (long packed : this.positions) {
            long dx = BlockPos.getX(packed) - from.getX();
            long dz = BlockPos.getZ(packed) - from.getZ();
            long distance = dx * dx + dz * dz;
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = BlockPos.of(packed);
            }
        }
        return best;
    }
}
