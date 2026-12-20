package net.industrialnexus.storage.block;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.storage.block.entity.TunnelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** O bloco do Túnel Ponto a Ponto: além do que o barramento faz, a saída solta pela frente o sinal que a entrada recebe. */
public class TunnelBlock extends BusBlock {
    /** A luz que a saída solta: a que a entrada do mesmo canal vê à frente dela. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty LIGHT =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.LEVEL;

    public TunnelBlock(Properties properties, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory) {
        super(properties, factory);
        registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIGHT);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** {@code direction} é o lado de quem pergunta visto dele: o bloco à frente do túnel pergunta com o oposto da frente. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (direction != state.getValue(FACING).getOpposite()) return 0;
        return level.getBlockEntity(pos) instanceof TunnelBlockEntity tunnel ? tunnel.emitted() : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }
}
