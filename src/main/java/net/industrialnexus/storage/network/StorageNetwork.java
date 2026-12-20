package net.industrialnexus.storage.network;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.block.entity.AssemblerBlockEntity;
import net.industrialnexus.storage.block.entity.PatternProviderBlockEntity;
import net.industrialnexus.storage.block.entity.DiskBayBlockEntity;
import net.industrialnexus.storage.block.entity.EnergyCellBlockEntity;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.craft.CraftPlanner;
import net.industrialnexus.storage.craft.Crafting;
import org.jetbrains.annotations.Nullable;
import net.industrialnexus.storage.block.entity.NetworkControllerBlockEntity;
import net.industrialnexus.storage.block.entity.StorageBusBlockEntity;
import net.industrialnexus.storage.disk.DiskInventory;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.disk.FluidDiskInventory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Uma rede de armazenamento: as posições dos blocos ligados, o controlador e as baias. O conteúdo não mora aqui: ele
 * está nos discos, e a rede só soma e reparte. Só funciona com exatamente um controlador, e com ele alimentado.
 */
public final class StorageNetwork {
    private final ServerLevel level;
    private final long built;
    private final Set<BlockPos> members;
    private final List<BlockPos> controllers;
    private final List<BlockPos> bays;
    private final List<BlockPos> assemblers;
    private final List<BlockPos> storageBuses;
    private final List<BlockPos> providers;
    private final List<BlockPos> energyCells;
    private final int devices;
    private final Set<BlockPos> unchanneled;
    private final List<BlockPos> tunnels;
    private final int coprocessors;
    private final int craftStorage;
    private final List<Cpu> cpus;

    /** CPU de fabricação: peças de fabricação encostadas, com pelo menos um armazenamento. */
    public record Cpu(int kilo, int coprocessors) {}

    /** As CPUs de fabricação da rede, em ordem fixa; cada uma é uma fila a mais no controlador. */
    public List<Cpu> cpus() {
        return this.cpus;
    }

    /** A soma dos "k" dos Armazenamentos de Fabricação com canal. */
    public int craftStorage() {
        return this.craftStorage;
    }

    /** Quantos passos de bancada a fila faz por vez: um por montador e mais um por Coprocessador de Fabricação. */
    public int craftSteps() {
        return this.assemblers.size() + this.coprocessors;
    }

    /** Os túneis ponto a ponto da rede (com canal). */
    public List<BlockPos> tunnels() {
        return this.tunnels;
    }

    /** Os aparelhos que não couberam nos canais dos cabos; para eles a rede não existe. */
    public Set<BlockPos> unchanneled() {
        return this.unchanneled;
    }

    StorageNetwork(ServerLevel level, long built, Set<BlockPos> members, List<BlockPos> controllers, List<BlockPos> bays,
                   List<BlockPos> assemblers, List<BlockPos> storageBuses, List<BlockPos> providers,
                   List<BlockPos> energyCells, int devices, Set<BlockPos> unchanneled, List<BlockPos> tunnels, int coprocessors, int craftStorage, List<Cpu> cpus) {
        this.cpus = List.copyOf(cpus);
        this.coprocessors = coprocessors;
        this.craftStorage = craftStorage;
        this.tunnels = List.copyOf(tunnels);
        this.unchanneled = Set.copyOf(unchanneled);
        this.level = level;
        this.built = built;
        this.members = Set.copyOf(members);
        this.controllers = List.copyOf(controllers);
        this.bays = List.copyOf(bays);
        this.assemblers = List.copyOf(assemblers);
        this.storageBuses = List.copyOf(storageBuses);
        this.providers = List.copyOf(providers);
        this.energyCells = List.copyOf(energyCells);
        this.devices = devices;
    }

    long built() {
        return this.built;
    }

    public Set<BlockPos> members() {
        return this.members;
    }

    public List<BlockPos> controllers() {
        return this.controllers;
    }

    /** Aparelhos ligados (tudo menos cabo), contando o controlador. */
    public int devices() {
        return this.devices;
    }

    /** Uma rede vale com um controlador só; sem nenhum ou com dois, ela para. */
    public boolean valid() {
        return this.controllers.size() == 1;
    }

    /** Válida e com o controlador alimentado. */
    public boolean online() {
        if (!valid()) return false;
        BlockPos pos = this.controllers.get(0);
        return this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof NetworkControllerBlockEntity controller
                && controller.powered();
    }

    /** Os discos de todas as baias carregadas, na ordem em que as baias foram achadas. */
    public List<DiskInventory> disks() {
        List<DiskInventory> disks = new ArrayList<>();
        for (BlockPos pos : this.bays) {
            if (this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof DiskBayBlockEntity bay) bay.collectDisks(disks);
        }
        return disks;
    }

