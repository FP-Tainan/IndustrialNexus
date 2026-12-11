package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** As lâminas de concreto ({@code PartialConcreteBlock} do IE): a chapa de 1 px, o painel de 4 e o pedaço de 12. */
public class PartialConcreteBlock extends Block {
    private final VoxelShape shape;

    public PartialConcreteBlock(Properties properties, int pixels) {
        super(properties);
        this.shape = Shapes.box(0.0, 0.0, 0.0, 1.0, pixels / 16.0, 1.0);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape;
    }
}
