package net.industrialnexus.storage.network;

import net.industrialnexus.storage.block.DataCableBlock;
import net.industrialnexus.storage.block.entity.BridgeBlockEntity;
import net.industrialnexus.storage.registry.ASBlocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * As redes de armazenamento de um mundo. Uma rede é achada andando de bloco em bloco a partir de qualquer peça dela, e
 * fica guardada até um bloco de rede ser posto ou tirado, ou até vencer (para acompanhar pedaços do mundo que
 * carregam e descarregam).
 */
public final class StorageNetworks {
    /** Uma rede não passa deste tamanho; o que sobrar fica de fora. */
    public static final int MAX_BLOCKS = 4_096;
    /** Tiques que uma rede achada vale antes de ser procurada de novo. */
    public static final int LIFETIME = 100;

    private static final Map<ServerLevel, StorageNetworks> BY_LEVEL = new WeakHashMap<>();

    private final ServerLevel level;
    private final Map<BlockPos, StorageNetwork> membership = new HashMap<>();
    /** As pontes carregadas que têm cristal, por frequência. Cada ponte se anota e se tira daqui. */
    private final Map<Long, Set<BlockPos>> bridges = new HashMap<>();

    private StorageNetworks(ServerLevel level) {
        this.level = level;
    }

    public static StorageNetworks of(ServerLevel level) {
        return BY_LEVEL.computeIfAbsent(level, StorageNetworks::new);
    }

