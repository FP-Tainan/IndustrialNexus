package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.block.RedstoneProbeBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Conector-sonda de redstone ({@code ConnectorProbeBlockEntity} do IE). A cada 8 batidas lê o sinal de comparador do
 * bloco em que está presa (ou, atrás de um bloco sólido, do seguinte, ou de uma moldura com item) e, se passar do
 * limiar, o manda à rede no canal de envio. Ao mesmo tempo solta no mundo o que a rede tem no canal de recepção.
 */
public class RedstoneProbeBlockEntity extends RedstoneConnectorBlockEntity {
    /** {@code outputThreshold}: abaixo dele a sonda manda zero. */
    private int outputThreshold;
    private int lastOutput;

    public RedstoneProbeBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CONNECTOR_PROBE.get(), pos, state);
    }

    /** {@code redstoneChannelSending}. */
    public DyeColor sending() {
        return getBlockState().getValue(RedstoneProbeBlock.SENDING);
    }

    public int outputThreshold() {
        return this.outputThreshold;
    }

    /** O que a sonda manda à rede agora ({@code lastOutput}). */
    public int sent() {
        return this.lastOutput;
    }

    @Override
    public void serverTick(ServerLevel level) {
        super.serverTick(level);
        if (level.getGameTime() % 8L == ((this.worldPosition.getX() ^ this.worldPosition.getZ()) & 7)) {
            int out = comparatorSignal();
            out = out >= this.outputThreshold ? out : 0;
            if (out != this.lastOutput) {
                this.lastOutput = out;
                this.rsDirty = true;
            }
        }
    }

    @Override
    public boolean isRSInput() {
        return true;
    }

    @Override
    public boolean isRSOutput() {
        return true;
    }

    /** {@code getComparatorSignal}. */
    private int comparatorSignal() {
        if (this.level == null) return 0;
        Direction facing = facing();
        BlockPos pos = this.worldPosition.relative(facing);
        BlockState state = this.level.getBlockState(pos);
        if (state.hasAnalogOutputSignal()) return state.getAnalogOutputSignal(this.level, pos, facing.getOpposite());
        if (state.isRedstoneConductor(this.level, pos)) {
            pos = pos.relative(facing);
            state = this.level.getBlockState(pos);
            if (state.hasAnalogOutputSignal()) return state.getAnalogOutputSignal(this.level, pos, facing.getOpposite());
            if (state.isAir()) {
                ItemFrame frame = findItemFrame(facing, pos);
                if (frame != null) return frame.getAnalogOutput();
            }
        }
        return 0;
    }

    /** A moldura virada para a mesma frente, se for uma só. */
    private @Nullable ItemFrame findItemFrame(Direction facing, BlockPos pos) {
        List<ItemFrame> frames = this.level.getEntitiesOfClass(ItemFrame.class, new AABB(pos), frame -> frame.getDirection() == facing);
        return frames.size() == 1 ? frames.getFirst() : null;
    }

    @Override
    public void updateInput(byte[] signals, ConnectionPoint point) {
        signals[sending().getId()] = (byte) this.lastOutput;
        this.rsDirty = false;
    }

    /** Além do canal de recepção, o de envio ({@code redstoneChannelSending}) e o limiar ({@code outputThreshold}). */
    @Override
    public void configure(String key, int value) {
        BlockState state = getBlockState();
        switch (key) {
            case "redstoneChannel" -> state = state.setValue(RedstoneProbeBlock.CHANNEL, DyeColor.byId(value & 15));
            case "redstoneChannelSending" -> state = state.setValue(RedstoneProbeBlock.SENDING, DyeColor.byId(value & 15));
            case "outputThreshold" -> this.outputThreshold = Math.clamp(value, 0, 15);
            default -> {
                return;
            }
        }
        applyConfiguration(state);
    }

    @Override
    public List<Component> overlay() {
        return List.of(channelLine("_receiving", channel()), channelLine("_sending", sending()));
    }

    /** {@code getConnectionOffset}: na ponta da barra, do lado de fora. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        Direction side = facing().getOpposite();
        double length = 0.375 - type.renderDiameter() / 2.0;
        return new Vec3(0.5 + side.getStepX() * length, 0.5 + side.getStepY() * length, 0.5 + side.getStepZ() * length);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("outputThreshold", this.outputThreshold);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.outputThreshold = in.getIntOr("outputThreshold", 0);
    }
}
