package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.energy.fabric.EnergyNetworkManager;
import net.industrialnexus.energy.grid.EnergyNetwork;
import net.industrialnexus.steelworks.block.CurrentTransformerBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireNode;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Transformador de corrente ({@code EnergyMeterBlockEntity} do IE): dois pontos de fio no alto, 0 e 1, um fio em cada,
 * da mesma categoria, unidos por dentro (o {@code shuntConnection}). A cada tique anota a potência que passou pela
 * ligação de dentro; guarda as últimas 20 e dá a média. O comparador na base lê a média sobre o que o fio mais fraco
 * leva, de 0 a 15.
 */
public class CurrentTransformerBlockEntity extends BlockEntity implements WireConnectable {
    /** {@code lastPackets}: 20 tiques. */
    public static final int SAMPLES = 20;

    private final WireNode[][] nodes = new WireNode[WireType.Category.values().length][2];
    private final double[] samples = new double[SAMPLES];
    private int sampleCount;
    private int nextSample;
    private int comparator = -1;

    public CurrentTransformerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CURRENT_TRANSFORMER.get(), pos, state);
        for (WireType.Category category : WireType.Category.values()) {
            // sem limite próprio, como o disjuntor: o do fio desencapado da categoria
            double current = switch (category) {
                case LV -> WireType.COPPER.wireCurrent();
                case MV -> WireType.ELECTRUM.wireCurrent();
                default -> WireType.STEEL.wireCurrent();
            };
            for (int index = 0; index < 2; index++) this.nodes[category.ordinal()][index] = new WireNode(category, index, current);
        }
    }

    private Direction facing() {
        return getBlockState().getValue(CurrentTransformerBlock.FACING);
    }

    /** {@code getTargetedPoint}: o lado do medidor em que se clicou; se ali já há fio, o outro. */
    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        double across = facing().getAxis() == Direction.Axis.X ? hit.z : hit.x;
        ConnectionPoint byHit = new ConnectionPoint(this.worldPosition, across > 0.5 ? 0 : 1);
        if (this.level instanceof ServerLevel server && !WireNetwork.get(server).at(byHit).isEmpty()) {
            return new ConnectionPoint(this.worldPosition, 1 - byHit.index());
        }
        return byHit;
    }

    /** {@code canConnectCable}: só fio de energia; um por ponto, os dois da mesma categoria. */
    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        if (!type.energy() || point.index() > 1) return false;
        if (!(this.level instanceof ServerLevel server)) return true;
        WireNetwork network = WireNetwork.get(server);
        for (int index = 0; index < 2; index++) {
            for (Connection connection : network.at(new ConnectionPoint(this.worldPosition, index))) {
                if (index == point.index() || connection.type().category() != type.category()) return false;
            }
        }
        return true;
    }

    /** {@code getConnectionOffset}: os dois isoladores do alto, um de cada lado. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        double side = here.index() == 0 ? 0.8125 : 0.1875;
        return facing().getAxis() == Direction.Axis.X ? new Vec3(0.5, 1.4375, side) : new Vec3(side, 1.4375, 0.5);
    }

    @Override
    public Set<BlockPos> wireIgnored(ConnectionPoint point) {
        return Set.of(this.worldPosition, this.worldPosition.above());
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return index == 0 || index == 1 ? this.nodes[category().ordinal()][index] : null;
    }

    /** A categoria dos fios presos; sem fio, a baixa. */
    private WireType.Category category() {
        if (this.level instanceof ServerLevel server) {
            for (Connection connection : WireNetwork.get(server).at(this.worldPosition)) {
                if (connection.type().energy()) return connection.type().category();
            }
        }
        return WireType.Category.LV;
    }

    /** {@code getInternalConnections}: a energia passa sempre de um ponto ao outro. */
    @Override
    public void internalLinks(ConnectionPoint point, BiConsumer<BlockPos, EnergyNode> out) {
        EnergyNode other = wireNode(1 - point.index());
        if (other != null) out.accept(this.worldPosition, other);
    }

    // ── medição ────────────────────────────────────────────────────────────────────────────────
    public void serverTick(ServerLevel level) {
        if ((level.getGameTime() & 31L) == (this.worldPosition.asLong() & 31L) || this.comparator < 0) updateComparator(level);
        this.samples[this.nextSample] = powerThrough(level);
        this.nextSample = (this.nextSample + 1) % SAMPLES;
        this.sampleCount = Math.min(SAMPLES, this.sampleCount + 1);
    }

    /** A potência que passou neste tique pela ligação de dentro: a corrente no nó do ponto 0 vezes a tensão da rede. */
    private double powerThrough(ServerLevel level) {
        EnergyNode node = wireNode(0);
        for (EnergyNetwork<Long> network : EnergyNetworkManager.get(level).networksAt(this.worldPosition)) {
            double current = network.currentThrough(node);
            if (current > 0) return current * network.voltage();
        }
        return 0;
    }

    /** {@code getAveragePower}, em CW. */
    public double averagePower() {
        if (this.sampleCount == 0) return 0;
        double sum = 0;
        for (int i = 0; i < this.sampleCount; i++) sum += this.samples[i];
        return sum / this.sampleCount;
    }

    public int sampleCount() {
        return this.sampleCount;
    }

    /** {@code interact}: a média e quantos tiques ela cobre. */
    public void report(Player player) {
        player.sendOverlayMessage(Component.translatable("chat.industrialnexus.current_transformer",
                this.sampleCount, EnergyUnits.formatPower(averagePower())));
    }

    /** {@code updateComparatorValues}: a média sobre o que leva o lado mais fraco (a soma dos fios de cada ponto). */
    private void updateComparator(ServerLevel level) {
        int old = this.comparator;
        double maxPower = Double.MAX_VALUE;
        WireNetwork network = WireNetwork.get(level);
        for (int index = 0; index < 2; index++) {
            double point = 0;
            for (Connection connection : network.at(new ConnectionPoint(this.worldPosition, index))) {
                if (connection.type().energy()) point += connection.type().wireCurrent() * connection.type().voltage();
            }
            maxPower = Math.min(maxPower, point);
        }
        this.comparator = maxPower <= 0 ? 0 : (int) Math.ceil(15.0 * averagePower() / maxPower);
        if (old != this.comparator) {
            Block block = getBlockState().getBlock();
            level.updateNeighbourForOutputSignal(this.worldPosition, block);
            level.updateNeighbourForOutputSignal(this.worldPosition.above(), block);
        }
    }

    public int comparatorValue() {
        return Math.max(0, this.comparator);
    }

    /** Quebrado, os fios saem e cada um cai como um rolo no lugar ({@code removeAndDropConnection}). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        for (Connection connection : WireNetwork.get(server).removeAll(pos)) {
            Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }
}
