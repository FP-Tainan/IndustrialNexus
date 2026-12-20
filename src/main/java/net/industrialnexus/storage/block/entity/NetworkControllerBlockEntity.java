package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.disk.DiskContents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.energy.api.MultimeterReadable;
import net.industrialnexus.machines.energy.MachineEnergy;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.craft.Crafting;
import net.industrialnexus.storage.network.StorageNetwork;
import net.minecraft.server.level.ServerLevel;
import java.util.ArrayDeque;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/**
 * Controlador de rede: recebe energia do Craft Energy (220 MV) e paga, a cada tique, o gasto da rede inteira. Sem
 * energia a rede para: os discos continuam com tudo, mas nada entra nem sai. Uma rede só pode ter um controlador.
 */
public class NetworkControllerBlockEntity extends MachineBlockEntity {
    /** Gasto do controlador sozinho, em CW. */
    public static final long BASE_COST = 200;
    /** Gasto de cada aparelho ligado (baia, terminal, barramento), em CW. */
    public static final long DEVICE_COST = 50;
    /** Gasto de cada disco nas baias, em CW. */
    public static final long DISK_COST = 25;
    /** Reserva: 50 CWh. */
    public static final long CAPACITY = 50L * EnergyUnits.TICKS_PER_HOUR;
    public static final long MAX_INPUT = 4_400;

    /** Gasto de cada fabricação automática, em CW (cobrado uma vez, no tique em que ela é feita). */
    public static final long CRAFT_COST = 1_000;
    /** A cada tantos tiques, cada montador da rede faz uma fabricação da fila. */
    public static final int CRAFT_INTERVAL = 10;
    /** A fila não passa disto; pedido que não cabe é recusado. */
    public static final int MAX_QUEUE = 16_384;
    /** Quantos passos a mais cada "k" de Armazenamento de Fabricação deixa a fila guardar. */
    public static final int STEPS_PER_KILO = 1_024;
    private int queueLimit;

    public int queueLimit() {
        return this.queueLimit;
    }

    public static final int STATUS_NO_POWER = 0;
    public static final int STATUS_ONLINE = 1;
    public static final int STATUS_CONFLICT = 2;

    private final MachineEnergy energy;
    private boolean powered;
    private int status;
    private int devices;
    private int disks;
    private long cost;
    /** Fabricações pedidas, na ordem. É salva com o controlador. */
    private static final com.mojang.serialization.Codec<List<CraftPattern>> QUEUE_CODEC = CraftPattern.CODEC.listOf();
    /** Uma fila de fabricação: a do próprio controlador ou a de uma CPU de fabricação da rede. */
    private static final class Job {
        final ArrayDeque<CraftPattern> queue = new ArrayDeque<>();
        /** A cabeça já foi para uma máquina; segue quando a rede tiver {@link #waitTarget} do resultado. */
        boolean waiting;
        long waitTarget;
    }
    private final Job main = new Job();
    private final ArrayDeque<CraftPattern> queue = this.main.queue;
    /** Uma por CPU de fabricação: pedidos feitos com o controlador ocupado correm aqui, ao mesmo tempo. */
    private final List<Job> extras = new ArrayList<>();
    private int cpus;

    /** Quantas filas estão trabalhando agora (a do controlador e as das CPUs). */
    public int busyJobs() {
        int busy = this.main.queue.isEmpty() ? 0 : 1;
        for (Job job : this.extras) if (!job.queue.isEmpty()) busy++;
        return busy;
    }
    /** Aparelhos que ficaram sem canal na última conta. */
    private int unchanneled;
    /**
     * Os itens separados para a fila: o que o pedido gasta do estoque sai da rede na hora do pedido, e o que os passos
     * fabricam fica aqui enquanto um passo adiante ainda precisa. Ninguém mais mexe neles.
     */
    private final Map<ItemVariant, Long> held = new LinkedHashMap<>();
    /** Quanto de cada item os passos que restam na fila ainda consomem. */
    private final Map<ItemVariant, Long> pending = new HashMap<>();
    /** A cabeça da fila já foi para uma máquina; segue quando a rede tiver {@link #waitTarget} do resultado. */

