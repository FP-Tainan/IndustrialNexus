package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.ElectricLanternBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireNode;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * A lanterna elétrica ({@code ElectricLanternBlockEntity} do IE): um ponto de fio de baixa tensão que deixa a energia
 * passar para os outros fios presos nele e guarda um pouco para si. Gasta 1 Flux por tique; enquanto tem, fica acesa
 * e não deixa monstro nascer num raio de 32 blocos.
 */
public class ElectricLanternBlockEntity extends BlockEntity implements WireConnectable, SpawnInterdiction.Interdictor {
    /** {@code lantern_energyDraw}: 1 Flux por tique. */
    public static final long DRAW = Voltages.energy(1);
    /** {@code lantern_maximumStorage}: 10 Flux. */
    public static final long CAPACITY = Voltages.energy(10);
    /** {@code getInterdictionRangeSquared}: 32 blocos. */
    private static final double RANGE_SQUARED = 1024.0;

    private final WireNode node = new WireNode(WireType.Category.LV, 0, WireType.COPPER.wireCurrent());
    private final Input input = new Input();
    private long stored;

    public ElectricLanternBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.ELECTRIC_LANTERN.get(), pos, state);
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.max(0, Math.min(CAPACITY, energy));
        setChanged();
    }

    public boolean active() {
        return getBlockState().getBlock() instanceof ElectricLanternBlock && getBlockState().getValue(ElectricLanternBlock.ACTIVE);
    }

    private Direction facing() {
        return getBlockState().getBlock() instanceof ElectricLanternBlock ? getBlockState().getValue(ElectricLanternBlock.FACING) : Direction.DOWN;
    }

    /** {@code tickServer}: com 1 Flux guardado, gasta e fica acesa; sem, apaga. */
    public void serverTick(ServerLevel level) {
        boolean was = active();
        boolean now = this.stored >= DRAW;
        if (now) {
            this.stored -= DRAW;
            setChanged();
        }
        if (now != was) level.setBlock(this.worldPosition, getBlockState().setValue(ElectricLanternBlock.ACTIVE, now), Block.UPDATE_ALL);
    }

    @Override
    public double interdictionRangeSquared() {
        return active() ? RANGE_SQUARED : 0.0;
    }

    // ── fios ─────────────────────────────────────────────────────────────────────────────

    public ConnectionPoint point() {
        return new ConnectionPoint(this.worldPosition, 0);
    }

    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        return point();
    }

    /** {@code canConnectCable}: fio de baixa tensão, quantos forem (a energia passa de um para outro). */
    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        return type.category() == WireType.Category.LV;
    }

    /**
     * {@code getConnectionOffset}: na ponta de baixo (ou de cima, virada), um quarto para o lado de onde o fio vem, no
     * eixo em que a outra ponta mais se afasta.
     */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        int xDif = other.pos().getX() - this.worldPosition.getX();
        int zDif = other.pos().getZ() - this.worldPosition.getZ();
        double y = facing() == Direction.UP ? 0.9375 : 0.0625;
        return Math.abs(xDif) >= Math.abs(zDif)
                ? new Vec3(xDif < 0 ? 0.25 : xDif > 0 ? 0.75 : 0.5, y, 0.5)
                : new Vec3(0.5, y, zDif < 0 ? 0.25 : zDif > 0 ? 0.75 : 0.5);
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return index == 0 ? this.node : null;
    }

    /** {@code isSink}: do ponto de fio sai também a entrada da lanterna. */
    @Override
    public void internalLinks(ConnectionPoint point, BiConsumer<BlockPos, EnergyNode> out) {
        out.accept(this.worldPosition, this.input);
    }

    /** Quebrada, os fios saem e cada um cai como um rolo no lugar. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        for (Connection connection : WireNetwork.get(server).removeAll(pos)) {
            Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }

    // ── salvamento ─────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("energyStorage", this.stored);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.stored = Math.max(0, Math.min(CAPACITY, in.getLongOr("energyStorage", 0L)));
    }

    /** {@code getRequestedEnergy} e {@code insertEnergy}: pede até encher. */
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
            setStoredEnergy(stored + power);
        }
    }
}
