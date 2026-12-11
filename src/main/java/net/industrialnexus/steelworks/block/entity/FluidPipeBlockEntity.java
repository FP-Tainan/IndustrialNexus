package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.industrialnexus.steelworks.block.FluidPipeBlock;
import net.industrialnexus.steelworks.block.FluidPipeBlock.Style;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Os lados ligáveis do cano, a rede dele, a repartição do que entra ({@code PipeFluidHandler.fill}) e o que se tira
 * por ele ({@code PipeFluidHandler.drain}): um tanque da rede sorteado pelo tique.
 */
public class FluidPipeBlockEntity extends BlockEntity {
    /** {@code AMOUNT_UNPRESSURIZED}: o que cada tanque recebe por vez sem bomba (50 mB). */
    public static final long UNPRESSURIZED = 50 * FluidConstants.BUCKET / 1000;
    /** {@code getTransferableAmount(true)}: com pressão (o que a bomba manda ou puxa), 1000 mB por tanque. */
    public static final long PRESSURIZED = FluidConstants.BUCKET;
    /** O que corre agora está sob pressão: o componente {@code FLUID_PRESSURIZED} que a bomba põe no fluido do IE. */
    private static final ThreadLocal<Boolean> PRESSURE = ThreadLocal.withInitial(() -> false);
    /** {@code getConnectedFluidHandlers}: a busca para depois de tantos canos. */
    private static final int MAX_PIPES = 1024;
    /** As saídas de cada rede, por cano de onde se procurou; qualquer mudança num cano esquece as do nível. */
    private static final Map<Level, Map<BlockPos, Set<Output>>> NETWORKS = new WeakHashMap<>();

    /** Um tanque na ponta da rede: está em {@code pos}, visto do cano pelo lado {@code side}. */
    public record Output(BlockPos pos, Direction side) {
    }

    private final boolean[] sideConfig = {true, true, true, true, true, true};
    private final Map<Direction, Storage<FluidVariant>> inlets = new EnumMap<>(Direction.class);

