package net.industrialnexus.steelworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Peças de lógica presas como os conectores de redstone ({@code BasicConnectorBlock} com a célula de estado ou o
 * temporizador): só falam com a rede de fios, sem o modo de entrada ou saída. O canal de saída fica no estado (no
 * temporizador a faixa do modelo toma a cor dele); o resto da configuração, no block entity.
 */
public class RedstoneDeviceBlock extends RedstoneConnectorBlock {
    private final Map<Direction, VoxelShape> shapes;
    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;
    /** O pó de redstone encosta nele ({@code canConnectRedstone}); a célula não aceita, o temporizador sim. */
    private final boolean dustConnects;

    public RedstoneDeviceBlock(Properties properties, Map<Direction, VoxelShape> shapes,
                               BiFunction<BlockPos, BlockState, BlockEntity> factory, boolean dustConnects) {
        super(properties);
        this.shapes = shapes;
        this.factory = factory;
        this.dustConnects = dustConnects;
    }

    /** {@code SHAPES} da célula de estado: uma barra do apoio até 1/8 do lado de fora. */
    public static Map<Direction, VoxelShape> stateCellShapes() {
        Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
        map.put(Direction.NORTH, Shapes.box(0.3125, 0.3125, 0.0, 0.6875, 0.6875, 0.875));
        map.put(Direction.SOUTH, Shapes.box(0.3125, 0.3125, 0.125, 0.6875, 0.6875, 1.0));
        map.put(Direction.WEST, Shapes.box(0.0, 0.3125, 0.3125, 0.875, 0.6875, 0.6875));
        map.put(Direction.EAST, Shapes.box(0.125, 0.3125, 0.3125, 1.0, 0.6875, 0.6875));
        map.put(Direction.DOWN, Shapes.box(0.3125, 0.0, 0.3125, 0.6875, 0.875, 0.6875));
        map.put(Direction.UP, Shapes.box(0.3125, 0.125, 0.3125, 0.6875, 1.0, 0.6875));
        return map;
    }

    /** {@code SHAPES} do temporizador: meia caixa encostada no apoio, de altura inteira nas paredes. */
    public static Map<Direction, VoxelShape> timerShapes() {
        Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
        map.put(Direction.NORTH, Shapes.box(0.25, 0.0, 0.0, 0.75, 1.0, 0.5));
        map.put(Direction.SOUTH, Shapes.box(0.25, 0.0, 0.5, 0.75, 1.0, 1.0));
        map.put(Direction.WEST, Shapes.box(0.0, 0.0, 0.25, 0.5, 1.0, 0.75));
        map.put(Direction.EAST, Shapes.box(0.5, 0.0, 0.25, 1.0, 1.0, 0.75));
        map.put(Direction.DOWN, Shapes.box(0.25, 0.0, 0.0, 0.75, 0.5, 1.0));
        map.put(Direction.UP, Shapes.box(0.25, 0.5, 0.0, 0.75, 1.0, 1.0));
        return map;
    }

    @Override
    protected BlockState defaults(BlockState state) {
        return state.setValue(FACING, Direction.DOWN).setValue(CHANNEL, DyeColor.WHITE);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CHANNEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state.getValue(FACING));
    }

    /** Nenhum dos dois solta sinal no mundo; o temporizador só deixa o pó de redstone encostar. */
    @Override
    protected boolean isSignalSource(BlockState state) {
        return this.dustConnects;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.factory.apply(pos, state);
    }
}
