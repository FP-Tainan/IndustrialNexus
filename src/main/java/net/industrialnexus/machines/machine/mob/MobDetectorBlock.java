package net.industrialnexus.machines.machine.mob;

import net.industrialnexus.machines.machine.IMMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bloco do detector de mobs: manda sinal de redstone (forte, atravessa bloco) só para o bloco da frente, com força
 * igual ao número de mobs na área atrás dele (até 15).
 */
public class MobDetectorBlock extends IMMachineBlock {
    public MobDetectorBlock(Properties properties) {
        super(properties, MobDetectorBlockEntity::new);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        // direction aponta de quem pergunta para o detector: o bloco da frente pergunta com a direção oposta à frente
        if (direction != state.getValue(FACING).getOpposite()) return 0;
        return level.getBlockEntity(pos) instanceof MobDetectorBlockEntity detector ? detector.redstoneSignal() : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }
}
