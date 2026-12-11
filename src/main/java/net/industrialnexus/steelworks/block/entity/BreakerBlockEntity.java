package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.steelworks.block.BreakerBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.BreakerGeometry;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Disjuntor ({@code BreakerSwitchBlockEntity} do IE): dois pontos de fio, a esquerda (0) e a direita (1), cada um com
 * um fio só, e todos da mesma categoria. Ligado, os dois nós se tocam por dentro ({@code getInternalConnections}).
 * Os nós seguem a categoria dos fios presos (um par por categoria, para a rede não ver nós novos a cada leitura).
 */
public class BreakerBlockEntity extends BlockEntity implements WireConnectable {
    private final WireNode[][] nodes = new WireNode[WireType.Category.values().length][2];

    public BreakerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.BREAKER.get(), pos, state);
        for (WireType.Category category : WireType.Category.values()) {
            // sem limite próprio: o do fio desencapado da categoria, como no relé
            double current = switch (category) {
                case LV -> WireType.COPPER.wireCurrent();
                case MV -> WireType.ELECTRUM.wireCurrent();
                default -> WireType.STEEL.wireCurrent();
            };
            for (int index = 0; index < 2; index++) this.nodes[category.ordinal()][index] = new WireNode(category, index, current);
        }
    }

    private BreakerBlock block() {
        return (BreakerBlock) getBlockState().getBlock();
    }

    private Direction facing() {
        return getBlockState().getValue(BreakerBlock.FACING);
    }

    private int rotation() {
        return getBlockState().getValue(BreakerBlock.ROTATION);
    }

    /** {@code allowEnergyToPass}. */
    public boolean passing() {
        return getBlockState().getValue(BreakerBlock.ACTIVE);
    }

    /** {@code getTargetedPoint}: o lado da caixa em que se clicou, desfeito o giro. */
    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        Vec3 local = BreakerGeometry.toLocal(facing(), rotation(), hit);
        return new ConnectionPoint(this.worldPosition, local.x > 0.5 ? 1 : 0);
    }

    /** {@code canConnectCable}: alta tensão só no de redstone; um fio por ponto, e todos da mesma categoria. */
    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        if (type.category() == WireType.Category.HV && !block().redstone()) return false;
        if (!(this.level instanceof ServerLevel server)) return true;
        WireNetwork network = WireNetwork.get(server);
        for (int index = 0; index < 2; index++) {
            for (Connection connection : network.at(new ConnectionPoint(this.worldPosition, index))) {
                if (index == point.index() || connection.type().category() != type.category()) return false;
            }
        }
        return true;
    }

    /** {@code getConnectionOffset}: os contatos do IE, girados como o disjuntor. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        boolean left = here.index() == 0;
        Vec3 local = block().redstone()
                ? new Vec3(left ? 0.125 : 0.875, 0.5, 1.0)
                : new Vec3(left ? 0.25 : 0.75, 0.5, 0.125);
        return BreakerGeometry.toWorld(facing(), rotation(), local);
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return index == 0 || index == 1 ? this.nodes[category().ordinal()][index] : null;
    }

    /** A categoria dos fios presos; sem fio de energia, a baixa. */
    private WireType.Category category() {
        if (this.level instanceof ServerLevel server) {
            for (Connection connection : WireNetwork.get(server).at(this.worldPosition)) {
                if (connection.type().energy()) return connection.type().category();
            }
        }
        return WireType.Category.LV;
    }

    @Override
    public void internalLinks(ConnectionPoint point, BiConsumer<BlockPos, EnergyNode> out) {
        if (passing()) {
            EnergyNode other = wireNode(1 - point.index());
            if (other != null) out.accept(this.worldPosition, other);
        }
    }

    @Override
    public void internalPoints(ConnectionPoint point, Consumer<ConnectionPoint> out) {
        if (passing()) out.accept(new ConnectionPoint(this.worldPosition, 1 - point.index()));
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
