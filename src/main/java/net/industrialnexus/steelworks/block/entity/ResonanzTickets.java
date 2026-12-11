package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Os chunks que os observadores ressonantes seguram ({@code TICKET_CONTROLLER} do IE). O tíquete é de um tipo próprio,
 * com as marcas do {@code /forceload} menos a de ir ao disco (carrega, faz andar e mantém a dimensão ligada), e cada
 * chunk guarda quais observadores o seguram: o tíquete só sai quando sai o último, como o controle por dono do NeoForge.
 * O que vai ao disco são os donos; ao abrir o servidor cada dono é conferido como na validação do IE (ainda é um
 * observador, e com papel correndo) e só os que passam tornam a segurar os chunks. Assim um observador que sumiu sem
 * avisar (arena de prova limpa, bloco trocado por comando) não deixa chunks presos para sempre.
 */
public final class ResonanzTickets {
    public static final TicketType TYPE = Registry.register(BuiltInRegistries.TICKET_TYPE, Steelworks.id("resonanz_observer"),
            new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    /** Raio 2: o chunk com entidades andando (nível 31), como o {@code ticking} do IE e o {@code /forceload}. */
    private static final int RADIUS = 2;
    private static final Map<ResourceKey<Level>, Map<ChunkPos, Set<BlockPos>>> HOLDERS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<BlockPos, Set<ChunkPos>>> HELD = new HashMap<>();

    private ResonanzTickets() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            for (ServerLevel level : server.getAllLevels()) revalidate(level);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            HOLDERS.clear();
            HELD.clear();
        });
    }

    /**
     * Os donos guardados no disco voltam a segurar os chunks se ainda forem observadores com papel correndo
     * ({@code stillValid} do IE); os outros soltam o que seguravam e saem da lista.
     */
    public static void revalidate(ServerLevel level) {
        Owners owners = owners(level);
        for (BlockPos owner : List.copyOf(owners.positions)) {
            if (level.getBlockEntity(owner) instanceof ResonanzObserverBlockEntity observer && observer.refreshTimer() > 0) {
                hold(level, owner, ResonanzObserverBlockEntity.chunks(owner));
            } else {
                release(level, owner);
            }
        }
    }

    private static Owners owners(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Owners.TYPE);
    }

    /** O observador em {@code owner} segura {@code chunks}; o tíquete só entra no chunk que ninguém segurava. */
    public static void hold(ServerLevel level, BlockPos owner, Collection<ChunkPos> chunks) {
        Map<ChunkPos, Set<BlockPos>> holders = HOLDERS.computeIfAbsent(level.dimension(), dimension -> new HashMap<>());
        Set<ChunkPos> held = HELD.computeIfAbsent(level.dimension(), dimension -> new HashMap<>())
                .computeIfAbsent(owner.immutable(), pos -> new HashSet<>());
        for (ChunkPos chunk : chunks) {
            Set<BlockPos> owners = holders.computeIfAbsent(chunk, pos -> new HashSet<>());
            // o mesmo tíquete já posto (o que voltou do disco) só se renova
            if (owners.isEmpty()) level.getChunkSource().addTicketWithRadius(TYPE, chunk, RADIUS);
            owners.add(owner.immutable());
            held.add(chunk);
        }
        Owners saved = owners(level);
        if (saved.positions.add(owner.immutable())) saved.setDirty();
    }

    /** O observador em {@code owner} solta tudo o que segurava; o tíquete sai dos chunks que ninguém mais segura. */
    public static void release(ServerLevel level, BlockPos owner) {
        Map<BlockPos, Set<ChunkPos>> byOwner = HELD.get(level.dimension());
        Set<ChunkPos> held = byOwner == null ? null : byOwner.remove(owner);
        Owners saved = owners(level);
        if (saved.positions.remove(owner)) saved.setDirty();
        if (held == null) return;
        Map<ChunkPos, Set<BlockPos>> holders = HOLDERS.get(level.dimension());
        for (ChunkPos chunk : held) {
            Set<BlockPos> owners = holders.get(chunk);
            if (owners == null) continue;
            owners.remove(owner);
            if (owners.isEmpty()) {
                holders.remove(chunk);
                level.getChunkSource().removeTicketWithRadius(TYPE, chunk, RADIUS);
            }
        }
    }

    /** Se o observador em {@code owner} segura o chunk. */
    public static boolean holds(ServerLevel level, BlockPos owner, ChunkPos chunk) {
        Map<BlockPos, Set<ChunkPos>> byOwner = HELD.get(level.dimension());
        Set<ChunkPos> held = byOwner == null ? null : byOwner.get(owner);
        return held != null && held.contains(chunk);
    }

    /** Se o dono está na lista do disco. */
    public static boolean saved(ServerLevel level, BlockPos owner) {
        return owners(level).positions.contains(owner);
    }

    /** Quantos observadores seguram o chunk. */
    public static int holders(ServerLevel level, ChunkPos chunk) {
        Map<ChunkPos, Set<BlockPos>> holders = HOLDERS.get(level.dimension());
        Set<BlockPos> owners = holders == null ? null : holders.get(chunk);
        return owners == null ? 0 : owners.size();
    }

    /** Os observadores que seguram chunks, no disco de cada dimensão (o que o NeoForge guarda por dono). */
    static final class Owners extends SavedData {
        static final Codec<Owners> CODEC = BlockPos.CODEC.listOf().fieldOf("owners").codec()
                .xmap(Owners::new, owners -> List.copyOf(owners.positions));
        /** O tipo de correção não importa: os dados são do mesmo jogo; o 26.4 só não aceita nulo. */
        static final SavedDataType<Owners> TYPE = new SavedDataType<>(Steelworks.id("steelworks_resonanz"),
                Owners::new, CODEC, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);

        final Set<BlockPos> positions = new LinkedHashSet<>();

        Owners() {
        }

        Owners(List<BlockPos> positions) {
            this.positions.addAll(positions);
        }
    }
}
