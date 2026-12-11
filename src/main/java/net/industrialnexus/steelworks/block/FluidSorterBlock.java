package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Roteador de fluidos ({@code IEEntityBlock} com {@code FluidSorterBlockEntity}): um cubo de madeira; o clique abre os filtros. */
public class FluidSorterBlock extends Block implements EntityBlock {
    public FluidSorterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FluidSorterBlockEntity sorter)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(sorter);
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidSorterBlockEntity(pos, state);
    }
}