    /** Os barramentos de armazenamento carregados. */
    private List<StorageBusBlockEntity> storageBuses() {
        List<StorageBusBlockEntity> buses = new ArrayList<>();
        for (BlockPos pos : this.storageBuses) {
            if (!this.level.isLoaded(pos)) continue;
            if (this.level.getBlockEntity(pos) instanceof StorageBusBlockEntity bus) buses.add(bus);
            else if (this.level.getBlockEntity(pos) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity host) buses.addAll(host.partsOf(StorageBusBlockEntity.class));
        }
        return buses;
    }

    /**
     * Põe até {@code amount} na rede; devolve quanto entrou. A ordem: inventários de fora que escolheram o item no
     * filtro, depois os discos, depois os inventários de fora sem filtro.
     */
    public long insert(ItemVariant variant, long amount, boolean simulate) {
        if (!online() || variant.isBlank() || amount <= 0) return 0;
        if (DiskItem.isFilledDisk(variant.toStack())) return 0;
        List<StorageBusBlockEntity> buses = storageBuses();
        long left = amount;
        for (StorageBusBlockEntity bus : buses) {
            if (left > 0 && bus.filtered()) left -= bus.insert(variant, left, simulate);
        }
        if (left > 0) left -= insertDisks(variant, left, simulate);
        for (StorageBusBlockEntity bus : buses) {
            if (left > 0 && !bus.filtered()) left -= bus.insert(variant, left, simulate);
        }
        return amount - left;
    }

    /** Só nos discos, sem os inventários de fora. Primeiro nos discos que já têm aquele item. */
    public long insertDisks(ItemVariant variant, long amount, boolean simulate) {
        if (!online() || variant.isBlank() || amount <= 0) return 0;
        if (DiskItem.isFilledDisk(variant.toStack())) return 0;
        List<DiskInventory> disks = disks();
        long left = amount;
        for (DiskInventory disk : disks) {
            if (left <= 0) break;
            if (disk.amount(variant) > 0) left -= disk.insert(variant, left, simulate);
        }
        for (DiskInventory disk : disks) {
            if (left <= 0) break;
            // quem já tinha o item foi visto na primeira volta (e continua tendo, simulando ou não)
            if (disk.amount(variant) == 0) left -= disk.insert(variant, left, simulate);
        }
        return amount - left;
    }

    /** Tira até {@code amount} da rede; devolve quanto saiu. Primeiro dos discos, depois dos inventários de fora. */
    public long extract(ItemVariant variant, long amount, boolean simulate) {
        if (!online() || variant.isBlank() || amount <= 0) return 0;
        long left = amount - extractDisks(variant, amount, simulate);
        for (StorageBusBlockEntity bus : storageBuses()) {
            if (left <= 0) break;
            left -= bus.extract(variant, left, simulate);
        }
        return amount - left;
    }

    /** Só dos discos. */
    public long extractDisks(ItemVariant variant, long amount, boolean simulate) {
        if (!online() || variant.isBlank() || amount <= 0) return 0;
        long left = amount;
        for (DiskInventory disk : disks()) {
            if (left <= 0) break;
            left -= disk.extract(variant, left, simulate);
        }
        return amount - left;
    }

    /** Tudo o que a rede guarda, nos discos e nos inventários de fora, somado por tipo. Vazio se a rede está parada. */
    public Map<ItemVariant, Long> contents() {
        Map<ItemVariant, Long> contents = diskContents();
        if (online()) for (StorageBusBlockEntity bus : storageBuses()) bus.collect(contents);
        return contents;
    }

    /** Só o que está nos discos. */
    public Map<ItemVariant, Long> diskContents() {
        Map<ItemVariant, Long> contents = new LinkedHashMap<>();
        if (!online()) return contents;
        for (DiskInventory disk : disks()) disk.items().forEach((variant, amount) -> contents.merge(variant, amount, Long::sum));
        return contents;
    }

    /** Cobra {@code amount} de energia de uma célula da rede que tenha o bastante; falso se nenhuma tem. */
    public boolean useCellEnergy(long amount) {
        for (BlockPos pos : this.energyCells) {
            if (this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof EnergyCellBlockEntity cell && cell.energy().use(amount)) {
                return true;
            }
        }
        return false;
    }

    /** Montadores ligados: é quantas fabricações a rede faz por rodada. */
    public int assemblerCount() {
        return this.assemblers.size();
    }

    /** As receitas de todos os padrões guardados nos montadores. Vazio se a rede está parada. */
    public List<CraftPattern> patterns() {
        List<CraftPattern> patterns = new ArrayList<>();
        if (!online()) return patterns;
        for (BlockPos pos : this.assemblers) {
            if (this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof AssemblerBlockEntity assembler) {
                assembler.collectPatterns(patterns);
            }
        }
        for (PatternProviderBlockEntity provider : providers()) provider.collectPatterns(patterns);
        return patterns;
    }

    public List<PatternProviderBlockEntity> providers() {
        List<PatternProviderBlockEntity> found = new ArrayList<>();
        for (BlockPos pos : this.providers) {
            if (this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof PatternProviderBlockEntity provider) found.add(provider);
        }
        return found;
    }

