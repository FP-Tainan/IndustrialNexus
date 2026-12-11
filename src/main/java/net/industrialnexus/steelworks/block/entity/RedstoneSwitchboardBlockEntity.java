package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.steelworks.block.RedstoneSwitchboardBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Quadro de interruptores de redstone ({@code RedstoneSwitchboardBlockEntity} do IE): dois pontos de fio, o da esquerda
 * (índice 1, a entrada) e o da direita (índice 0, a saída), cada um na sua rede. Cada ligação leva um canal da rede da
 * entrada a um canal da rede da saída, direto ou invertido (15 menos o valor). Um canal de entrada vai a uma saída só, e
 * uma saída recebe de uma entrada só.
 */
public class RedstoneSwitchboardBlockEntity extends BlockEntity implements WireConnectable, RedstoneWires.Connector, RedstoneWires.Configurable {
    /** {@code RIGHT_INDEX}: o ponto da saída. */
    public static final int RIGHT = 0;
    /** {@code LEFT_INDEX}: o ponto da entrada. */
    public static final int LEFT = 1;

    /** {@code SwitchboardSetting}: de que canal, invertido ou não, para que canal. */
    public record Setting(DyeColor input, boolean invert, DyeColor output) {
        public static final Codec<Setting> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("input").forGetter(setting -> setting.input().getId()),
                Codec.BOOL.fieldOf("invert").forGetter(Setting::invert),
                Codec.INT.fieldOf("output").forGetter(setting -> setting.output().getId())
        ).apply(instance, (input, invert, output) -> new Setting(DyeColor.byId(input & 15), invert, DyeColor.byId(output & 15))));

        /** {@code getOutput}. */
        public byte apply(byte in) {
            return this.invert ? (byte) (15 - in) : in;
        }

        /** Numa chave só do pacote da tela: entrada nos 4 bits de baixo, a inversão no 5º, a saída nos de cima. */
        public int encode() {
            return this.input.getId() | (this.invert ? 16 : 0) | this.output.getId() << 5;
        }

        public static Setting decode(int value) {
            return new Setting(DyeColor.byId(value & 15), (value & 16) != 0, DyeColor.byId(value >> 5 & 15));
        }
    }

    private final List<Setting> settings = new ArrayList<>();
    /** O que a rede da entrada somou da última vez, para refazer a saída quando as ligações mudam. */
    private final byte[] inputs = new byte[RedstoneWires.CHANNELS];
    private final byte[] output = new byte[RedstoneWires.CHANNELS];
    /** {@code rsDirty}: a rede da saída tem de ser somada de novo. Começa sujo para entrar nas redes. */
    private boolean rsDirty = true;
    private boolean inputDirty = true;

    public RedstoneSwitchboardBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.REDSTONE_SWITCHBOARD.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(RedstoneSwitchboardBlock.FACING);
    }

    public ConnectionPoint point(int index) {
        return new ConnectionPoint(this.worldPosition, index);
    }

    public List<Setting> settings() {
        return Collections.unmodifiableList(this.settings);
    }

    /** O que o quadro manda agora no canal {@code channel} da rede da saída. */
    public int output(DyeColor channel) {
        return this.output[channel.getId()];
    }

    /** {@code addSetting}: tira as ligações da mesma entrada ou da mesma saída e põe a nova. */
    public void addSetting(Setting setting) {
        this.settings.removeIf(old -> old.input() == setting.input() || old.output() == setting.output());
        this.settings.add(setting);
        settingsChanged();
    }

    /** {@code removeSetting}: tira a ligação que chega na saída {@code output}. */
    public void removeSetting(DyeColor output) {
        this.settings.removeIf(old -> old.output() == output);
        settingsChanged();
    }

    private void settingsChanged() {
        recompute();
        this.rsDirty = true;
        setChanged();
        if (this.level != null && !this.level.isClientSide()) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    /**
     * A saída de cada ligação a partir da última entrada. Diferença do IE: lá a saída só se refaz quando a rede da entrada
     * muda, e uma ligação tirada deixava o último valor preso no canal de saída; aqui ela é refeita do zero.
     */
    private boolean recompute() {
        byte[] old = this.output.clone();
        Arrays.fill(this.output, (byte) 0);
        for (Setting setting : this.settings) this.output[setting.output().getId()] = setting.apply(this.inputs[setting.input().getId()]);
        return !Arrays.equals(old, this.output);
    }

    /** {@code tickServer}: soma de novo as redes que mudaram. */
    public void serverTick(ServerLevel level) {
        if (this.inputDirty) RedstoneWires.update(level, point(LEFT));
        if (this.rsDirty) RedstoneWires.update(level, point(RIGHT));
    }

    /** {@code onChange}: na rede da entrada, guarda os canais e refaz a saída. */
    @Override
    public void onChange(ConnectionPoint point, RedstoneWires.Values values) {
        if (point.index() != LEFT || this.level == null || this.level.isClientSide()) return;
        for (int channel = 0; channel < RedstoneWires.CHANNELS; channel++) this.inputs[channel] = (byte) values.get(channel);
        if (recompute()) this.rsDirty = true;
    }

    /** {@code updateInput}: só o ponto da saída manda à rede. */
    @Override
    public void updateInput(byte[] signals, ConnectionPoint point) {
        if (point.index() == RIGHT) {
            for (int channel = 0; channel < RedstoneWires.CHANNELS; channel++) signals[channel] = (byte) Math.max(signals[channel], this.output[channel]);
            this.rsDirty = false;
        } else this.inputDirty = false;
    }

    /** {@code receiveMessageFromClient}: {@code addSetting} (a ligação codificada) ou {@code removeSetting} (a saída). */
    @Override
    public void configure(String key, int value) {
        switch (key) {
            case "addSetting" -> addSetting(Setting.decode(value));
            case "removeSetting" -> removeSetting(DyeColor.byId(value & 15));
            default -> {
            }
        }
    }

    /**
     * A posição do clique ao longo da frente, de 0 a 1 ({@code hitPos}): menos de meio é a esquerda nos quadros virados
     * para leste ou sul.
     */
    private boolean leftHalf(Vec3 hit) {
        Direction facing = facing();
        double along = facing.getAxis() == Direction.Axis.X ? hit.z : 1.0 - hit.x;
        return along < 0.5 == (facing.getAxisDirection() == Direction.AxisDirection.POSITIVE);
    }

    /** {@code getOverlayText} com a chave de fenda: em cima do quadro, qual lado é a entrada e qual a saída. */
    public List<Component> overlay(Vec3 hit) {
        if (hit.y <= 0.75) return List.of();
        return List.of(Component.translatable("gui.industrialnexus.steelworks.io." + (leftHalf(hit) ? "input" : "output")));
    }

    // ── fios ───────────────────────────────────────────────────────────────────────────

    /** {@code getTargetedPoint}: o lado ainda sem fio, se só um estiver vazio; senão, o lado clicado. */
    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        if (this.level instanceof ServerLevel server) {
            WireNetwork network = WireNetwork.get(server);
            boolean leftEmpty = network.at(point(LEFT)).isEmpty();
            boolean rightEmpty = network.at(point(RIGHT)).isEmpty();
            if (leftEmpty && !rightEmpty) return point(LEFT);
            if (!leftEmpty && rightEmpty) return point(RIGHT);
        }
        return point(leftHalf(hit) ? LEFT : RIGHT);
    }

    /** {@code canConnectCable}: só fio de redstone, quantos forem. */
    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        return type.category() == WireType.Category.REDSTONE;
    }

    /** {@code getConnectionOffset}: os dois bornes em cima do quadro, recuados o raio do fio. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        boolean right = here.index() == RIGHT;
        double radius = type.renderDiameter() / 2.0;
        double near = 0.3125 + radius, far = 0.6875 - radius, y = 0.875 - radius;
        return switch (facing()) {
            case NORTH -> new Vec3(right ? far : near, y, 0.1875);
            case SOUTH -> new Vec3(right ? near : far, y, 0.8125);
            case WEST -> new Vec3(0.1875, y, right ? near : far);
            case EAST -> new Vec3(0.8125, y, right ? far : near);
            default -> new Vec3(0.5, 0.5, 0.5);
        };
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return null;
    }

    @Override
    public void wiresChanged() {
        this.rsDirty = true;
        this.inputDirty = true;
    }

    /** Quebrado, os fios saem e cada um cai como um rolo no lugar. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        for (Connection connection : WireNetwork.get(server).removeAll(pos)) {
            Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }

    /** Descarregado com o chunk, as redes dos dois lados se refazem sem ele. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level instanceof ServerLevel server) RedstoneWires.updateLater(server, this.worldPosition);
    }

    // ── salvamento ─────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("settings", Setting.CODEC.listOf(), List.copyOf(this.settings));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.settings.clear();
        in.read("settings", Setting.CODEC.listOf()).ifPresent(this.settings::addAll);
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
