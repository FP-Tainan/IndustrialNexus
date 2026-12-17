package net.industrialnexus.storage.block;

import net.industrialnexus.storage.network.NetworkBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Peça presa ao cabo: barramentos, planos, terminais e monitores são uma placa na face da frente com um pedaço de
 * cabo atrás, que estende um braço para cada vizinho da rede (menos pela frente). A rede em si não muda: o bloco
 * continua ocupando a posição inteira e ligando por todos os lados; isto é só a forma e o desenho.
 */
public final class PartShapes {
    private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);
    private static final Map<Direction, VoxelShape> PLATES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Direction.class);
    private static final Map<BlockState, VoxelShape> CACHE = new ConcurrentHashMap<>();

    static {
        PLATES.put(Direction.NORTH, Block.box(2, 2, 0, 14, 14, 5));
        PLATES.put(Direction.SOUTH, Block.box(2, 2, 11, 14, 14, 16));
        PLATES.put(Direction.WEST, Block.box(0, 2, 2, 5, 14, 14));
        PLATES.put(Direction.EAST, Block.box(11, 2, 2, 16, 14, 14));
        PLATES.put(Direction.DOWN, Block.box(2, 0, 2, 14, 5, 14));
        PLATES.put(Direction.UP, Block.box(2, 11, 2, 14, 16, 14));
        ARMS.put(Direction.NORTH, Block.box(5, 5, 0, 11, 11, 5));
        ARMS.put(Direction.SOUTH, Block.box(5, 5, 11, 11, 11, 16));
        ARMS.put(Direction.WEST, Block.box(0, 5, 5, 5, 11, 11));
        ARMS.put(Direction.EAST, Block.box(11, 5, 5, 16, 11, 11));
        ARMS.put(Direction.DOWN, Block.box(5, 0, 5, 11, 5, 11));
        ARMS.put(Direction.UP, Block.box(5, 11, 5, 11, 16, 11));
    }

    private PartShapes() {
    }

    /** A caixa da placa de uma peça na face. */
    public static VoxelShape plate(Direction face) {
        return PLATES.get(face);
    }

    public static void define(StateDefinition.Builder<Block, BlockState> builder) {
        for (BooleanProperty property : DataCableBlock.CONNECTIONS.values()) builder.add(property);
    }

    /** O estado sem braço nenhum: é o padrão, porque "any()" começaria com todos ligados. */
    public static BlockState unlinked(BlockState state) {
        for (BooleanProperty property : DataCableBlock.CONNECTIONS.values()) state = state.setValue(property, false);
        return state;
    }

    public static BlockState link(BlockState state, Direction facing, Direction side, BlockState neighbor) {
        return state.setValue(DataCableBlock.CONNECTIONS.get(side), side != facing && neighbor.getBlock() instanceof NetworkBlock);
    }

    public static BlockState linkAll(BlockState state, Direction facing, BlockGetter level, BlockPos pos) {
        for (Direction side : Direction.values()) state = link(state, facing, side, level.getBlockState(pos.relative(side)));
        return state;
    }

    public static VoxelShape shape(BlockState state, Direction facing) {
        return CACHE.computeIfAbsent(state, key -> {
            VoxelShape shape = Shapes.or(CORE, PLATES.get(facing));
            for (Map.Entry<Direction, BooleanProperty> entry : DataCableBlock.CONNECTIONS.entrySet()) {
                if (key.getValue(entry.getValue())) shape = Shapes.or(shape, ARMS.get(entry.getKey()));
            }
            return shape;
        });
    }
}
