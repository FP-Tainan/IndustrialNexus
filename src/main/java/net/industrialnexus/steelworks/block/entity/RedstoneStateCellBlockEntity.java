package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Célula de estado de redstone ({@code RedstoneStateCellBlockEntity} do IE): guarda o valor que chega no canal de
 * gravar e o solta no canal de saída até chegar sinal no de apagar. Com os dois canais iguais, cada pulso liga ou desliga.
 * Não lê nem solta redstone no mundo; só a rede de fios.
 */
public class RedstoneStateCellBlockEntity extends RedstoneConnectorBlockEntity {
    private DyeColor setChannel = DyeColor.WHITE;
    private DyeColor resetChannel = DyeColor.WHITE;
    /** No modo de alternar: o pulso atual já virou a célula, e só o próximo vira de novo. */
    private boolean wasToggled;

    public RedstoneStateCellBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.REDSTONE_STATE_CELL.get(), pos, state);
    }

    /** {@code redstoneChannelSet}. */
    public DyeColor setChannel() {
        return this.setChannel;
    }

    /** {@code redstoneChannelReset}. */
    public DyeColor resetChannel() {
        return this.resetChannel;
    }

    /** Guardando um valor, solta 4 grãos de pó vermelho na ponta a cada 32 batidas. */
    @Override
    public void serverTick(ServerLevel level) {
        super.serverTick(level);
        if (this.output > 0 && level.getGameTime() % 32L == ((this.worldPosition.getX() ^ this.worldPosition.getZ()) & 31)) {
            Direction dir = facing();
            Vec3 at = Vec3.atCenterOf(this.worldPosition).add(dir.getStepX() * 0.25, dir.getStepY() * 0.25, dir.getStepZ() * 0.25);
            level.sendParticles(new DustParticleOptions(0xFF0000, 0.5F), at.x, at.y, at.z, 4, 0.05, 0.05, 0.05, 0.0);
        }
    }

    @Override
    public boolean isRSInput() {
        return false;
    }

    @Override
    public boolean isRSOutput() {
        return false;
    }

    @Override
    public boolean canConnectRedstone(Direction side) {
        return false;
    }

    /**
     * {@code onChange}: canais diferentes, o de gravar manda (o valor dele fica) e o de apagar zera; canais iguais, cada
     * subida do sinal liga (com o valor dela) ou desliga.
     */
    @Override
    public void onChange(ConnectionPoint point, RedstoneWires.Values values) {
        if (this.level == null || this.level.isClientSide()) return;
        int setValue = values.get(this.setChannel.getId());
        int resetValue = values.get(this.resetChannel.getId());
        int old = this.output;
        if (this.resetChannel == this.setChannel) {
            if (setValue <= 0) this.wasToggled = false;
            else if (!this.wasToggled) {
                this.output = this.output > 0 ? 0 : setValue;
                this.wasToggled = true;
            }
        } else if (setValue > 0) this.output = setValue;
        else if (resetValue > 0) this.output = 0;
        setChanged();
        if (!isRemoved() && this.output != old) this.rsDirty = true;
    }

    @Override
    public void updateInput(byte[] signals, ConnectionPoint point) {
        signals[channel().getId()] = (byte) this.output;
        this.rsDirty = false;
    }

    /** {@code receiveMessageFromClient}: os canais de gravar, de apagar e de saída. */
    @Override
    public void configure(String key, int value) {
        BlockState state = getBlockState();
        switch (key) {
            case "redstoneChannelSet" -> this.setChannel = DyeColor.byId(value & 15);
            case "redstoneChannelReset" -> this.resetChannel = DyeColor.byId(value & 15);
            case "redstoneChannel" -> state = state.setValue(RedstoneConnectorBlock.CHANNEL, DyeColor.byId(value & 15));
            default -> {
                return;
            }
        }
        applyConfiguration(state);
    }

    @Override
    public List<Component> overlay() {
        return List.of(channelLine("_set", this.setChannel), channelLine("_reset", this.resetChannel), channelLine("_output", channel()));
    }

    /** {@code getConnectionOffset}: na ponta da barra, um quarto para fora do meio. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        Direction side = facing().getOpposite();
        double length = 0.25 - type.renderDiameter() / 2.0;
        return new Vec3(0.5 + side.getStepX() * length, 0.5 + side.getStepY() * length, 0.5 + side.getStepZ() * length);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("redstoneChannelSet", this.setChannel.getId());
        out.putInt("redstoneChannelReset", this.resetChannel.getId());
        out.putBoolean("wasToggled", this.wasToggled);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.setChannel = DyeColor.byId(in.getIntOr("redstoneChannelSet", 0));
        this.resetChannel = DyeColor.byId(in.getIntOr("redstoneChannelReset", 0));
        this.wasToggled = in.getBooleanOr("wasToggled", false);
    }
}
