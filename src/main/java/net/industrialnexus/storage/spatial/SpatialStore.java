package net.industrialnexus.storage.spatial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.storage.AdvancedStorage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * O que os Discos Espaciais guardam: os blocos de cada região, por número do disco. Fica salvo com o mundo principal
 * (um disco vale em qualquer dimensão). O disco carrega só o número; os blocos moram aqui.
 */
public final class SpatialStore extends SavedData {
    /** Um bloco guardado: a posição dentro do cubo (x + lado × (y + lado × z)), o estado e o que o bloco guardava. */
    public record Cell(int index, BlockState state, Optional<CompoundTag> data) {
        public static final Codec<Cell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("index").forGetter(Cell::index),
                BlockState.CODEC.fieldOf("state").forGetter(Cell::state),
                CompoundTag.CODEC.optionalFieldOf("data").forGetter(Cell::data)).apply(instance, Cell::new));
    }

    /** A região de um disco. */
    public record Region(long id, int size, List<Cell> cells) {
        public static final Codec<Region> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("id").forGetter(Region::id),
                Codec.INT.fieldOf("size").forGetter(Region::size),
                Cell.CODEC.listOf().fieldOf("cells").forGetter(Region::cells)).apply(instance, Region::new));
    }

    public static final Codec<SpatialStore> CODEC = Region.CODEC.listOf().fieldOf("regions").codec()
            .xmap(SpatialStore::new, store -> new ArrayList<>(store.regions.values()));
    public static final SavedDataType<SpatialStore> TYPE = new SavedDataType<>(AdvancedStorage.id("spatial_store"),
            SpatialStore::new, CODEC, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);

    private final Map<Long, Region> regions = new HashMap<>();

    public SpatialStore() {
    }

    private SpatialStore(List<Region> loaded) {
        for (Region region : loaded) this.regions.put(region.id(), region);
    }

    public static SpatialStore of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** Os blocos guardados por este disco (vazio se nunca guardou). */
    public List<Cell> cells(long id) {
        Region region = this.regions.get(id);
        return region == null ? List.of() : region.cells();
    }

    public void put(long id, int size, List<Cell> cells) {
        if (cells.isEmpty()) this.regions.remove(id);
        else this.regions.put(id, new Region(id, size, List.copyOf(cells)));
        setDirty();
    }
}
