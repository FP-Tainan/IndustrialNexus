package net.industrialnexus.steelworks.item;

import net.industrialnexus.steelworks.block.PostTransformerBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * O item do transformador de MT ({@code TransformerBlockItem} do IE): clicando no lado de um poste (nas partes de cima),
 * põe o transformador de poste; senão, o de três blocos.
 */
public class TransformerItem extends BlockItem {
    public TransformerItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
        BlockPos possiblePost = context.getClickedPos();
        if (!context.replacingClickedOnBlock() && context.getClickedFace().getAxis() != Direction.Axis.Y) {
            possiblePost = possiblePost.relative(context.getClickedFace(), -1);
        }
        if (PostTransformerBlock.attachablePost(possiblePost, context.getLevel())) {
            BlockState state = SWBlocks.POST_TRANSFORMER.get().getStateForPlacement(context);
            return state != null && canPlace(context, state) ? state : null;
        }
        return super.getPlacementState(context);
    }
}
