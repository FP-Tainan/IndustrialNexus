package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Bloco de cima ou de baixo ({@code VerticalFacingBlock} do IE), como o peitoril de clínquer: clicado em cima ou embaixo,
 * vira para a face clicada. Clicado de lado, o IE compara a altura do clique no mundo, não no bloco, com 0,5: acima da
 * altura 0,5 do mundo ele vira sempre para baixo. Mantido como no IE.
 */
public class VerticalFacingBlock extends Block {
    public static final EnumProperty<Direction> FACING = EnumProperty.create("facing", Direction.class, Direction.UP, Direction.DOWN);

    public VerticalFacingBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face.getAxis() == Direction.Axis.Y) return defaultBlockState().setValue(FACING, face);
        return defaultBlockState().setValue(FACING, context.getClickLocation().y < 0.5 ? Direction.UP : Direction.DOWN);
    }
}
