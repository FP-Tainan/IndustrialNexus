package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Conector de fio de redstone ({@code ConnectorRedstoneBlockEntity} do IE). Na entrada, manda à rede, no seu canal, o
 * maior sinal de redstone em volta; na saída, solta o que a rede tem no canal: forte no bloco em que está preso, fraco
 * para os outros lados, menos para a frente. Aceita quantos fios de redstone quiser, num ponto só.
 */
public class RedstoneConnectorBlockEntity extends BlockEntity implements WireConnectable, RedstoneWires.Connector, RedstoneWires.Configurable {
    /** {@code rsDirty}: começa sujo, para entrar na rede na primeira batida ({@code onConnectorLoaded}). */
    protected boolean rsDirty = true;
    /** O que a rede tem no canal ({@code output}). */
    protected int output;
    private int lastInput = -1;

    public RedstoneConnectorBlockEntity(BlockPos pos, BlockState state) {
        this(SWBlockEntities.CONNECTOR_REDSTONE.get(), pos, state);
    }

    protected RedstoneConnectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ConnectionPoint point() {
        return new ConnectionPoint(this.worldPosition, 0);
    }

    public Direction facing() {
        return getBlockState().getValue(RedstoneConnectorBlock.FACING);
    }

    /** {@code redstoneChannel}: na sonda, o canal que ela recebe. */
    public DyeColor channel() {
        return getBlockState().getValue(RedstoneConnectorBlock.CHANNEL);
    }

    public boolean isRSInput() {
        return !getBlockState().getValue(RedstoneConnectorBlock.OUTPUT);
    }

    public boolean isRSOutput() {
        return getBlockState().getValue(RedstoneConnectorBlock.OUTPUT);
    }

    public int output() {
        return this.output;
    }

    /** {@code tickServer}: se algo mudou, a rede inteira é somada de novo. */
    public void serverTick(ServerLevel level) {
        if (this.rsDirty) RedstoneWires.update(level, point());
    }

    // ── sinais para o mundo ─────────────────────────────────────────────────────────────

    /** {@code getStrongRSOutput}: forte só no bloco em que está preso. */
    public int strongOutput(Direction side) {
        return side == facing().getOpposite() ? weakOutput(side) : 0;
    }

    /** {@code getWeakRSOutput}: na saída, o valor do canal para todo lado menos a frente. */
    public int weakOutput(Direction side) {
        return isRSOutput() && side != facing() ? this.output : 0;
    }

    /** {@code canConnectRedstone}: o pó de redstone liga de todo lado menos pelo bloco de apoio. */
    public boolean canConnectRedstone(Direction side) {
        return side != facing().getOpposite();
    }

    // ── a rede ─────────────────────────────────────────────────────────────────────────

    @Override
    public void onChange(ConnectionPoint point, RedstoneWires.Values values) {
        if (this.level == null || this.level.isClientSide()) return;
        this.output = values.get(channel().getId());
        if (!isRemoved() && isRSOutput()) {
            setChanged();
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
            this.level.updateNeighborsAt(this.worldPosition, state.getBlock(), null);
            BlockPos attached = this.worldPosition.relative(facing());
            this.level.updateNeighborsAt(attached, this.level.getBlockState(attached).getBlock(), null);
        }
    }

    @Override
    public void updateInput(byte[] signals, ConnectionPoint point) {
        if (isRSInput()) signals[channel().getId()] = (byte) maxInput();
        this.rsDirty = false;
    }

    /** {@code onNeighborBlockChange}: na entrada, se o maior sinal em volta mudou, a rede se refaz. */
    public void neighborChanged() {
        int input = maxInput();
        if (isRSInput() && input != this.lastInput) this.rsDirty = true;
        this.lastInput = input;
    }

    /** {@code getMaxRSInput}. */
    protected int maxInput() {
        int max = 0;
        for (Direction side : Direction.values()) max = Math.max(max, input(side));
        return max;
    }

    /** {@code getRSInput}: o sinal que vem de {@code side}; do pó de redstone ao lado, a força dele. */
    private int input(Direction side) {
        if (this.level == null || !acceptSignalFrom(side)) return 0;
        BlockPos neighbour = this.worldPosition.relative(side);
        int strength = this.level.getSignal(neighbour, side);
        if (strength == 0 && canConnectRedstone(side)) {
            BlockState state = this.level.getBlockState(neighbour);
            if (state.is(Blocks.REDSTONE_WIRE)) strength = state.getValue(RedstoneWireBlock.POWER);
        }
        return strength;
    }

    /** {@code acceptSignalFrom}: um conector vizinho da mesma rede e no mesmo canal não conta (senão um prende o outro). */
    protected boolean acceptSignalFrom(Direction side) {
        BlockPos offset = this.worldPosition.relative(side);
        if (!(this.level instanceof ServerLevel server) || !(server.getBlockEntity(offset) instanceof RedstoneConnectorBlockEntity other)) return true;
        if (!RedstoneWires.network(server, point()).contains(new ConnectionPoint(offset, 0))) return true;
        return other.channel() != channel();
    }

    // ── configuração (a tela da chave de fenda) ─────────────────────────────────────────────

    /** {@code receiveMessageFromClient}: {@code ioMode} (0 entrada, 1 saída) e {@code redstoneChannel}. */
    @Override
    public void configure(String key, int value) {
        BlockState state = getBlockState();
        switch (key) {
            case "ioMode" -> state = state.trySetValue(RedstoneConnectorBlock.OUTPUT, value == 1);
            case "redstoneChannel" -> state = state.setValue(RedstoneConnectorBlock.CHANNEL, DyeColor.byId(value & 15));
            default -> {
                return;
            }
        }
        applyConfiguration(state);
    }

    /** {@code updateAfterConfigure}: o novo estado, a rede somada de novo e os vizinhos avisados. */
    protected void applyConfiguration(BlockState state) {
        if (!(this.level instanceof ServerLevel server)) return;
        if (state != getBlockState()) server.setBlock(this.worldPosition, state, Block.UPDATE_ALL);
        setChanged();
        RedstoneWires.update(server, point());
        server.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        server.updateNeighborsAt(this.worldPosition, getBlockState().getBlock(), null);
    }

    /** {@code getOverlayText} com a chave de fenda na mão: o canal e o modo. */
    public List<Component> overlay() {
        return List.of(channelLine("", channel()), Component.translatable("gui.industrialnexus.steelworks.io." + (isRSOutput() ? "output" : "input")));
    }

    protected static Component channelLine(String subtype, DyeColor channel) {
        return Component.empty().append(Component.translatable("gui.industrialnexus.steelworks.redstone_color" + subtype))
                .append(Component.literal(" ")).append(ChannelColors.name(channel));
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

    /** Quebrado, os fios saem e cada um cai como um rolo no lugar ({@code removeAndDropConnection}). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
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

    // ── salvamento ─────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("output", this.output);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.output = in.getIntOr("output", 0);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
