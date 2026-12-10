package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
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

/**
 * Conector, relé ou conector estrutural: um ponto de fio só (o índice 0). Os de energia têm um nó do Craft Energy:
 * o conector liga o bloco em que está preso aos fios; o relé só liga fios entre si.
 */
public class ConnectorBlockEntity extends BlockEntity implements WireConnectable {
    private final ConnectorKind kind;
    private final @Nullable WireNode node;

    public ConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CONNECTOR.get(), pos, state);
        this.kind = ((ConnectorBlock) state.getBlock()).kind();
        this.node = this.kind.energy() ? new WireNode(this.kind.category(), 0, maxCurrent(this.kind)) : null;
    }

    /** O conector deixa passar o {@code connectorRate} do IE; o relé, o que o fio desencapado da categoria leva. */
    private static double maxCurrent(ConnectorKind kind) {
        WireType wire = switch (kind.category()) {
            case LV -> WireType.COPPER;
            case MV -> WireType.ELECTRUM;
            default -> WireType.STEEL;
        };
        return kind.relay() ? wire.wireCurrent() : wire.connectorCurrent();
    }

    public ConnectorKind kind() {
        return this.kind;
    }

    public Direction facing() {
        return getBlockState().getValue(ConnectorBlock.FACING);
    }

    /** O nó que o bloco de apoio vê, pela face presa; relés e estruturais não expõem nada. */
    public @Nullable EnergyNode attachedNode(@Nullable Direction side) {
        return this.kind.relay() || side != facing() ? null : this.node;
    }

    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        return new ConnectionPoint(this.worldPosition, 0);
    }

    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        if (!this.kind.relay() && existing > 0) return false;
        return type.category() == this.kind.category();
    }

    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        return this.kind.connectionOffset(facing(), type);
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return index == 0 ? this.node : null;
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
