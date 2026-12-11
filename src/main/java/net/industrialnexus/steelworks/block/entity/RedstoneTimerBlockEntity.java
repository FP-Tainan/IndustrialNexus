package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.text.DecimalFormat;
import java.util.List;

/**
 * Temporizador de redstone ({@code RedstoneTimerBlockEntity} do IE): a cada intervalo manda um pulso de 15 no canal de
 * saída da rede. O pulso dura duas batidas, como no IE: ao recomeçar, a contagem fica em zero e só cai na seguinte. Pode exigir um sinal de controle: sem ele não corre, e a subida dele recomeça a
 * contagem. Fica no modo de entrada do conector (que nunca solta sinal no mundo) e não manda à rede o que lê em volta.
 */
public class RedstoneTimerBlockEntity extends RedstoneConnectorBlockEntity {
    public static final int TIMER_MIN = 8;
    public static final int TIMER_MAX = 200;
    private int timerSetting = 80;
    private int currentTimer;
    private boolean requireControlSignal;
    private boolean hasControlSignal;
    private DyeColor controlChannel = DyeColor.WHITE;

    public RedstoneTimerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.REDSTONE_TIMER.get(), pos, state);
    }

    public int timerSetting() {
        return this.timerSetting;
    }

    public boolean requireControlSignal() {
        return this.requireControlSignal;
    }

    /** {@code redstoneChannelControl}. */
    public DyeColor controlChannel() {
        return this.controlChannel;
    }

    /** {@code tickServer}: com a contagem andando, o pulso cai; no fim do intervalo sobe para 15 (se estiver correndo) e recomeça. */
    @Override
    public void serverTick(ServerLevel level) {
        if (this.currentTimer > 0 && this.output > 0) setOutput(0);
        if (++this.currentTimer >= this.timerSetting) {
            setOutput(isActive() ? 15 : 0);
            resetTimer();
        }
        super.serverTick(level);
    }

    /** {@code onChange}: só lê o canal de controle; a subida dele recomeça a contagem. */
    @Override
    public void onChange(ConnectionPoint point, RedstoneWires.Values values) {
        if (this.level == null || this.level.isClientSide()) return;
        boolean had = this.hasControlSignal;
        this.hasControlSignal = values.get(this.controlChannel.getId()) > 0;
        if (this.hasControlSignal && !had) resetTimer();
    }

    private boolean isActive() {
        return !this.requireControlSignal || this.hasControlSignal;
    }

    private void resetTimer() {
        if (isActive()) this.currentTimer = 0;
    }

    private void setOutput(int value) {
        if (this.output != value) {
            this.output = value;
            this.rsDirty = true;
        }
    }

    /** O {@code ioMode} do conector fica na entrada, sem botão para mudar. */
    @Override
    public boolean isRSInput() {
        return true;
    }

    @Override
    public boolean isRSOutput() {
        return false;
    }

    @Override
    public void updateInput(byte[] signals, ConnectionPoint point) {
        signals[channel().getId()] = (byte) this.output;
        this.rsDirty = false;
    }

    /** {@code receiveMessageFromClient}: intervalo, canal de saída, canal de controle e se o controle é exigido. */
    @Override
    public void configure(String key, int value) {
        BlockState state = getBlockState();
        switch (key) {
            case "timerSetting" -> this.timerSetting = Math.clamp(value, TIMER_MIN, TIMER_MAX);
            case "redstoneChannel" -> state = state.setValue(RedstoneConnectorBlock.CHANNEL, DyeColor.byId(value & 15));
            case "redstoneChannelControl" -> this.controlChannel = DyeColor.byId(value & 15);
            case "requireControlSignal" -> this.requireControlSignal = value != 0;
            default -> {
                return;
            }
        }
        applyConfiguration(state);
    }

    /** {@code updateAfterConfigure}: a contagem recomeça. */
    @Override
    protected void applyConfiguration(BlockState state) {
        resetTimer();
        super.applyConfiguration(state);
    }

    @Override
    public List<Component> overlay() {
        return List.of(timeFormatted(this.timerSetting), channelLine("_output", channel()));
    }

    /** {@code getTimeFormatted}: abaixo de 20 batidas em tiques; daí para cima em segundos, com duas casas. */
    public static Component timeFormatted(int ticks) {
        if (ticks < 20) return Component.translatable("desc.industrialnexus.info.ticks", ticks);
        return Component.translatable("desc.industrialnexus.info.seconds", new DecimalFormat("0.00").format(ticks / 20.0));
    }

    /** {@code getConnectionOffset}: no topo do cristal, que fica na ponta de fora da caixa. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        Direction side = facing().getOpposite();
        double radius = type.renderDiameter() / 2.0;
        return switch (side) {
            case UP -> new Vec3(0.5, 0.375 - radius, 0.1875 - radius);
            case DOWN -> new Vec3(0.5, 0.625 - radius, 0.8125 - radius);
            default -> new Vec3(0.5 - side.getStepX() * (0.125 - radius), 0.1875 - radius, 0.5 - side.getStepZ() * (0.125 - radius));
        };
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("timerSetting", this.timerSetting);
        out.putInt("currentTimer", this.currentTimer);
        out.putBoolean("requireControlSignal", this.requireControlSignal);
        out.putBoolean("hasControlSignal", this.hasControlSignal);
        out.putInt("redstoneChannelControl", this.controlChannel.getId());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.timerSetting = in.getIntOr("timerSetting", 80);
        this.currentTimer = in.getIntOr("currentTimer", 0);
        this.requireControlSignal = in.getBooleanOr("requireControlSignal", false);
        this.hasControlSignal = in.getBooleanOr("hasControlSignal", false);
        this.controlChannel = DyeColor.byId(in.getIntOr("redstoneChannelControl", 0));
    }
}
