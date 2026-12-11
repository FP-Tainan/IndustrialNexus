package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * A sirene de alerta ({@code SirenBlockEntity} do IE): um ponto de fio de redstone que ouve um canal. Com sinal no canal,
 * toca o som escolhido a cada 160 tiques e, a cada 80, faz como o sino da vila num raio de 48 blocos: os aldeões
 * correm para casa e os saqueadores brilham por 80 tiques.
 */
public class SirenBlockEntity extends BlockEntity implements WireConnectable, RedstoneWires.Connector, RedstoneWires.Configurable {
    private static final Vec3 CONNECTION_OFFSET = new Vec3(0.5, 0.875, 0.5);
    private static final double RADIUS = 48.0;

    /** {@code SirenSound}: os três sons da tela. */
    public enum Sound {
        SIREN, KLAXON, BUZZER;

        private final SoundEvent event = SoundEvent.createVariableRangeEvent(Steelworks.id(name().toLowerCase(Locale.ROOT)));

        public SoundEvent event() {
            return this.event;
        }

        public Component label() {
            return Component.translatable("gui.industrialnexus.steelworks.siren.sound." + name().toLowerCase(Locale.ROOT));
        }

        /** {@code BY_ORDINAL}: fora da lista, a sirene ({@code OutOfBoundsStrategy.ZERO}). */
        public static Sound byOrdinal(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : SIREN;
        }
    }

    /** {@code onConnectorLoaded}: começa sujo, para ouvir a rede na primeira batida. */
    private boolean rsDirty = true;
    private boolean active;
    private int activeTicks;
    private DyeColor channel = DyeColor.WHITE;
    private Sound sound = Sound.SIREN;

    public SirenBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.SIREN.get(), pos, state);
    }

    public ConnectionPoint point() {
        return new ConnectionPoint(this.worldPosition, 0);
    }

    public boolean active() {
        return this.active;
    }

    public DyeColor channel() {
        return this.channel;
    }

    public Sound sound() {
        return this.sound;
    }

    public void serverTick(ServerLevel level) {
        if (this.rsDirty) RedstoneWires.update(level, point());
        if (this.active) {
            if (this.activeTicks % 160 == 0) level.playSound(null, this.worldPosition, this.sound.event(), SoundSource.BLOCKS, 4.0F, 1.0F);
            if (this.activeTicks % 80 == 0) {
                AABB area = new AABB(this.worldPosition).inflate(RADIUS);
                for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && !entity.isRemoved())) {
                    entity.getBrain().setMemory(MemoryModuleType.HEARD_BELL_TIME, level.getGameTime());
                    if (entity.getType().builtInRegistryHolder().is(EntityTypeTags.RAIDERS)) entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80));
                }
            }
            this.activeTicks++;
        } else if (this.activeTicks > 0) {
            this.activeTicks = 0;
        }
    }

    // ── a rede ─────────────────────────────────────────────────────────────────────────

    /** {@code onChange}: liga com sinal no canal dela. */
    @Override
    public void onChange(ConnectionPoint point, RedstoneWires.Values values) {
        if (!(this.level instanceof ServerLevel server) || !server.isLoaded(this.worldPosition)) return;
        boolean old = this.active;
        this.active = values.get(this.channel.getId()) > 0;
        if (this.active != old) {
            setChanged();
            server.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** {@code updateInput}: a sirene só ouve, não manda nada. */
    @Override
    public void updateInput(byte[] signals, ConnectionPoint point) {
        this.rsDirty = false;
    }

    /**
     * {@code receiveMessageFromClient}: {@code redstoneChannel} e {@code sound}. Como no IE, trocar o canal não refaz a
     * conta: a sirene segue como estava até a rede mudar.
     */
    @Override
    public void configure(String key, int value) {
        switch (key) {
            case "redstoneChannel" -> this.channel = DyeColor.byId(value & 15);
            case "sound" -> this.sound = Sound.byOrdinal(value);
            default -> {
                return;
            }
        }
        if (this.level instanceof ServerLevel server) {
            setChanged();
            server.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** {@code getOverlayText} com a chave de fenda na mão: o canal. */
    public List<Component> overlay() {
        return List.of(Component.translatable("desc.industrialnexus.steelworks.redstone_channel", ChannelColors.name(this.channel)));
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

    /** {@code CONNECTION_OFFSET}: em cima do corpo, do mesmo jeito para qualquer lado. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        return CONNECTION_OFFSET;
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return null;
    }

    @Override
    public void wiresChanged() {
        this.rsDirty = true;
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

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level instanceof ServerLevel server) RedstoneWires.updateLater(server, this.worldPosition);
    }

    // ── salvamento ─────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("redstoneChannel", this.channel.getId());
        out.putInt("sound", this.sound.ordinal());
        out.putBoolean("active", this.active);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.channel = DyeColor.byId(in.getIntOr("redstoneChannel", 0) & 15);
        this.sound = Sound.byOrdinal(in.getIntOr("sound", 0));
        this.active = in.getBooleanOr("active", false);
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