    public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FLUID_PIPE.get(), pos, state);
        for (Direction side : Direction.values()) this.inlets.put(side, new Inlet(side));
    }

    public static void forgetNetworks(Level level) {
        NETWORKS.remove(level);
    }

    public boolean connectable(Direction side) {
        return this.sideConfig[side.get3DDataValue()];
    }

    /** O que se vê por {@code side}: nada se o lado está desligado ({@code registerCapabilities}). */
    public @Nullable Storage<FluidVariant> storage(@Nullable Direction side) {
        return side != null && connectable(side) ? this.inlets.get(side) : null;
    }

    /**
     * {@code updateConnectionByte} e {@code getConnectionStyle}: liga cada lado aberto que encosta em quem tem tanque; o
     * lado é liso só quando o cano é reto e o vizinho é um cano reto no mesmo eixo, senão leva flange.
     */
    public static BlockState connect(Level level, BlockPos pos, BlockState state, boolean @Nullable [] config) {
        int connections = 0;
        for (Direction d : Direction.values()) {
            int bit = 1 << d.get3DDataValue();
            BlockPos next = pos.relative(d);
            if (!level.isLoaded(next)) {
                if (FluidPipeBlock.style(state, d) != Style.NONE) connections |= bit;
                continue;
            }
            if (config != null && !config[d.get3DDataValue()]) continue;
            if (FluidStorage.SIDED.find(level, next, d.getOpposite()) != null) connections |= bit;
        }
        BlockState out = state;
        for (Direction d : Direction.values()) {
            Style style;
            if ((connections & 1 << d.get3DDataValue()) == 0) style = Style.NONE;
            else if (connections != 3 && connections != 12 && connections != 48) style = Style.FLANGE;
            else {
                BlockState neighbour = level.getBlockState(pos.relative(d));
                style = Style.FLANGE;
                if (neighbour.getBlock() instanceof FluidPipeBlock) {
                    int theirs = 1 << d.getOpposite().get3DDataValue();
                    for (Direction e : Direction.values()) if (FluidPipeBlock.style(neighbour, e) != Style.NONE) theirs |= 1 << e.get3DDataValue();
                    if (theirs == connections) style = Style.PLAIN;
                }
            }
            out = out.setValue(FluidPipeBlock.SIDES.get(d), style);
        }
        return out;
    }

    /** Refaz as ligações; mudou, troca o estado (o que avisa os vizinhos) e esquece as redes. */
    public void refresh() {
        if (this.level == null || this.level.isClientSide()) return;
        BlockState now = getBlockState();
        BlockState next = connect(this.level, this.worldPosition, now, this.sideConfig);
        if (next != now) {
            this.level.setBlock(this.worldPosition, next, Block.UPDATE_ALL);
            forgetNetworks(this.level);
        }
    }

    /** {@code onBEPlaced}: os canos vizinhos que têm o lado de cá desligado desligam o deste também. */
    public void adoptNeighbours() {
        if (this.level == null) return;
        for (Direction d : Direction.values()) {
            if (this.level.getBlockEntity(this.worldPosition.relative(d)) instanceof FluidPipeBlockEntity neighbour && !neighbour.connectable(d.getOpposite())) {
                this.sideConfig[d.get3DDataValue()] = false;
            }
        }
        setChanged();
        refresh();
    }

    /** {@code toggleSide}: liga ou desliga {@code side} aqui e no cano vizinho; devolve se ficou ligado. */
    public boolean toggleSide(Direction side) {
        boolean on = !connectable(side);
        setSide(side, on);
        if (this.level != null && this.level.getBlockEntity(this.worldPosition.relative(side)) instanceof FluidPipeBlockEntity neighbour) {
            neighbour.setSide(side.getOpposite(), on);
        }
        if (this.level != null) forgetNetworks(this.level);
        return on;
    }

    private void setSide(Direction side, boolean on) {
        this.sideConfig[side.get3DDataValue()] = on;
        setChanged();
        refresh();
    }

    /** {@code getConnectedFluidHandlers}: os tanques (que não são cano) encostados na rede que passa por {@code node}. */
    public static Set<Output> outputs(Level level, BlockPos node) {
        Map<BlockPos, Set<Output>> cache = NETWORKS.computeIfAbsent(level, l -> new java.util.HashMap<>());
        Set<Output> cached = cache.get(node);
        if (cached != null) return cached;
        Set<Output> found = new LinkedHashSet<>();
        Set<BlockPos> closed = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(node);
        while (!open.isEmpty() && closed.size() < MAX_PIPES) {
            BlockPos next = open.poll();
            if (closed.contains(next) || !(level.getBlockEntity(next) instanceof FluidPipeBlockEntity pipe)) continue;
            closed.add(next);
            for (Direction d : Direction.values()) {
                if (!pipe.connectable(d)) continue;
                BlockPos beyond = next.relative(d);
                if (!level.isLoaded(beyond)) continue;
                if (level.getBlockEntity(beyond) instanceof FluidPipeBlockEntity) open.add(beyond);
                else if (FluidStorage.SIDED.find(level, beyond, d.getOpposite()) != null) found.add(new Output(beyond, d));
            }
        }
        cache.put(node, found);
        return found;
    }

    /** {@code getTransferableAmount}: sem a bomba, 50 mB por tanque de cada vez; sob pressão, 1000. */
    private static long transferable() {
        return PRESSURE.get() ? PRESSURIZED : UNPRESSURIZED;
    }

    /** Faz {@code action} com o fluido sob pressão (o que a bomba com energia põe no cano). */
    public static <T> T pressurized(java.util.function.Supplier<T> action) {
        boolean before = PRESSURE.get();
        PRESSURE.set(true);
        try {
            return action.get();
        } finally {
            PRESSURE.set(before);
        }
    }

    /** O lado {@code side} do cano: aceita fluido e reparte pela rede, sem guardar nada; e deixa tirar de um tanque dela. */
    private final class Inlet implements Storage<FluidVariant> {
        private final Direction side;

        Inlet(Direction side) {
            this.side = side;
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0 || level == null || level.isClientSide()) return 0;
            Set<Output> outputs = outputs(level, worldPosition);
            if (outputs.isEmpty()) return 0;
            BlockPos from = worldPosition.relative(this.side);
            long canAccept = maxAmount;
            long sum = 0;
            Map<Storage<FluidVariant>, Long> sorting = new LinkedHashMap<>();
            Map<Storage<FluidVariant>, BlockPos> where = new java.util.HashMap<>();
            for (Output output : outputs) {
                if (output.pos().equals(from) || output.pos().equals(worldPosition) || !level.isLoaded(output.pos())) continue;
                Storage<FluidVariant> target = FluidStorage.SIDED.find(level, output.pos(), output.side().getOpposite());
                if (target == null || sorting.containsKey(target)) continue;
                long limit = Math.min(transferable(output.pos()), canAccept);
                long accepted;
                try (Transaction simulation = transaction.openNested()) {
                    accepted = target.insert(resource, limit, simulation);
                }
                if (accepted > 0) {
                    sorting.put(target, accepted);
                    where.put(target, output.pos());
                    sum += accepted;
                }
            }
            if (sum <= 0) return 0;
            long filled = 0;
            for (Map.Entry<Storage<FluidVariant>, Long> entry : sorting.entrySet()) {
                long amount = entry.getValue();
                BlockPos at = where.get(entry.getKey());
                if (sum > maxAmount) {
                    long limit = Math.min(transferable(at), canAccept);
                    float priority = (float) amount / sum;
                    float cap = Math.min(maxAmount * priority, (float) limit);
                    // Mth.clamp do IE: abaixo de 1 vira 1, acima do teto vira o teto (sem reclamar se o teto for menor)
                    amount = (long) Math.ceil(amount < 1.0F ? 1.0F : Math.min((float) amount, cap));
                    amount = Math.min(amount, canAccept);
                }
                long inserted = entry.getKey().insert(resource, amount, transaction);
                // passou de 50 mB para uma bomba: a pressão foi dela, e ela paga ({@code canOutputPressurized(tile, true)})
                if (inserted > UNPRESSURIZED && level.getBlockEntity(at) instanceof FluidPumpBlockEntity pump) {
                    transaction.addOuterCloseCallback(result -> { if (result.wasCommitted()) pump.payPressure(); });
                }
                filled += inserted;
                canAccept -= inserted;
                if (canAccept <= 0) break;
            }
            return filled;
        }

        /**
         * Quanto vai a cada tanque: 1000 mB sob pressão, para uma bomba com energia para ela ou para uma válvula (que
         * sempre aceita pressão, {@code PipeValveBlockEntity.canOutputPressurized}); senão 50.
         */
        private long transferable(BlockPos target) {
            if (level != null && level.getBlockState(target).getBlock() instanceof net.industrialnexus.steelworks.block.PipeValveBlock) return PRESSURIZED;
            return level != null && level.getBlockEntity(target) instanceof FluidPumpBlockEntity pump && pump.canPressurize()
                    ? PRESSURIZED : FluidPipeBlockEntity.transferable();
        }

        /**
         * {@code drain}: tira de um dos tanques da rede (fora o de onde se puxa), sorteado pelo tique do jogo, então o
         * mesmo o tique inteiro; até 1000 mB se quem puxa é uma bomba com energia para a pressão, senão 50.
         */
        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0) return 0;
            Storage<FluidVariant> source = drainSource();
            if (source == null) return 0;
            return source.extract(resource, Math.min(maxAmount, drainLimit()), transaction);
        }

        private @Nullable Storage<FluidVariant> drainSource() {
            if (level == null || level.isClientSide()) return null;
            BlockPos from = worldPosition.relative(this.side);
            List<Output> list = new ArrayList<>();
            for (Output output : outputs(level, worldPosition)) if (!output.pos().equals(from)) list.add(output);
            if (list.isEmpty()) return null;
            // CURRENT_TICK_RANDOM.setSeed(HashCommon.mix(gameTime)), como no IE
            Random random = new Random(it.unimi.dsi.fastutil.HashCommon.mix(level.getGameTime()));
            Output chosen = list.get(list.size() == 1 ? 0 : random.nextInt(list.size()));
            if (!level.isLoaded(chosen.pos())) return null;
            return FluidStorage.SIDED.find(level, chosen.pos(), chosen.side().getOpposite());
        }

        private long drainLimit() {
            // quem puxa é uma válvula: ela sempre aceita pressão, como no IE
            if (level != null && level.getBlockState(worldPosition.relative(this.side)).getBlock() instanceof net.industrialnexus.steelworks.block.PipeValveBlock) return PRESSURIZED;
            return level != null && level.getBlockEntity(worldPosition.relative(this.side)) instanceof FluidPumpBlockEntity pump
                    && pump.canPressurize() ? PRESSURIZED : UNPRESSURIZED;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            Storage<FluidVariant> source = drainSource();
            if (source == null) return Collections.emptyIterator();
            List<StorageView<FluidVariant>> views = new ArrayList<>();
            for (StorageView<FluidVariant> view : source) {
                if (!view.isResourceBlank() && view.getAmount() > 0) views.add(new View(view.getResource(), view.getAmount(), view.getCapacity()));
            }
            return views.iterator();
        }

        /** O que um tanque da rede mostra pelo cano; tirar passa pelo cano, com o limite dele. */
        private final class View implements StorageView<FluidVariant> {
            private final FluidVariant resource;
            private final long amount;
            private final long capacity;

            View(FluidVariant resource, long amount, long capacity) {
                this.resource = resource;
                this.amount = amount;
                this.capacity = capacity;
            }

            @Override
            public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                return Inlet.this.extract(resource, maxAmount, transaction);
            }

            @Override
            public boolean isResourceBlank() {
                return this.resource.isBlank();
            }

            @Override
            public FluidVariant getResource() {
                return this.resource;
            }

            @Override
            public long getAmount() {
                return this.amount;
            }

            @Override
            public long getCapacity() {
                return this.capacity;
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        int closed = 0;
        for (int i = 0; i < 6; i++) if (!this.sideConfig[i]) closed |= 1 << i;
        output.putInt("Closed", closed);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int closed = input.getIntOr("Closed", 0);
        for (int i = 0; i < 6; i++) this.sideConfig[i] = (closed & 1 << i) == 0;
    }
}