    /** Um bloco de rede foi posto ou tirado: todas as redes deste mundo são procuradas de novo no próximo uso. */
    public static void changed(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            StorageNetworks networks = BY_LEVEL.get(serverLevel);
            if (networks != null) networks.membership.clear();
        }
    }

    /** Uma ponte trocou de cristal, carregou ou saiu: {@code from} e {@code to} são as frequências (0: nenhuma). */
    public static void bridgeMoved(Level level, BlockPos pos, long from, long to) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        // só para tirar da lista não se cria a entrada do mundo
        StorageNetworks networks = to != 0 ? of(serverLevel) : BY_LEVEL.get(serverLevel);
        if (networks == null) return;
        if (from != 0) {
            Set<BlockPos> set = networks.bridges.get(from);
            if (set != null) {
                set.remove(pos);
                if (set.isEmpty()) networks.bridges.remove(from);
            }
        }
        if (to != 0) networks.bridges.computeIfAbsent(to, key -> new LinkedHashSet<>()).add(pos.immutable());
        networks.membership.clear();
    }

    /** Quantas pontes carregadas guardam um cristal desta frequência. */
    public int bridgeCount(long frequency) {
        Set<BlockPos> set = this.bridges.get(frequency);
        return set == null ? 0 : set.size();
    }

    /** O servidor parou: solta os mundos (cada entrada segura o seu, e sem isto eles ficariam na memória). */
    public static void clear() {
        BY_LEVEL.clear();
    }

    /** A rede de que o bloco em {@code pos} faz parte, ou nada se ali não há bloco de rede. */
    public static @Nullable StorageNetwork find(Level level, BlockPos pos) {
        return level instanceof ServerLevel serverLevel ? of(serverLevel).channeled(pos) : null;
    }

    public @Nullable StorageNetwork at(BlockPos pos) {
        StorageNetwork network = this.membership.get(pos);
        if (network != null) {
            if (this.level.getGameTime() - network.built() < LIFETIME) return network;
            for (BlockPos member : network.members()) this.membership.remove(member);
        }
        network = build(pos.immutable());
        if (network != null) {
            for (BlockPos member : network.members()) this.membership.put(member, network);
        }
        return network;
    }

    /** Como {@link #at}, mas um aparelho que ficou sem canal não tem rede: ele para, como se estivesse solto. */
    public @Nullable StorageNetwork channeled(BlockPos pos) {
        StorageNetwork network = at(pos);
        return network != null && network.unchanneled().contains(pos) ? null : network;
    }

    private @Nullable StorageNetwork build(BlockPos start) {
        if (!isNetworkBlock(start)) return null;
        Set<BlockPos> members = new LinkedHashSet<>();
        List<BlockPos> controllers = new ArrayList<>();
        List<BlockPos> bays = new ArrayList<>();
        List<BlockPos> assemblers = new ArrayList<>();
        List<BlockPos> storageBuses = new ArrayList<>();
        List<BlockPos> providers = new ArrayList<>();
        List<BlockPos> energyCells = new ArrayList<>();
        List<BlockPos> tunnels = new ArrayList<>();
        List<BlockPos> coprocessors = new ArrayList<>();
        java.util.Map<BlockPos, Integer> craftStorages = new java.util.HashMap<>();
        java.util.Set<BlockPos> craftPieces = new java.util.HashSet<>();
        int devices = 0;
        // quem encosta em quem, para depois achar o caminho de cada aparelho até o controlador
        Map<BlockPos, List<BlockPos>> links = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        members.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            BlockState state = this.level.getBlockState(pos);
            Block block = state.getBlock();
            if (block == ASBlocks.CRAFTING_UNIT.get() || block == ASBlocks.CRAFTING_COPROCESSOR.get() || block == ASBlocks.CRAFTING_MONITOR.get()
                    || block instanceof net.industrialnexus.storage.block.CraftingStorageBlock) craftPieces.add(pos);
            if (block == ASBlocks.NETWORK_CONTROLLER.get()) controllers.add(pos);
            else if (block == ASBlocks.DISK_BAY.get()) bays.add(pos);
            else if (block == ASBlocks.ASSEMBLER.get()) assemblers.add(pos);
            else if (block == ASBlocks.STORAGE_BUS.get()) storageBuses.add(pos);
            else if (block == ASBlocks.PATTERN_PROVIDER.get()) providers.add(pos);
            else if (block == ASBlocks.ENERGY_CELL.get() || block == ASBlocks.DENSE_ENERGY_CELL.get() || block == ASBlocks.CREATIVE_ENERGY_CELL.get() || block == ASBlocks.ENERGY_ACCEPTOR.get() || block == ASBlocks.VIBRATION_CHAMBER.get()) energyCells.add(pos);
            else if (block == ASBlocks.P2P_TUNNEL.get()) tunnels.add(pos);
            else if (block == ASBlocks.CRAFTING_COPROCESSOR.get()) coprocessors.add(pos);
            else if (block instanceof net.industrialnexus.storage.block.CraftingStorageBlock storage) craftStorages.put(pos, storage.kilo());
            if (block instanceof NetworkBlock networkBlock && networkBlock.isDevice()) devices++;
            // as peças presas a um cabo contam como aparelhos, e um barramento de armazenamento ali entra na lista
            if (block instanceof DataCableBlock && this.level.getBlockEntity(pos) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity host && host.partCount() > 0) {
                devices += host.partCount();
                if (host.partOf(net.industrialnexus.storage.block.entity.StorageBusBlockEntity.class) != null) storageBuses.add(pos);
            }
            for (Direction direction : Direction.values()) {
                if (members.size() >= MAX_BLOCKS) break;
                BlockPos next = pos.relative(direction);
                if (!isNetworkBlock(next)) continue;
                // dois cabos de cores que não combinam ficam lado a lado sem se ligar
                if (!DataCableBlock.linked(state, this.level.getBlockState(next))) continue;
                links.computeIfAbsent(pos, key -> new ArrayList<>(6)).add(next);
                if (members.contains(next)) continue;
                members.add(next);
                queue.add(next);
            }
            // a ponte continua na outra ponte do mesmo par, esteja onde estiver
            if (block == ASBlocks.LONG_RANGE_BRIDGE.get() && this.level.getBlockEntity(pos) instanceof BridgeBlockEntity bridge
                    && bridge.frequency() != 0) {
                for (BlockPos far : this.bridges.getOrDefault(bridge.frequency(), Set.of())) {
                    if (members.size() >= MAX_BLOCKS) break;
                    if (far.equals(pos) || !isNetworkBlock(far)) continue;
                    if (!(this.level.getBlockEntity(far) instanceof BridgeBlockEntity other) || other.frequency() != bridge.frequency()) continue;
                    links.computeIfAbsent(pos, key -> new ArrayList<>(6)).add(far);
                    if (members.contains(far)) continue;
                    members.add(far);
                    queue.add(far);
                }
            }
        }
        Set<BlockPos> unchanneled = controllers.size() == 1 ? unchanneled(controllers.get(0), members, links) : Set.of();
        bays.removeAll(unchanneled);
        assemblers.removeAll(unchanneled);
        storageBuses.removeAll(unchanneled);
        providers.removeAll(unchanneled);
        tunnels.removeAll(unchanneled);
        coprocessors.removeAll(unchanneled);
        craftStorages.keySet().removeAll(unchanneled);
        craftPieces.removeAll(unchanneled);
        List<StorageNetwork.Cpu> cpus = new ArrayList<>();
        List<BlockPos> ordered = new ArrayList<>(craftPieces);
        ordered.sort(java.util.Comparator.comparingLong(BlockPos::asLong));
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        for (BlockPos first : ordered) {
            if (!seen.add(first)) continue;
            int kilo = 0, helpers = 0, pieces = 0;
            int minX = first.getX(), minY = first.getY(), minZ = first.getZ(), maxX = minX, maxY = minY, maxZ = minZ;
            ArrayDeque<BlockPos> group = new ArrayDeque<>(List.of(first));
            while (!group.isEmpty()) {
                BlockPos piece = group.poll();
                pieces++;
                minX = Math.min(minX, piece.getX()); maxX = Math.max(maxX, piece.getX());
                minY = Math.min(minY, piece.getY()); maxY = Math.max(maxY, piece.getY());
                minZ = Math.min(minZ, piece.getZ()); maxZ = Math.max(maxZ, piece.getZ());
                kilo += craftStorages.getOrDefault(piece, 0);
                if (coprocessors.contains(piece)) helpers++;
                for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                    BlockPos next = piece.relative(side);
                    if (craftPieces.contains(next) && seen.add(next)) group.add(next);
                }
            }
            // só vale como CPU um bloco fechado: as peças enchem a caixa inteira, sem buraco nem ponta sobrando
            boolean closed = pieces == (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
            if (kilo > 0 && closed) cpus.add(new StorageNetwork.Cpu(kilo, helpers));
        }
        return new StorageNetwork(this.level, this.level.getGameTime(), members, controllers, bays, assemblers, storageBuses, providers, energyCells,
                devices - unchanneled.size(), unchanneled, tunnels, coprocessors.size(), craftStorages.values().stream().mapToInt(Integer::intValue).sum(), cpus);
    }

    /**
     * Os aparelhos que ficaram sem canal. Cada aparelho (menos o controlador, as células de energia e as pontes) ocupa
     * um canal em cada cabo do caminho mais curto até o controlador; o cabo fino e o coberto levam oito, o denso
     * trinta e dois. Os mais perto do controlador são atendidos primeiro. Aparelho encostado em aparelho não gasta
     * canal de ninguém: só os cabos têm limite.
     */
    private Set<BlockPos> unchanneled(BlockPos root, Set<BlockPos> members, Map<BlockPos, List<BlockPos>> links) {
        Map<BlockPos, BlockPos> parent = new HashMap<>();
        List<BlockPos> order = new ArrayList<>(members.size());
        ArrayDeque<BlockPos> walk = new ArrayDeque<>();
        parent.put(root, root);
        walk.add(root);
        while (!walk.isEmpty()) {
            BlockPos pos = walk.poll();
            order.add(pos);
            for (BlockPos next : links.getOrDefault(pos, List.of())) {
                if (members.contains(next) && parent.putIfAbsent(next, pos) == null) walk.add(next);
            }
        }
        Map<BlockPos, Integer> used = new HashMap<>();
        Set<BlockPos> without = new java.util.HashSet<>();
        List<BlockPos> path = new ArrayList<>();
        for (BlockPos pos : order) {
            Block block = this.level.getBlockState(pos).getBlock();
            // um cabo com peças presas pede um canal por peça
            int need = block instanceof DataCableBlock && this.level.getBlockEntity(pos) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity host ? host.partCount() : 0;
            if (need == 0 && (!(block instanceof NetworkBlock networkBlock) || !networkBlock.isDevice() || block == ASBlocks.NETWORK_CONTROLLER.get()
                    || block == ASBlocks.ENERGY_CELL.get() || block == ASBlocks.LONG_RANGE_BRIDGE.get())) continue;
            if (need == 0) need = 1;
            path.clear();
            boolean free = true;
            for (BlockPos step = parent.get(pos); !step.equals(root); step = parent.get(step)) {
                if (!(this.level.getBlockState(step).getBlock() instanceof DataCableBlock cable)) continue;
                if (used.getOrDefault(step, 0) + need > cable.channels()) {
                    free = false;
                    break;
                }
                path.add(step);
            }
            if (!free) {
                without.add(pos);
                continue;
            }
            for (BlockPos step : path) used.merge(step, need, Integer::sum);
        }
        return without;
    }

    private boolean isNetworkBlock(BlockPos pos) {
        return this.level.isLoaded(pos) && this.level.getBlockState(pos).getBlock() instanceof NetworkBlock;
    }
}