    public NetworkControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.NETWORK_CONTROLLER.get(), pos, state, 0);
        this.energy = new MachineEnergy(this, Voltages.LOW, CAPACITY, MAX_INPUT);
    }

    @Override
    public void serverTick() {
        if (this.level == null) return;
        StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
        if (network == null || !network.valid()) {
            this.powered = false;
            this.status = STATUS_CONFLICT;
            this.cost = 0;
            return;
        }
        this.devices = network.devices() - 1;
        this.unchanneled = network.unchanneled().size();
        this.disks = network.diskCount();
        this.queueLimit = network.cpus().stream().mapToInt(cpu -> cpu.kilo() * STEPS_PER_KILO).max().orElse(0);
        this.cost = BASE_COST + this.devices * DEVICE_COST + this.disks * DISK_COST;
        // a reserva do controlador primeiro; se não der, uma célula de energia da rede paga o tique
        this.powered = this.energy.use(this.cost) || network.useCellEnergy(this.cost);
        this.status = this.powered ? STATUS_ONLINE : STATUS_NO_POWER;
        if (this.powered && this.level.getGameTime() % CRAFT_INTERVAL == 0) {
            List<StorageNetwork.Cpu> found = network.cpus();
            this.cpus = found.size();
            // a primeira CPU usa a fila principal; as outras, uma fila extra cada
            if (!this.queue.isEmpty()) workQueue(network, this.main, found.isEmpty() ? 1 : 1 + found.get(0).coprocessors());
            for (int i = 0; i < this.extras.size(); i++) {
                Job job = this.extras.get(i);
                if (!job.queue.isEmpty()) workQueue(network, job, i + 1 < found.size() ? 1 + found.get(i + 1).coprocessors() : 1);
            }
            if (queued() == 0 && !this.held.isEmpty()) release(network);
        }
    }

    /**
     * Uma rodada: uma fabricação por montador. Faltou ingrediente ou a receita mudou, o pedido inteiro é largado. Um
     * padrão de processamento vai para a máquina e a fila espera o resultado aparecer na rede antes de seguir.
     */
    private void workQueue(StorageNetwork network, Job job, int steps) {
        if (!(this.level instanceof ServerLevel serverLevel)) return;
        Crafting.Stock stock = stock(network);
        for (int i = steps; !job.queue.isEmpty(); i--) {
            CraftPattern head = job.queue.peek();
            if (head.processing()) {
                if (job.waiting) {
                    if (network.count(head.output().variant()) < job.waitTarget) return;
                    job.waiting = false;
                    finished(job.queue.poll(), network);
                    continue;
                }
                if (this.energy.stored() < CRAFT_COST) return;
                StorageNetwork.Sent sent = network.sendToMachine(head, stock);
                if (sent == StorageNetwork.Sent.IMPOSSIBLE) cancel(job);
                if (sent != StorageNetwork.Sent.DONE) return;
                this.energy.use(CRAFT_COST);
                job.waiting = true;
                job.waitTarget = network.count(head.output().variant()) + head.output().amount();
                setChanged();
                return;
            }
            if (i <= 0) return;
            if (this.energy.stored() < CRAFT_COST) return;
            if (!Crafting.craftOnce(serverLevel, stock, job.queue.peek())) {
                cancel(job);
                return;
            }
            this.energy.use(CRAFT_COST);
            finished(job.queue.poll(), network);
        }
    }

    /** Larga só este trabalho: os passos dele saem da conta e o que sobrar separado volta para a rede. */
    private void cancel(Job job) {
        for (CraftPattern step : job.queue) count(step, -1);
        job.queue.clear();
        job.waiting = false;
        if (this.level != null) {
            StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
            if (network != null) release(network);
        }
        setChanged();
    }

    /** Os separados primeiro, e a rede para o que faltar; o que é feito fica separado até {@link #release}. */
    private Crafting.Stock stock(StorageNetwork network) {
        return new Crafting.Stock() {
            @Override
            public long take(ItemVariant variant, long amount, boolean simulate) {
                long mine = Math.min(NetworkControllerBlockEntity.this.held.getOrDefault(variant, 0L), amount);
                long rest = amount - mine;
                long taken = mine + (rest > 0 ? network.extract(variant, rest, simulate) : 0);
                if (!simulate && mine > 0) {
                    if (NetworkControllerBlockEntity.this.held.merge(variant, -mine, Long::sum) <= 0) NetworkControllerBlockEntity.this.held.remove(variant);
                }
                return taken;
            }

            @Override
            public void give(ItemVariant variant, long amount) {
                NetworkControllerBlockEntity.this.held.merge(variant, amount, Long::sum);
            }
        };
    }

    /** Um passo acabou: ele sai da conta do que a fila ainda consome, e o que sobrou separado volta para a rede. */
    private void finished(CraftPattern step, StorageNetwork network) {
        count(step, -1);
        release(network);
        setChanged();
    }

    private void count(CraftPattern step, long sign) {
        step.needs().forEach((variant, amount) -> {
            if (this.pending.merge(variant, sign * amount, Long::sum) <= 0) this.pending.remove(variant);
        });
    }

    /** Devolve à rede o que está separado e nenhum passo da fila vai usar. O que a rede não aceitar fica aqui. */
    private void release(StorageNetwork network) {
        for (ItemVariant variant : new ArrayList<>(this.held.keySet())) {
            long excess = this.held.get(variant) - this.pending.getOrDefault(variant, 0L);
            if (excess <= 0) continue;
            long stored = network.insert(variant, excess, false);
            if (stored <= 0) continue;
            if (this.held.merge(variant, -stored, Long::sum) <= 0) this.held.remove(variant);
            setChanged();
        }
    }

    /** Põe fabricações no fim da fila; falso se não cabem. Sem separar nada: os passos tiram direto da rede. */
    public boolean enqueue(List<CraftPattern> steps) {
        // o controlador não fabrica sozinho: o pedido precisa de uma CPU de fabricação livre em que ele caiba
        StorageNetwork found = this.level == null ? null : StorageNetworks.find(this.level, this.worldPosition);
        List<StorageNetwork.Cpu> list = found == null ? List.of() : found.cpus();
        this.cpus = list.size();
        while (this.extras.size() < this.cpus - 1) this.extras.add(new Job());
        Job job = null;
        for (int i = 0; i < this.cpus && job == null; i++) {
            Job candidate = i == 0 ? this.main : this.extras.get(i - 1);
            if (candidate.queue.isEmpty() && steps.size() <= list.get(i).kilo() * STEPS_PER_KILO) job = candidate;
        }
        if (job == null) return false;
        job.queue.addAll(steps);
        for (CraftPattern step : steps) count(step, 1);
        setChanged();
        return true;
    }

    /** Põe um pedido na fila e separa já o que ele gasta do estoque ({@code uses}), para ninguém levar no meio. */
    public boolean enqueue(List<CraftPattern> steps, Map<ItemVariant, Long> uses, StorageNetwork network) {
        if (!enqueue(steps)) return false;
        uses.forEach((variant, amount) -> {
            long taken = network.extract(variant, amount, false);
            if (taken > 0) this.held.merge(variant, taken, Long::sum);
        });
        return true;
    }

    /** Quantos itens estão separados para a fila. */
    public long heldTotal() {
        long total = 0;
        for (long amount : this.held.values()) total += amount;
        return total;
    }

    /** Larga tudo o que está na fila e devolve os separados à rede. O que já foi para uma máquina fica lá. */
    public void cancelQueue() {
        this.queue.clear();
        for (Job job : this.extras) {
            job.queue.clear();
            job.waiting = false;
        }
        this.pending.clear();
        this.main.waiting = false;
        if (this.level != null) {
            StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
            if (network != null) release(network);
        }
        setChanged();
    }

    /** Quebrado o controlador, o que estava separado cai no chão junto. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) return;
        this.held.forEach((variant, amount) -> {
            long left = amount;
            while (left > 0) {
                int drop = (int) Math.min(left, variant.toStack().getMaxStackSize());
                net.minecraft.world.level.block.Block.popResource(this.level, pos, variant.toStack(drop));
                left -= drop;
            }
        });
        this.held.clear();
    }

    /** Está esperando uma máquina devolver o resultado? */
    public boolean waiting() {
        return this.main.waiting;
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != 0) return false;
        cancelQueue();
        return true;
    }

    /** A fila resumida: cada item que ainda vai sair e quantos, na ordem em que aparecem. */
    public Map<ItemVariant, Long> queueSummary() {
        Map<ItemVariant, Long> summary = new java.util.LinkedHashMap<>();
        for (CraftPattern pattern : this.queue) summary.merge(pattern.output().variant(), pattern.output().amount(), Long::sum);
        for (Job job : this.extras) for (CraftPattern pattern : job.queue) summary.merge(pattern.output().variant(), pattern.output().amount(), Long::sum);
        return summary;
    }

    /** Fabricações ainda na fila. */
    public int queued() {
        int total = this.queue.size();
        for (Job job : this.extras) total += job.queue.size();
        return total;
    }

    /** Se a rede foi paga no último tique. */
    public boolean powered() {
        return this.powered;
    }

    public MachineEnergy energy() {
        return this.energy;
    }

    /** Gasto da rede no último tique, em CW. */
    public long cost() {
        return this.cost;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(34, 26, menu -> Component.translatable(switch (menu.extra(0)) {
            case STATUS_ONLINE -> "gui.industrialnexus.network.online";
            case STATUS_CONFLICT -> "gui.industrialnexus.network.conflict";
            default -> "gui.industrialnexus.network.no_power";
        }));
        gui.text(34, 38, menu -> Component.translatable("gui.industrialnexus.network.devices", menu.extra(1)));
        gui.text(34, 49, menu -> Component.translatable("gui.industrialnexus.network.disks", menu.extra(2)));
        gui.text(34, 60, menu -> Component.translatable("gui.industrialnexus.network.cost", EnergyUnits.formatPower(menu.extra(3))));
        gui.text(34, 82, menu -> menu.extra(5) > 0 ? Component.translatable("gui.industrialnexus.network.unchanneled", menu.extra(5)) : Component.empty());
        gui.button(0, 118, 69, 52, 12, menu -> Component.translatable("gui.industrialnexus.network.cancel"));
        gui.text(34, 71, menu -> menu.extra(4) > 0 ? Component.translatable("gui.industrialnexus.network.queue", menu.extra(4)) : Component.empty());
    }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> this.status;
            case 1 -> this.devices;
            case 2 -> this.disks;
            case 3 -> clamp(this.cost);
            case 4 -> queued();
            case 5 -> this.unchanneled;
            default -> 0;
        };
    }

    @Override
    public EnergyNode energyNode() {
        return this.energy;
    }

    @Override
    protected long energyStored() {
        return this.energy.stored();
    }

    @Override
    protected long energyCapacity() {
        return this.energy.capacity();
    }

    @Override
    protected long lastPower() {
        return this.energy.lastReceived();
    }

    @Override
    public void multimeterReading(List<Double> values, List<String> units) {
        MultimeterReadable.electric(values, units, this.energy.voltage(), this.energy.lastReceived());
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        this.energy.save(output);
        // a fila vai junto: um pedido grande não se perde ao sair do mundo
        if (!this.queue.isEmpty()) output.store("Queue", QUEUE_CODEC, List.copyOf(this.queue));
        if (!this.held.isEmpty()) {
            List<DiskContents.Entry> entries = new ArrayList<>();
            this.held.forEach((variant, amount) -> entries.add(new DiskContents.Entry(variant, amount)));
            output.store("Held", DiskContents.CODEC, new DiskContents(entries));
        }
        if (this.extras.stream().anyMatch(job -> !job.queue.isEmpty())) {
            output.store("ExtraQueues", QUEUE_CODEC.listOf(), this.extras.stream().map(job -> List.copyOf(job.queue)).toList());
            output.store("ExtraWaits", com.mojang.serialization.Codec.LONG.listOf(), this.extras.stream().map(job -> job.waiting ? job.waitTarget : -1L).toList());
        }
        output.putBoolean("Waiting", this.main.waiting);
        output.putLong("WaitTarget", this.main.waitTarget);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        this.energy.load(input);
        this.queue.clear();
        input.read("Queue", QUEUE_CODEC).ifPresent(this.queue::addAll);
        this.extras.clear();
        input.read("ExtraQueues", QUEUE_CODEC.listOf()).ifPresent(queues -> {
            for (List<CraftPattern> steps : queues) {
                Job job = new Job();
                job.queue.addAll(steps);
                this.extras.add(job);
            }
        });
        input.read("ExtraWaits", com.mojang.serialization.Codec.LONG.listOf()).ifPresent(waits -> {
            for (int i = 0; i < waits.size() && i < this.extras.size(); i++) {
                Job job = this.extras.get(i);
                job.waiting = waits.get(i) >= 0 && !job.queue.isEmpty();
                job.waitTarget = Math.max(0, waits.get(i));
            }
        });
        this.pending.clear();
        for (CraftPattern step : this.queue) count(step, 1);
        for (Job job : this.extras) for (CraftPattern step : job.queue) count(step, 1);
        this.held.clear();
        input.read("Held", DiskContents.CODEC).ifPresent(contents -> contents.entries().forEach(entry -> {
            if (!entry.variant().isBlank() && entry.amount() > 0) this.held.merge(entry.variant(), entry.amount(), Long::sum);
        }));
        this.main.waiting = input.getBooleanOr("Waiting", false) && !this.queue.isEmpty();
        this.main.waitTarget = input.getLongOr("WaitTarget", 0L);
    }
}
