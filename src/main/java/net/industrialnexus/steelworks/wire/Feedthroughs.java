package net.industrialnexus.steelworks.wire;

import java.util.List;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.FeedthroughBlock;
import net.industrialnexus.steelworks.block.entity.FeedthroughBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;

/**
 * Isolador de passagem ({@code FeedthroughMultiblock} e {@code WireApi.INFOS} do IE): dois conectores iguais, presos um
 * de cada lado de um bloco comum e virados um para o outro, viram com o martelo um isolador só; os fios dos dois passam
 * por dentro do bloco, sem perder a ligação.
 */
public final class Feedthroughs {
    private Feedthroughs() {}

    /** O tipo de fio do conector que serve ({@code WireApi.getWireType}): os de energia que não são relé, e o de redstone. */
    public static @Nullable WireType wireOf(BlockState state) {
        if (state.is(SWBlocks.CONNECTOR_REDSTONE.get())) return WireType.REDSTONE;
        if (state.getBlock() instanceof ConnectorBlock connector && connector.kind().energy() && !connector.kind().relay()) {
            return switch (connector.kind().category()) {
                case LV -> WireType.COPPER;
                case MV -> WireType.ELECTRUM;
                case HV -> WireType.STEEL;
                default -> null;
            };
        }
        return null;
    }

    /** O conector do tipo, preso na direção {@code facing} ({@code FeedthroughModelInfo.connector}). */
    public static BlockState connector(WireType wire, Direction facing) {
        BlockState state = switch (wire) {
            case ELECTRUM -> SWBlocks.CONNECTORS.get(ConnectorKind.MV).get().defaultBlockState();
            case STEEL -> SWBlocks.CONNECTORS.get(ConnectorKind.HV).get().defaultBlockState();
            case REDSTONE -> SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState();
            default -> SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState();
        };
        return state.setValue(BlockStateProperties.FACING, facing);
    }

    /** {@code connOffset}: a que distância da face do bloco do meio o fio prende. */
    public static double connOffset(WireType wire) {
        return switch (wire) {
            case ELECTRUM -> 0.5625;
            case STEEL -> 0.75;
            default -> 0.5;
        };
    }

    /** {@code uvs}: o pedaço da textura do conector que vai na placa encostada no bloco do meio, em pixels. */
    public static float[] plateUvs(WireType wire) {
        return wire == WireType.REDSTONE ? new float[]{3, 8, 11, 16} : new float[]{0, 4, 8, 12};
    }

    /** {@code checkValidConnector}: um conector que serve, virado para {@code expected}, com no máximo um fio. */
    private static @Nullable WireType validConnector(ServerLevel level, BlockPos pos, Direction expected) {
        BlockState state = level.getBlockState(pos);
        WireType wire = wireOf(state);
        if (wire == null || state.getValue(BlockStateProperties.FACING) != expected) return null;
        return WireNetwork.get(level).at(pos).size() <= 1 ? wire : null;
    }

    /**
     * Bloco do meio que serve: o cubo inteiro, sem block entity e desenhado por modelo. Como no IE, a forma é pedida com a
     * casa do conector, não a do bloco do meio.
     */
    private static boolean validMiddle(Level level, BlockPos connector, BlockState middle) {
        return middle.getShape(level, connector).equals(Shapes.block()) && !(middle.getBlock() instanceof EntityBlock)
                && middle.getRenderShape() == RenderShape.MODEL;
    }

    /**
     * {@code createStructure}: o martelo no conector em {@code pos}. No cliente só os blocos são conferidos; no
     * servidor, também os fios: no máximo um em cada conector, nenhum entre os dois, e nenhum ponto ligado aos dois (o
     * isolador fecharia um laço). Os fios passam ao ponto do mestre (o do lado de longe é o 0) antes de os conectores
     * saírem, para não caírem como rolos.
     */
    public static boolean tryForm(Level level, BlockPos pos) {
        BlockState here = level.getBlockState(pos);
        WireType wire = wireOf(here);
        if (wire == null) return false;
        Direction side = here.getValue(BlockStateProperties.FACING);
        BlockPos middlePos = pos.relative(side);
        BlockState middle = level.getBlockState(middlePos);
        if (!validMiddle(level, pos, middle)) return false;
        BlockPos otherPos = pos.relative(side, 2);
        BlockState other = level.getBlockState(otherPos);
        if (wireOf(other) != wire || other.getValue(BlockStateProperties.FACING) != side.getOpposite()) return false;
        if (!(level instanceof ServerLevel server)) return true;
        if (validConnector(server, pos, side) != wire || validConnector(server, otherPos, side.getOpposite()) != wire) return false;

        WireNetwork network = WireNetwork.get(server);
        ConnectionPoint pointHere = new ConnectionPoint(pos, 0);
        ConnectionPoint pointOther = new ConnectionPoint(otherPos, 0);
        List<Connection> wiresHere = network.at(pointHere);
        List<Connection> wiresOther = network.at(pointOther);
        if (wiresOther.stream().anyMatch(connection -> connection.isEnd(pointHere))) return false;
        for (Connection connection : wiresOther) {
            ConnectionPoint farEnd = connection.other(pointOther);
            if (wiresHere.stream().anyMatch(mine -> mine.isEnd(farEnd))) return false;
        }

        BlockState feedthrough = SWBlocks.FEEDTHROUGH.get().defaultBlockState().setValue(FeedthroughBlock.FACING, side);
        FeedthroughBlockEntity master = place(server, middlePos, feedthrough, wire, middle, 0);
        if (master != null) {
            move(server, network, wiresOther, pointOther, master.positivePoint());
            move(server, network, wiresHere, pointHere, master.negativePoint());
        }
        place(server, pos, feedthrough, wire, middle, -1);
        place(server, otherPos, feedthrough, wire, middle, 1);
        return true;
    }

    private static @Nullable FeedthroughBlockEntity place(ServerLevel level, BlockPos pos, BlockState state, WireType wire, BlockState middle,
                                                          int offset) {
        level.setBlockAndUpdate(pos, state);
        if (!(level.getBlockEntity(pos) instanceof FeedthroughBlockEntity feedthrough)) return null;
        feedthrough.setup(wire, middle, offset);
        return feedthrough;
    }

    /**
     * {@code WireUtils.moveConnectionEnd}: cada fio de {@code from} passa a prender em {@code to}, com os pontos de
     * pendurar refeitos dos dois lados.
     */
    public static void move(ServerLevel level, WireNetwork network, List<Connection> wires, ConnectionPoint from, ConnectionPoint to) {
        WireConnectable target = WireConnectable.find(level, to.pos());
        for (Connection old : List.copyOf(wires)) {
            ConnectionPoint farEnd = old.other(from);
            Vec3 farOffset = old.endA().equals(farEnd) ? old.offsetA() : old.offsetB();
            WireConnectable far = level.isLoaded(farEnd.pos()) ? WireConnectable.find(level, farEnd.pos()) : null;
            if (far != null) farOffset = far.connectionOffset(farEnd, to, old.type());
            Vec3 toOffset = target != null ? target.connectionOffset(to, farEnd, old.type()) : new Vec3(0.5, 0.5, 0.5);
            network.remove(old);
            network.add(new Connection(old.type(), to, farEnd, toOffset, farOffset));
        }
    }
}
