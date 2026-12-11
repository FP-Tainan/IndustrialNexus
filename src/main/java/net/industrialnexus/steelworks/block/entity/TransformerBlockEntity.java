package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyBuffer;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.energy.fabric.EnergyNetworkManager;
import net.industrialnexus.energy.grid.EnergyNetwork;
import net.industrialnexus.energy.grid.GridVertex;
import net.industrialnexus.steelworks.block.TransformerBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WirePointNode;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Transformador ({@code AbstractTransformerBlockEntity} / {@code TransformerBlockEntity} do IE), no bloco de baixo.
 * Dois pontos de fio no topo: o 0 ("direita") e o 1 ("esquerda"), um fio em cada. Um lado leva o fio da tensão maior
 * (MT; AT no de alta tensão) e o outro o de uma menor (BT; BT ou MT no de alta tensão).
 *
 * <p>No IE a energia passa nos dois sentidos, limitada ao menor {@code transferRate} dos dois fios. No Craft Energy
 * cada lado é de uma rede, e as redes têm tensões diferentes: o transformador guarda a potência de um tique, como o
 * {@code BufferedTransformer}, entrando por um lado e saindo pelo outro. O sentido se escolhe sozinho: entra pelo lado
 * cuja rede tem gerador (ou, na falta, bateria com carga ou outro transformador); empate mantém o que estava.
 *
 * <p>Na rede, o nó do ponto 0 fica na casa do bloco de baixo e o do ponto 1 na casa do meio, ambos pela face de cima
 * (que dá para o próprio transformador): assim a rede os acha sem que se liguem a nada pelas faces.
 */
public class TransformerBlockEntity extends BlockEntity implements WireConnectable {
    /** De quantos em quantos tiques o sentido é revisto. */
    private static final int REVIEW_INTERVAL = 20;

    private final boolean hv;
    private final Side[] sides = {new Side(0), new Side(1)};
    private final @Nullable WireType[] types = new WireType[2];
    private boolean typesKnown;
    /** O ponto por onde a energia entra; -1 enquanto não houver os dois fios. */
    private int from = -1;
    private long buffer;
    private int reviewIn;