    /** O que aconteceu ao mandar um padrão de processamento para a máquina. */
    public enum Sent { DONE, BUSY, IMPOSSIBLE }

    /**
     * Manda os ingredientes de um padrão de processamento para a máquina de um provedor que o tenha. BUSY: a máquina
     * não aceitou agora, vale tentar depois. IMPOSSIBLE: ninguém tem o padrão ou falta ingrediente.
     */
    public Sent sendToMachine(CraftPattern pattern) {
        return sendToMachine(pattern, new Crafting.Stock() {
            @Override
            public long take(ItemVariant variant, long amount, boolean simulate) {
                return extract(variant, amount, simulate);
            }

            @Override
            public void give(ItemVariant variant, long amount) {
                insert(variant, amount, false);
            }
        });
    }

    /** O mesmo, tirando os ingredientes de {@code stock}. */
    public Sent sendToMachine(CraftPattern pattern, Crafting.Stock stock) {
        Map<ItemVariant, Long> needs = pattern.needs();
        for (Map.Entry<ItemVariant, Long> need : needs.entrySet()) {
            if (stock.take(need.getKey(), need.getValue(), true) < need.getValue()) return Sent.IMPOSSIBLE;
        }
        boolean anyone = false;
        for (PatternProviderBlockEntity provider : providers()) {
            if (!provider.holds(pattern)) continue;
            anyone = true;
            if (!provider.push(needs)) continue;
            needs.forEach((variant, amount) -> stock.take(variant, amount, false));
            return Sent.DONE;
        }
        return anyone ? Sent.BUSY : Sent.IMPOSSIBLE;
    }

    /** Quanto a rede tem de um item. */
    public long count(ItemVariant variant) {
        return contents().getOrDefault(variant, 0L);
    }

    /** O controlador desta rede, se ela vale e ele está carregado. */
    public @Nullable NetworkControllerBlockEntity controller() {
        if (!valid()) return null;
        BlockPos pos = this.controllers.get(0);
        return this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof NetworkControllerBlockEntity controller ? controller : null;
    }

    /**
     * Pede a fabricação de {@code amount} do item. Devolve o plano: se fechou, a fila já está no controlador e o que
     * ela gasta do estoque já foi separado; se não, diz o que falta.
     */
    public CraftPlanner.Plan requestCraft(ItemVariant variant, long amount) {
        NetworkControllerBlockEntity controller = controller();
        if (controller == null || !online()) return new CraftPlanner.Plan(List.of(), variant);
        CraftPlanner.Plan plan = CraftPlanner.plan(contents(), patterns(), variant, amount);
        if (plan.ok() && !controller.enqueue(plan.steps(), plan.uses(), this)) return new CraftPlanner.Plan(List.of(), variant);
        return plan;
    }

    /** Os discos de fluidos de todas as baias carregadas. */
    public List<FluidDiskInventory> fluidDisks() {
        List<FluidDiskInventory> disks = new ArrayList<>();
        for (BlockPos pos : this.bays) {
            if (this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof DiskBayBlockEntity bay) bay.collectFluidDisks(disks);
        }
        return disks;
    }

    /** Põe até {@code amount} gotas de fluido na rede; devolve quanto entrou. Primeiro nos discos que já têm aquele fluido. */
    public long insertFluid(FluidVariant variant, long amount, boolean simulate) {
        if (!online() || variant.isBlank() || amount <= 0) return 0;
        List<FluidDiskInventory> disks = fluidDisks();
        long left = amount;
        for (FluidDiskInventory disk : disks) {
            if (left > 0 && disk.amount(variant) > 0) left -= disk.insert(variant, left, simulate);
        }
        for (FluidDiskInventory disk : disks) {
            if (left > 0 && disk.amount(variant) == 0) left -= disk.insert(variant, left, simulate);
        }
        return amount - left;
    }

    /** Tira até {@code amount} gotas de fluido da rede; devolve quanto saiu. */
    public long extractFluid(FluidVariant variant, long amount, boolean simulate) {
        if (!online() || variant.isBlank() || amount <= 0) return 0;
        long left = amount;
        for (FluidDiskInventory disk : fluidDisks()) {
            if (left <= 0) break;
            left -= disk.extract(variant, left, simulate);
        }
        return amount - left;
    }

    /** Os fluidos que a rede guarda, em gotas, somados por tipo. Vazio se a rede está parada. */
    public Map<FluidVariant, Long> fluidContents() {
        Map<FluidVariant, Long> contents = new LinkedHashMap<>();
        if (!online()) return contents;
        for (FluidDiskInventory disk : fluidDisks()) disk.fluids().forEach((variant, amount) -> contents.merge(variant, amount, Long::sum));
        return contents;
    }

    /** Quantos discos há nas baias, de itens e de fluidos (cada um gasta um pouco de energia). */
    public int diskCount() {
        return disks().size() + fluidDisks().size();
    }
}
