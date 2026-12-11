package net.industrialnexus.steelworks.block.entity;

import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.steelworks.block.FeedthroughBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.Feedthroughs;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireNode;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Uma das três casas do isolador de passagem ({@code FeedthroughBlockEntity} do IE): {@code offset} −1 e 1 são os
 * conectores, 0 é o mestre, no lugar do bloco do meio. Os fios prendem no mestre: o ponto 0 é o do lado +1 (na direção de
 * {@code facing}), o ponto 1 o do lado −1. Por dentro os dois pontos se tocam, para a energia e para a redstone.
 */
public class FeedthroughBlockEntity extends BlockEntity implements WireConnectable {
    private WireType reference = WireType.COPPER;
    private BlockState middle = Blocks.DIRT.defaultBlockState();
    private int offset;
    /** {@code currentlyDisassembling}: a casa está saindo porque outra do mesmo isolador saiu. */
    private boolean disassembling;
    private final WireNode[] nodes = new WireNode[2];

    public FeedthroughBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FEEDTHROUGH.get(), pos, state);
    }

    /** Os dados da casa, postos pela montagem ({@code FeedthroughMultiblock.setBlock}). */
    public void setup(WireType wire, BlockState middle, int offset) {
        this.reference = wire;
        this.middle = middle;
        this.offset = offset;
        this.nodes[0] = this.nodes[1] = null;
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public WireType reference() {
        return this.reference;
    }

    public BlockState middle() {
        return this.middle;
    }

    public int offset() {
        return this.offset;
    }

    public Direction facing() {
        return getBlockState().getValue(FeedthroughBlock.FACING);
    }

    /** O mestre, no lugar do bloco do meio ({@code getConnectionMaster}). */
    public BlockPos master() {
        return this.worldPosition.relative(facing(), -this.offset);
    }

    /** O conector que esta casa era (e volta a ser), preso para o lado do bloco do meio. */
    public BlockState connectorState() {
        return Feedthroughs.connector(this.reference, this.offset < 0 ? facing() : facing().getOpposite());
    }

    public ConnectionPoint positivePoint() {
        return new ConnectionPoint(this.worldPosition, indexForOffset(1));
    }

    public ConnectionPoint negativePoint() {
        return new ConnectionPoint(this.worldPosition, indexForOffset(-1));
    }

    /** {@code getIndexForOffset}: o lado +1 é o ponto 0, o −1 é o 1. */
    public static int indexForOffset(int offset) {
        return offset == -1 ? 1 : offset == 1 ? 0 : -1;
    }

    // ── fios ─────────────────────────────────────────────────────────────────────────────

    /** {@code getTargetedPoint}: o rolo no conector de cada lado; no bloco do meio, nada. */
    @Override
    public @Nullable ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        BlockPos step = pos.subtract(this.worldPosition);
        if (step.equals(facing().getUnitVec3i())) return positivePoint();
        if (step.equals(facing().getOpposite().getUnitVec3i())) return negativePoint();
        return null;
    }

    /** {@code canConnectCable}: fio da mesma categoria do conector, e um só por ponto. */
    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        return type.category() == this.reference.category() && existing == 0;
    }

    /** {@code getConnectionOffset}: na casa do conector, a {@code connOffset} da face do bloco do meio. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        double length = 0.5 + Feedthroughs.connOffset(this.reference);
        int factor = here.equals(positivePoint()) ? 1 : -1;
        Direction facing = facing();
        return new Vec3(0.5 + length * facing.getStepX() * factor, 0.5 + length * facing.getStepY() * factor,
                0.5 + length * facing.getStepZ() * factor);
    }

    /** O nó de cada ponto, para os fios de energia; o limite é o do fio desencapado da categoria, como no relé. */
    @Override
    public @Nullable EnergyNode wireNode(int index) {
        if (!this.reference.energy() || index < 0 || index > 1) return null;
        if (this.nodes[index] == null) {
            WireType bare = switch (this.reference.category()) {
                case MV -> WireType.ELECTRUM;
                case HV -> WireType.STEEL;
                default -> WireType.COPPER;
            };
            this.nodes[index] = new WireNode(this.reference.category(), index, bare.wireCurrent());
        }
        return this.nodes[index];
    }

    /** {@code getIgnored}: as casas dos dois conectores. */
    @Override
    public Set<BlockPos> wireIgnored(ConnectionPoint point) {
        return Set.of(this.worldPosition.relative(facing()), this.worldPosition.relative(facing().getOpposite()));
    }

    /** {@code getInternalConnections}: os dois pontos ligados por dentro. */
    @Override
    public void internalLinks(ConnectionPoint point, BiConsumer<BlockPos, EnergyNode> out) {
        EnergyNode other = wireNode(1 - point.index());
        if (other != null) out.accept(this.worldPosition, other);
    }

    @Override
    public void internalPoints(ConnectionPoint point, Consumer<ConnectionPoint> out) {
        out.accept(new ConnectionPoint(this.worldPosition, 1 - point.index()));
    }

    @Override
    public void wiresChanged() {
        if (this.reference == WireType.REDSTONE && this.level instanceof ServerLevel server) {
            RedstoneWires.updateLater(server, this.worldPosition);
        }
    }

    // ── desmontar ────────────────────────────────────────────────────────────────────────

    /**
     * {@code FeedthroughBlock.onRemove}: saindo uma casa, as outras voltam a ser o que eram. O bloco do meio volta; cada
     * conector volta preso a ele, com os fios do seu lado. Os fios que sobram no mestre (os do lado da casa que saiu)
     * caem como rolos, como os de um conector quebrado.
     */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        WireNetwork network = WireNetwork.get(server);
        if (!this.disassembling) {
            Direction facing = facing();
            BlockPos center = pos.relative(facing, -this.offset);
            for (int other : new int[]{-1, 1, 0}) {
                if (other == this.offset) continue;
                BlockPos at = center.relative(facing, other);
                if (server.getBlockEntity(at) instanceof FeedthroughBlockEntity part) part.disassembling = true;
                if (other == 0) {
                    server.setBlockAndUpdate(at, this.middle);
                } else {
                    ConnectionPoint onFeedthrough = new ConnectionPoint(center, indexForOffset(other));
                    List<Connection> removed = network.at(onFeedthrough);
                    server.setBlockAndUpdate(at, Feedthroughs.connector(this.reference, other < 0 ? facing : facing.getOpposite()));
                    Feedthroughs.move(server, network, removed, onFeedthrough, new ConnectionPoint(at, 0));
                }
            }
        }
        if (this.offset == 0) {
            for (Connection connection : network.removeAll(pos)) Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }

    // ── guardar ──────────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("wire", WireType.CODEC, this.reference);
        output.putInt("offset", this.offset);
        output.store("middle", BlockState.CODEC, this.middle);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.reference = input.read("wire", WireType.CODEC).orElse(WireType.COPPER);
        this.offset = input.getIntOr("offset", 0);
        this.middle = input.read("middle", BlockState.CODEC).orElse(Blocks.DIRT.defaultBlockState());
        this.nodes[0] = this.nodes[1] = null;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