    public TransformerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.TRANSFORMER.get(), pos, state);
        this.hv = state.getBlock() instanceof TransformerBlock transformer && transformer.hv();
    }

    /** Pendurado num poste ({@code PostTransformerBlockEntity}): um bloco só, com os isoladores em outro lugar. */
    public boolean post() {
        return getBlockState().getBlock() instanceof net.industrialnexus.steelworks.block.PostTransformerBlock;
    }

    /** Altura do isolador baixo, acima do topo ({@code getLowerOffset}). */
    public static double lowerOffset(boolean hv) {
        return hv ? 0.5625 : 0.5;
    }

    /** Altura do isolador alto ({@code getHigherOffset}). */
    public static double higherOffset(boolean hv) {
        return hv ? 0.75 : 0.5625;
    }

    private WireType.Category higher() {
        return this.hv ? WireType.Category.HV : WireType.Category.MV;
    }

    private boolean acceptableLower(WireType.Category category) {
        return category == WireType.Category.LV || this.hv && category == WireType.Category.MV;
    }

    public Direction facing() {
        return getBlockState().getValue(TransformerBlock.FACING);
    }

    /** O fio preso no ponto, ou {@code null}. */
    public @Nullable WireType typeAt(int index) {
        if (!this.typesKnown && this.level instanceof ServerLevel server) {
            WireNetwork network = WireNetwork.get(server);
            for (int i = 0; i < 2; i++) {
                this.types[i] = null;
                for (Connection connection : network.at(new ConnectionPoint(this.worldPosition, i))) this.types[i] = connection.type();
            }
            this.typesKnown = true;
        }
        return this.types[index];
    }

    /** Potência máxima por tique em CW: o menor {@code transferRate} dos dois fios (sem os dois, nada passa). */
    public long maxPower() {
        WireType right = typeAt(0), left = typeAt(1);
        return right == null || left == null ? 0 : Math.min(right.transferRate(), left.transferRate()) * 100L;
    }

    /** O ponto por onde a energia entra agora, ou -1. */
    public int inputPoint() {
        return this.from;
    }

    public long bufferedPower() {
        return this.buffer;
    }

    // ── fios ──────────────────────────────────────────────────────────────────────────────────
    /** {@code canAttach}: um fio por ponto; com o outro lado ocupado, este tem de ser o "oposto". */
    private boolean canAttach(WireType toAttach, @Nullable WireType other) {
        WireType.Category category = toAttach.category();
        if (other == null) return category == higher() || acceptableLower(category);
        boolean isHigher = category == higher();
        boolean isOtherHigher = other.category() == higher();
        if (isHigher == isOtherHigher) return false;
        return isHigher || acceptableLower(category);
    }

    @Override
    public @Nullable ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        // no poste: a metade de cima do bloco é o isolador alto, a de baixo o baixo ({@code getTargetedPoint})
        if (post()) return new ConnectionPoint(this.worldPosition, hit.y >= 0.5 ? 0 : 1);
        if (pos.getY() - this.worldPosition.getY() != 2) return null;
        ConnectionPoint left = new ConnectionPoint(this.worldPosition, 1);
        ConnectionPoint right = new ConnectionPoint(this.worldPosition, 0);
        if (this.level instanceof ServerLevel server) {
            WireNetwork network = WireNetwork.get(server);
            boolean leftEmpty = network.at(left).isEmpty(), rightEmpty = network.at(right).isEmpty();
            if (leftEmpty && !rightEmpty) return left;
            if (!leftEmpty && rightEmpty) return right;
        }
        Direction facing = facing();
        double hitPos = facing.getAxis() == Direction.Axis.X ? hit.z : 1.0 - hit.x;
        return hitPos < 0.5 == (facing.getAxisDirection() == Direction.AxisDirection.POSITIVE) ? left : right;
    }

    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        if (existing > 0 || point.index() > 1) return false;
        // no cliente não se sabe o outro lado; o servidor decide
        if (!(this.level instanceof ServerLevel)) return canAttach(type, null);
        return canAttach(type, typeAt(1 - point.index()));
    }

    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        boolean right = here.index() == 0;
        if (post()) return postOffset(facing(), right);
        double conRadius = type.renderDiameter() / 2.0;
        double offset = type.category() == higher() ? higherOffset(this.hv) : lowerOffset(this.hv);
        double y = 2.0 + offset - conRadius;
        return switch (facing()) {
            case NORTH -> new Vec3(right ? 0.8125 : 0.1875, y, 0.5);
            case SOUTH -> new Vec3(right ? 0.1875 : 0.8125, y, 0.5);
            case WEST -> new Vec3(0.5, y, right ? 0.1875 : 0.8125);
            case EAST -> new Vec3(0.5, y, right ? 0.8125 : 0.1875);
            default -> new Vec3(0.5, 0.5, 0.5);
        };
    }

    /** {@code PostTransformerBlockEntity.getConnectionOffset}: o isolador alto (0) e o baixo (1), conforme o lado do poste. */
    public static Vec3 postOffset(Direction facing, boolean right) {
        double dx = facing == Direction.EAST ? 1 : facing == Direction.WEST ? -1 : 0;
        double dz = facing == Direction.SOUTH ? 1 : facing == Direction.NORTH ? -1 : 0;
        return right ? new Vec3(0.5 + 0.4375 * dx, 1.4375, 0.5 + 0.4375 * dz) : new Vec3(0.5 - 0.0625 * dx, 0.25, 0.5 - 0.0625 * dz);
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return index == 0 || index == 1 ? this.sides[index].exposed() : null;
    }

    /** O nó do lado {@code index} pela face de cima da casa {@code part} (0 ou 1), ou {@code null}. */
    public @Nullable EnergyNode nodeAtPart(int part, @Nullable Direction side) {
        return side == Direction.UP && part < 2 && !post() ? this.sides[part].exposed() : null;
    }

    @Override
    public BlockPos wireNodePos(ConnectionPoint point) {
        if (post()) return this.worldPosition;
        return this.worldPosition.above(point.index());
    }

    @Override
    public Set<BlockPos> wireIgnored(ConnectionPoint point) {
        if (post()) return Set.of(this.worldPosition);
        return Set.of(this.worldPosition, this.worldPosition.above(), this.worldPosition.above(2));
    }

    /** {@code updateMirrorState}: espelhado se o fio alto está à direita ou o baixo à esquerda. */
    @Override
    public void wiresChanged() {
        this.typesKnown = false;
        this.reviewIn = 0;
        // o do poste não espelha ({@code updateMirrorState} vazio)
        if (!(this.level instanceof ServerLevel server) || post()) return;
        WireType right = typeAt(0), left = typeAt(1);
        if (right == null && left == null) return;
        boolean mirrored = right != null && right.category() == higher() || left != null && left.category() != higher();
        for (int i = 0; i < 3; i++) {
            BlockPos part = this.worldPosition.above(i);
            BlockState state = server.getBlockState(part);
            if (state.getBlock() instanceof TransformerBlock && state.getValue(TransformerBlock.MIRRORED) != mirrored) {
                server.setBlock(part, state.setValue(TransformerBlock.MIRRORED, mirrored), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ── sentido da energia ───────────────────────────────────────────────────────────────────
    public void serverTick(ServerLevel level) {
        if (--this.reviewIn > 0) return;
        this.reviewIn = REVIEW_INTERVAL;
        WireType right = typeAt(0), left = typeAt(1);
        int wanted = this.from;
        if (right == null || left == null) {
            wanted = -1;
        } else {
            int supply0 = supply(level, 0), supply1 = supply(level, 1);
            if (supply0 > supply1) wanted = 0;
            else if (supply1 > supply0) wanted = 1;
            // na dúvida, baixa a tensão: entra pelo lado do fio alto
            else if (wanted < 0) wanted = right.category() == higher() ? 0 : 1;
        }
        if (wanted != this.from) {
            this.from = wanted;
            setChanged();
            CraftEnergyApi.markChanged(level, this.worldPosition);
        }
    }

    /** Quanto a rede do lado oferece: 2 se tem gerador, 1 se só bateria com carga ou outro transformador, 0 se nada. */
    private int supply(ServerLevel level, int index) {
        EnergyNode mine = this.sides[index].exposed();
        for (EnergyNetwork<Long> network : EnergyNetworkManager.get(level).networksAt(wireNodePos(new ConnectionPoint(this.worldPosition, index)))) {
            boolean contains = false;
            int best = 0;
            for (GridVertex<Long> vertex : network.vertices()) {
                EnergyNode node = vertex.node();
                if (node == mine) contains = true;
                else if (node instanceof Side.Node) {
                    if (node instanceof EnergySource) best = Math.max(best, 1);
                } else if (node instanceof EnergySource) best = 2;
                else if (node instanceof EnergyBuffer battery && battery.storedEnergy() > 0) best = Math.max(best, 1);
            }
            if (contains) return best;
        }
        return 0;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        for (Connection connection : WireNetwork.get(server).removeAll(pos)) {
            Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("From", this.from);
        output.putLong("Buffer", this.buffer);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.from = input.getIntOr("From", -1);
        this.buffer = input.getLongOr("Buffer", 0L);
        this.typesKnown = false;
    }

    /** Um lado: entrada (consumidor que enche o buffer) ou saída (fonte que o esvazia), conforme o sentido. */
    private final class Side {
        /** Marca os nós de transformador do Steelworks, para não contar um como gerador de verdade. */
        interface Node extends WirePointNode {}

        private final int index;
        private final Input input = new Input();
        private final Output output = new Output();

        private Side(int index) {
            this.index = index;
        }

        EnergyNode exposed() {
            return TransformerBlockEntity.this.from == this.index ? this.input : this.output;
        }

        int voltage() {
            WireType type = typeAt(this.index);
            return type == null ? 0 : type.voltage();
        }

        ConnectionPoint point() {
            return new ConnectionPoint(TransformerBlockEntity.this.worldPosition, this.index);
        }

        private final class Input implements EnergySink, Node {
            @Override
            public ConnectionPoint wirePoint(BlockPos vertexPos) {
                return point();
            }

            @Override
            public int nominalVoltage() {
                return voltage();
            }

            @Override
            public long powerDemand() {
                return Math.max(0, maxPower() - TransformerBlockEntity.this.buffer);
            }

            @Override
            public void receivePower(long power, int voltage) {
                if (power <= 0) return;
                TransformerBlockEntity.this.buffer = Math.min(maxPower(), TransformerBlockEntity.this.buffer + power);
                setChanged();
            }
        }

        private final class Output implements EnergySource, Node {
            @Override
            public ConnectionPoint wirePoint(BlockPos vertexPos) {
                return point();
            }

            @Override
            public int outputVoltage() {
                return voltage();
            }

            @Override
            public long availablePower() {
                return Math.min(TransformerBlockEntity.this.buffer, maxPower());
            }

            @Override
            public void drawPower(long power) {
                if (power <= 0) return;
                TransformerBlockEntity.this.buffer = Math.max(0, TransformerBlockEntity.this.buffer - power);
                setChanged();
            }
        }
    }
}
