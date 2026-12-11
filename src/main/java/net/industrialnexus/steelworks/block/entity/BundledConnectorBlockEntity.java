package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.steelworks.block.BundledConnectorBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.RedstoneBundle;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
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
 * Conector de interface de redstone ({@code ConnectorBundledBlockEntity} do IE): não tem cor nem modo; liga o bloco em
 * que está preso aos 16 canais da rede de uma vez. A cada mudança da rede passa ao bloco o que ela tem (sem o que ele
 * mesmo mandou), e quando a rede soma pergunta ao bloco o que ele manda. Se o bloco marca a ligação suja, a rede se
 * refaz na batida seguinte.
 */
public class BundledConnectorBlockEntity extends BlockEntity implements WireConnectable, RedstoneWires.Connector {
    /** Começa sujo, para entrar na rede na primeira batida ({@code onConnectorLoaded}). */
    private boolean rsDirty = true;
    /** O bloco de apoio da última vez que se olhou: se ele muda, a rede se refaz. */
    private @Nullable BlockState lastAttached;

    public BundledConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CONNECTOR_BUNDLED.get(), pos, state);
    }

    public ConnectionPoint point() {
        return new ConnectionPoint(this.worldPosition, 0);
    }

    public Direction facing() {
        return getBlockState().getValue(BundledConnectorBlock.FACING);
    }

    /** A ligação de 16 canais do bloco de apoio, pelo lado virado para o conector. */
    private @Nullable RedstoneBundle attached() {
        if (this.level == null) return null;
        BlockPos at = this.worldPosition.relative(facing());
        if (!this.level.isLoaded(at)) return null;
        if (this.level.getBlockEntity(at) instanceof RedstoneBundle.Provider provider) return provider.bundle(facing().getOpposite());
        // uma tomada de estrutura (a torre de rádio): a casa não tem entidade, quem responde é o mestre
        net.minecraft.world.level.block.state.BlockState state = this.level.getBlockState(at);
        if (state.getBlock() instanceof net.industrialnexus.steelworks.block.StoneMultiblockBlock block
                && block.master(this.level, at, state) instanceof RedstoneBundle.PartProvider master) {
            return master.bundle(block.local(state), facing().getOpposite());
        }
        return null;
    }

    /** {@code tickServer}: o bloco de apoio pediu, ou algo mudou aqui: a rede inteira é somada de novo. */
    public void serverTick(ServerLevel level) {
        RedstoneBundle bundle = attached();
        boolean bundleDirty = bundle != null && bundle.pollDirty();
        if (bundleDirty || this.rsDirty) {
            this.rsDirty = false;
            RedstoneWires.update(level, point());
        }
    }

    /**
     * Um vizinho mudou. No IE só contava quando o bloco de apoio deixava de ter a ligação de 16 canais (para zerar o que
     * ficou na rede); aqui qualquer troca do bloco de apoio refaz a rede, e um bloco novo já recebe o que ela tem.
     */
    public void neighborChanged() {
        if (this.level == null) return;
        BlockState attached = this.level.getBlockState(this.worldPosition.relative(facing()));
        if (attached != this.lastAttached) {
            this.lastAttached = attached;
            this.rsDirty = true;
        }
    }

    // ── a rede ─────────────────────────────────────────────────────────────────────────

    @Override
    public void onChange(ConnectionPoint point, RedstoneWires.Values values) {
        if (this.level == null || this.level.isClientSide()) return;
        RedstoneBundle bundle = attached();
        if (bundle != null) bundle.onChange(values.excluding(point), facing().getOpposite());
    }

    @Override
    public void updateInput(byte[] signals, ConnectionPoint point) {
        RedstoneBundle bundle = attached();
        if (bundle != null) bundle.updateInput(signals, facing().getOpposite());
    }

    // ── fios ───────────────────────────────────────────────────────────────────────────

    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        return point();
    }

    /** {@code canConnectCable}: só fio de redstone, quantos forem. */
    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        return type.category() == WireType.Category.REDSTONE;
    }

    /** {@code getConnectionOffset}: no meio do bloco, recuado o raio do fio para o lado do apoio. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        Direction side = facing().getOpposite();
        double radius = type.renderDiameter() / 2.0;
        return new Vec3(0.5 - radius * side.getStepX(), 0.5 - radius * side.getStepY(), 0.5 - radius * side.getStepZ());
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return null;
    }

    @Override
    public void wiresChanged() {
        this.rsDirty = true;
    }

    /**
     * Quebrado: o bloco de apoio fica sem nada nos canais ({@code setRemovedIE}) e os fios caem como rolos. Aqui só
     * quando o bloco sai mesmo (não quando o chunk descarrega, que no IE também zerava).
     */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        RedstoneBundle bundle = attached();
        if (bundle != null) bundle.onChange(new byte[RedstoneWires.CHANNELS], facing().getOpposite());
        for (Connection connection : WireNetwork.get(server).removeAll(pos)) {
            Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }

    /** Descarregado com o chunk, a rede do outro lado se refaz sem ele ({@code onConnectorUnloaded}). */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level instanceof ServerLevel server) RedstoneWires.updateLater(server, this.worldPosition);
    }
}
