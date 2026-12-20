package net.industrialnexus.storage.block;

import net.industrialnexus.storage.network.NetworkBlock;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import org.jetbrains.annotations.Nullable;

/**
 * Chave de Rede: um trecho de cabo que só liga com sinal de redstone (a invertida, só sem sinal). Desligada, corta a
 * rede em duas ali. Não é aparelho: não gasta energia nem canal.
 */
public class ToggleLinkBlock extends Block implements NetworkBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private final boolean inverted;

    public ToggleLinkBlock(Properties properties, boolean inverted) {
        super(properties);
        this.inverted = inverted;
        registerDefaultState(this.stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    public boolean isDevice() {
        return false;
    }

    /** Se este bloco é uma chave que, agora, não deixa a rede passar. */
    public static boolean closed(BlockState state) {
        return state.getBlock() instanceof ToggleLinkBlock toggle && state.getValue(POWERED) == toggle.inverted;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        StorageNetworks.changed(level);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        StorageNetworks.changed(level);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) return;
        boolean signal = level.hasNeighborSignal(pos);
        if (signal != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, signal), Block.UPDATE_ALL);
    }
}
