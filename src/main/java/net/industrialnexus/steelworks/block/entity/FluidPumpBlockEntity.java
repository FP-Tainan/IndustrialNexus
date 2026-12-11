package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.nexus.mixin.FlowingFluidAccessor;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.FluidPumpBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A bomba de fluido ({@code FluidPumpBlockEntity} do IE). Cada tique despeja o tanque (4 baldes) pelas faces de saída,
 * repartido pelo que cada vizinho aceita; um cano recebe sob pressão (1000 mB por tanque em vez de 50) se a bomba tem os
 * 5 Flux de cada vez. Com sinal de redstone, cada face de entrada puxa do tanque encostado ali (pelo cano, de um tanque
 * da rede), 1000 mB com pressão ou 50 sem, e manda direto para as saídas. Encostada em fluido solto: se ele refaz fonte
 * (a água), tira um balde a cada 20 tiques de uma fonte com pelo menos duas fontes vizinhas; se não refaz (a lava),
 * procura as fontes ligadas (até 2048) e tira uma a cada 40 tiques, pondo pedregulho no lugar. Cada balde do mundo
 * custa 250 Flux. Guarda 8000 Flux.
 */
public class FluidPumpBlockEntity extends BlockEntity {
    public static final long TANK = 4 * FluidConstants.BUCKET;
    public static final long CAPACITY = Voltages.energy(8_000);
    /** {@code pump_consumption}: por balde tirado do mundo. */
    public static final long CONSUMPTION = Voltages.energy(250);
    /** {@code pump_consumption_accelerate}: por vez que o fluido vai sob pressão. */
    public static final long ACCELERATE = Voltages.energy(5);
    /** {@code closedListMax}. */
    private static final int MAX_FOUND = 2048;

    private final SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return TANK;
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    private final Map<Direction, Storage<FluidVariant>> sided = new EnumMap<>(Direction.class);
    private final Input input = new Input();
    private long stored;
    private boolean placeCobble = true;
    private boolean redstoneInverted;
    // a busca das fontes ({@code checkAreaTick}); não é guardada, recomeça ao carregar
    private boolean checkingArea;
    private @Nullable Fluid searchFluid;
    private final List<BlockPos> open = new ArrayList<>();
    private final List<BlockPos> found = new ArrayList<>();
    private final Set<BlockPos> checked = new HashSet<>();

