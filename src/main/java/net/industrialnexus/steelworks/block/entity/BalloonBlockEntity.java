package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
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

/**
 * Balão ({@code BalloonBlockEntity} do IE): duas cores de tinta e o desenho das faixas ({@code style} 0, faixas
 * em pé; 1, deitadas), e um ponto de fio para corda e cabo de aço, como o conector estrutural.
 */
public class BalloonBlockEntity extends BlockEntity implements WireConnectable {
    private int style;
    private @Nullable DyeColor colour0;
    private @Nullable DyeColor colour1;

    public BalloonBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.BALLOON.get(), pos, state);
    }

    public int style() {
        return this.style;
    }

    public @Nullable DyeColor colour(int part) {
        return part == 0 ? this.colour0 : this.colour1;
    }

    /** {@code hammerUseSide}: troca as faixas em pé pelas deitadas. */
    public void toggleStyle() {
        this.style = 1 - this.style;
        sync();
    }

    /**
     * {@code interact}: a parte que a tinta pinta, pelo lado e pelo ponto do clique ({@code hit} dentro do bloco). Nas
     * faixas em pé, o meio de cada face é a parte 0 e as pontas a 1; nas deitadas, nos lados, a faixa de 9 a 12 px.
     */
    public int targetPart(Direction side, Vec3 hit) {
        boolean flat = this.style == 0;
        return switch (side.getAxis()) {
            case Y -> flat && outside(hit.x) && outside(hit.z) ? 1 : 0;
            case Z -> flat ? outside(hit.x) ? 1 : 0 : hit.y > 0.5625 && hit.y < 0.75 ? 1 : 0;
            case X -> flat ? outside(hit.z) ? 1 : 0 : hit.y > 0.5625 && hit.y < 0.75 ? 1 : 0;
        };
    }

    private static boolean outside(double coord) {
        return coord < 0.375 || coord > 0.625;
    }

    /** Pinta a parte; {@code false} se já era dessa cor (o clique passa adiante, como no IE). */
    public boolean dye(int part, DyeColor colour) {
        if (colour(part) == colour) return false;
        if (part == 0) this.colour0 = colour;
        else this.colour1 = colour;
        sync();
        return true;
    }

    /**
     * {@code BalloonCallbacks.getRenderColor}: a cor de cada grupo da malha (o índice de tinta do modelo: 0
     * {@code balloon0_0}, 1 {@code balloon0_1}, 2 {@code balloon1_0}, 3 {@code balloon1_1}). Em pé, o primeiro
     * número escolhe; deitadas, o segundo. Sem tinta, branco.
     */
    public int tint(int index) {
        int group = this.style == 0 ? index >> 1 : index & 1;
        DyeColor colour = colour(group);
        return colour == null ? -1 : 0xFF000000 | net.industrialnexus.steelworks.wire.ChannelColors.diffuse(colour);
    }

    private void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    // ── fios: só os estruturais ──────────────────────────────────────────────────────────────
    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        return new ConnectionPoint(this.worldPosition, 0);
    }

    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        return type.category() == WireType.Category.STRUCTURE;
    }

    /** {@code getConnectionOffset}: embaixo, no meio se o fio desce íngreme; senão, para o lado de onde ele vem. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        BlockPos end = other.pos();
        int dx = end.getX() - this.worldPosition.getX(), dz = end.getZ() - this.worldPosition.getZ(), dy = end.getY() - this.worldPosition.getY();
        if (dy < 0 && Math.sqrt(dx * dx + dz * dz) / Math.abs(dy) < 2.5) return new Vec3(0.5, 0.09375, 0.5);
        return Math.abs(dz) > Math.abs(dx)
                ? new Vec3(0.5, 0.09375, dz > 0 ? 0.78125 : 0.21875)
                : new Vec3(dx > 0 ? 0.78125 : 0.21875, 0.09375, 0.5);
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return null;
    }

    /** Quebrado ou estourado, os fios saem e cada um cai como um rolo no lugar. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        for (Connection connection : WireNetwork.get(server).removeAll(pos)) {
            Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }

    // ── gravação ─────────────────────────────────────────────────────────────────────────────
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("style", this.style);
        output.putInt("colour0", this.colour0 != null ? this.colour0.getId() : -1);
        output.putInt("colour1", this.colour1 != null ? this.colour1.getId() : -1);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int style = this.style;
        DyeColor colour0 = this.colour0, colour1 = this.colour1;
        this.style = input.getIntOr("style", 0);
        this.colour0 = dye(input.getIntOr("colour0", -1));
        this.colour1 = dye(input.getIntOr("colour1", -1));
        // as cores chegaram ao cliente: a malha do bloco é refeita com os tons novos
        if ((style != this.style || colour0 != this.colour0 || colour1 != this.colour1) && this.level != null && this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private static @Nullable DyeColor dye(int id) {
        return id >= 0 && id < DyeColor.values().length ? DyeColor.byId(id) : null;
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
