package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.block.entity.RedstoneProbeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Conector-sonda de redstone ({@code ConnectorProbeBlockEntity}): lê o sinal de comparador do bloco à frente e o manda
 * à rede no canal de envio; e solta, como o conector de saída, o que a rede tem no canal de recepção. É sempre entrada e
 * saída ao mesmo tempo, sem a propriedade {@code output}; os dois canais ficam no estado para a cor das duas faixas.
 */
public class RedstoneProbeBlock extends RedstoneConnectorBlock {
    /** {@code redstoneChannelSending}. */
    public static final EnumProperty<DyeColor> SENDING = EnumProperty.create("sending", DyeColor.class);
    private static final VoxelShape[] SHAPES = {
            Shapes.box(0.0, 0.28125, 0.28125, 1.0, 0.71875, 0.71875),
            Shapes.box(0.28125, 0.0, 0.28125, 0.71875, 1.0, 0.71875),
            Shapes.box(0.28125, 0.28125, 0.0, 0.71875, 0.71875, 1.0)};

    public RedstoneProbeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockState defaults(BlockState state) {
        return state.setValue(FACING, Direction.DOWN).setValue(CHANNEL, DyeColor.WHITE).setValue(SENDING, DyeColor.WHITE);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CHANNEL, SENDING);
    }

    /** Uma barra de lado a lado no eixo da frente. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).getAxis().ordinal()];
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RedstoneProbeBlockEntity(pos, state);
    }
}