    public FluidPumpBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FLUID_PUMP.get(), pos, state);
        for (Direction side : Direction.values()) {
            this.sided.put(side, new FilteringStorage<>(this.tank) {
                @Override
                protected boolean canInsert(FluidVariant resource) {
                    return config(side) == SideConfig.INPUT;
                }

                @Override
                protected boolean canExtract(FluidVariant resource) {
                    return config(side) == SideConfig.OUTPUT;
                }
            });
        }
    }

    public SideConfig config(Direction side) {
        return FluidPumpBlock.config(getBlockState(), side);
    }

    /** {@code SidedFluidHandler}: por cada face, entra se ela é entrada e sai se é saída. */
    public Storage<FluidVariant> storage(Direction side) {
        return this.sided.get(side);
    }

    // --- trabalho ---

    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        if (this.tank.amount > 0) {
            try (Transaction transaction = Transaction.openOuter()) {
                FluidVariant fluid = this.tank.variant;
                long out = output(fluid, this.tank.amount, transaction);
                if (out > 0 && this.tank.extract(fluid, out, transaction) == out) transaction.commit();
            }
        }
        if (canRun()) {
            for (Direction side : Direction.values()) {
                if (config(side) != SideConfig.INPUT) continue;
                Storage<FluidVariant> source = FluidStorage.SIDED.find(server, this.worldPosition.relative(side), side.getOpposite());
                if (source != null) pull(source, canPressurize() ? FluidPipeBlockEntity.PRESSURIZED : FluidPipeBlockEntity.UNPRESSURIZED);
                else gatherInfinite(server, side);
            }
            int x = this.worldPosition.getX(), z = this.worldPosition.getZ();
            if (server.getGameTime() % 40L == ((x ^ z) % 40 + 40) % 40) {
                if (this.found.isEmpty()) prepareAreaCheck();
                else pumpFound(server);
            }
        }
        if (this.checkingArea) checkAreaTick(server);
    }

    /** Com sinal de redstone (na bomba ou na coluna), ou sem ele se a chave de fenda inverteu. */
    private boolean canRun() {
        boolean powered = this.level.hasNeighborSignal(this.worldPosition) || this.level.hasNeighborSignal(this.worldPosition.above());
        return powered != this.redstoneInverted;
    }

    /** O tanque encostado na entrada manda o que as saídas aceitam, sem passar pelo tanque da bomba. */
    private void pull(Storage<FluidVariant> source, long limit) {
        try (Transaction transaction = Transaction.openOuter()) {
            FluidVariant resource = StorageUtil.findExtractableResource(source, transaction);
            if (resource == null) return;
            long available;
            try (Transaction simulation = transaction.openNested()) {
                available = source.extract(resource, limit, simulation);
            }
            if (available <= 0) return;
            long out = output(resource, available, transaction);
            if (out > 0 && source.extract(resource, out, transaction) == out) transaction.commit();
        }
    }

    /**
     * {@code outputFluid}: reparte {@code amount} pelas faces de saída, na proporção do que cada vizinho aceita (o último
     * leva o resto). Para um cano, com energia, vai sob pressão e custa 5 Flux.
     */
    public long output(FluidVariant resource, long amount, TransactionContext transaction) {
        if (resource.isBlank() || amount <= 0 || this.level == null) return 0;
        long sum = 0;
        Map<Storage<FluidVariant>, Long> sorting = new LinkedHashMap<>();
        Map<Storage<FluidVariant>, Boolean> pipes = new java.util.HashMap<>();
        for (Direction side : Direction.values()) {
            if (config(side) != SideConfig.OUTPUT) continue;
            BlockPos at = this.worldPosition.relative(side);
            Storage<FluidVariant> target = FluidStorage.SIDED.find(this.level, at, side.getOpposite());
            if (target == null || sorting.containsKey(target)) continue;
            boolean pipe = this.level.getBlockEntity(at) instanceof FluidPipeBlockEntity;
            long accepted;
            try (Transaction simulation = transaction.openNested()) {
                accepted = pipe && canPressurize()
                        ? FluidPipeBlockEntity.pressurized(() -> target.insert(resource, amount, simulation))
                        : target.insert(resource, amount, simulation);
            }
            if (accepted > 0) {
                sorting.put(target, accepted);
                pipes.put(target, pipe);
                sum += accepted;
            }
        }
        if (sum <= 0) return 0;
        long done = 0, canAccept = amount;
        int i = 0;
        for (Map.Entry<Storage<FluidVariant>, Long> entry : sorting.entrySet()) {
            long part = (long) (amount * ((float) entry.getValue() / sum));
            if (i++ == sorting.size() - 1) part = canAccept;
            long share = part;
            Storage<FluidVariant> target = entry.getKey();
            long inserted;
            if (pipes.get(target) && canPressurize()) {
                payPressure();
                inserted = FluidPipeBlockEntity.pressurized(() -> target.insert(resource, share, transaction));
            } else {
                inserted = target.insert(resource, share, transaction);
            }
            done += inserted;
            canAccept -= inserted;
            if (canAccept <= 0) break;
        }
        return done;
    }

    /**
     * {@code gatherInfiniteFluidFromWorld}: a cada 20 tiques, de uma fonte que refaz (a água) com pelo menos duas fontes
     * iguais em volta, um balde para o tanque.
     */
    private void gatherInfinite(ServerLevel level, Direction side) {
        if (level.getGameTime() % 20L != Mth.positiveModulo(this.worldPosition.getX() ^ this.worldPosition.getZ(), 20)) return;
        if (this.stored < CONSUMPTION) return;
        BlockPos at = this.worldPosition.relative(side);
        FluidState state = level.getFluidState(at);
        if (!state.isSource() || !canConvertToSource(level, state)) return;
        Fluid fluid = state.getType();
        if (!fits(fluid)) return;
        int sources = 0;
        for (Direction around : Direction.Plane.HORIZONTAL) {
            FluidState neighbour = level.getFluidState(at.relative(around));
            if (neighbour.getType() == fluid && neighbour.isSource()) sources++;
        }
        if (sources > 1) {
            this.stored -= CONSUMPTION;
            fill(fluid);
        }
    }

    /** O fluido refaz fonte sozinho ({@code FluidState.canConvertToSource}). */
    private static boolean canConvertToSource(ServerLevel level, FluidState state) {
        return state.getType() instanceof FlowingFluid flowing && ((FlowingFluidAccessor) flowing).industrialnexus$canConvertToSource(level);
    }

    private boolean fits(Fluid fluid) {
        try (Transaction simulation = Transaction.openOuter()) {
            return this.tank.insert(FluidVariant.of(fluid), FluidConstants.BUCKET, simulation) == FluidConstants.BUCKET;
        }
    }

    private void fill(Fluid fluid) {
        try (Transaction transaction = Transaction.openOuter()) {
            this.tank.insert(FluidVariant.of(fluid), FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
    }

    /** {@code prepareAreaCheck}: recomeça a busca pelos vizinhos das faces de entrada. */
    public void prepareAreaCheck() {
        this.open.clear();
        this.found.clear();
        this.checked.clear();
        this.searchFluid = null;
        for (Direction side : Direction.values()) {
            if (config(side) == SideConfig.INPUT) {
                this.open.add(this.worldPosition.relative(side));
                this.checkingArea = true;
            }
        }
    }

    /**
     * {@code checkAreaTick}: até 64 casas por tique, as fontes do primeiro fluido que não refaz, ligadas pelo mesmo
     * fluido, até 2048.
     */
    private void checkAreaTick(ServerLevel level) {
        int timeout = 0;
        while (timeout < 64 && this.found.size() < MAX_FOUND && !this.open.isEmpty()) {
            timeout++;
            BlockPos next = this.open.removeFirst();
            if (!this.checked.add(next) || !level.isLoaded(next)) continue;
            FluidState state = level.getFluidState(next);
            if (state.isEmpty() || canConvertToSource(level, state)) continue;
            Fluid fluid = state.getType();
            if (this.searchFluid != null && fluid != this.searchFluid) continue;
            if (this.searchFluid == null) this.searchFluid = fluid;
            if (drainable(level, next) != null) this.found.add(next);
            for (Direction side : Direction.values()) {
                BlockPos neighbour = next.relative(side);
                if (this.checked.contains(neighbour) || !level.isLoaded(neighbour)) continue;
                FluidState there = level.getFluidState(neighbour);
                if (!there.isEmpty() && !canConvertToSource(level, there) && there.getType() == this.searchFluid) this.open.add(neighbour);
            }
        }
        if (this.found.size() >= MAX_FOUND || this.open.isEmpty()) this.checkingArea = false;
    }

    /**
     * Tira a última fonte achada, se o tanque cabe um balde inteiro e há 250 Flux; com o pedregulho ligado, ele fica no
     * lugar. Desvio: a casa que já não tem fonte só sai da lista (o IE esperava {@code null} de {@code drainFluidBlock},
     * que nunca vem, e punha pedregulho onde quer que fosse).
     */
    private void pumpFound(ServerLevel level) {
        int last = this.found.size() - 1;
        BlockPos at = this.found.get(last);
        Fluid fluid = level.isLoaded(at) ? drainable(level, at) : null;
        if (fluid == null) {
            this.found.remove(last);
        } else if (fits(fluid) && this.stored >= CONSUMPTION) {
            this.stored -= CONSUMPTION;
            BlockState state = level.getBlockState(at);
            ((BucketPickup) state.getBlock()).pickupBlock(null, level, at, state);
            if (this.placeCobble) level.setBlockAndUpdate(at, Blocks.COBBLESTONE.defaultBlockState());
            fill(fluid);
            this.found.remove(last);
            setChanged();
        }
    }

    /** {@code Utils.drainFluidBlock}: o fluido de uma fonte que se tira com balde, ou nada. */
    private static @Nullable Fluid drainable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        FluidState fluid = state.getFluidState();
        return fluid.isSource() && state.getBlock() instanceof BucketPickup ? fluid.getType() : null;
    }

    // --- energia e pressão ---

    /** {@code canOutputPressurized(false)}: há energia para mandar sob pressão. */
    public boolean canPressurize() {
        return this.stored >= ACCELERATE;
    }

    /** {@code canOutputPressurized(true)}: paga a pressão. */
    public void payPressure() {
        if (this.stored >= ACCELERATE) {
            this.stored -= ACCELERATE;
            setChanged();
        }
    }

    public EnergySink energy() {
        return this.input;
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.clamp(energy, 0L, CAPACITY);
        setChanged();
    }

    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long powerDemand() {
            return Math.max(0, CAPACITY - stored);
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power <= 0) return;
            stored = Math.min(CAPACITY, stored + power);
            setChanged();
        }
    }

    // --- ferramentas ---

    /** Agachado com o martelo: liga ou desliga o pedregulho; devolve como ficou. */
    public boolean togglePlaceCobble() {
        this.placeCobble = !this.placeCobble;
        setChanged();
        return this.placeCobble;
    }

    public boolean placesCobble() {
        return this.placeCobble;
    }

    /** A chave de fenda: devolve se ficou invertido. */
    public boolean toggleRedstone() {
        this.redstoneInverted = !this.redstoneInverted;
        setChanged();
        return this.redstoneInverted;
    }

    public FluidVariant fluid() {
        return this.tank.variant;
    }

    public long amount() {
        return this.tank.amount;
    }

    public void setFluid(FluidVariant variant, long amount) {
        this.tank.variant = amount <= 0 ? FluidVariant.blank() : variant;
        this.tank.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("PlaceCobble", this.placeCobble);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        if (this.tank.amount > 0) output.store("Fluid", StoredFluid.CODEC, new StoredFluid(this.tank.variant, this.tank.amount));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.placeCobble = input.getBooleanOr("PlaceCobble", true);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        StoredFluid fluid = input.read("Fluid", StoredFluid.CODEC).orElse(null);
        if (fluid == null) setFluid(FluidVariant.blank(), 0);
        else setFluid(fluid.variant(), fluid.amount());
    }
}
