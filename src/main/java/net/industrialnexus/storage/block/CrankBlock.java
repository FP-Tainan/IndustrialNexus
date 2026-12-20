package net.industrialnexus.storage.block;

import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.storage.block.entity.MaterialMachineBlockEntity;
import net.industrialnexus.storage.registry.ASBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Manivela: presa a um Carregador de Quartzo, cada giro (clique) põe nele um quarto da energia de uma peça. É o jeito
 * de carregar quartzo antes de ter energia. Em qualquer outro bloco, gira à toa.
 */
public class CrankBlock extends QuartzFixtureBlock {
    /** Quatro giros carregam uma peça (400 FE). */
    public static final long TURN_FE = 100;

    public CrankBlock(Properties properties) {
        super(properties);
    }

    /** Dá um giro; devolve verdadeiro se havia um carregador atrás e ele recebeu energia. */
    public static boolean turn(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CrankBlock)) return false;
        BlockPos target = pos.relative(state.getValue(FACING).getOpposite());
        if (!level.getBlockState(target).is(ASBlocks.QUARTZ_CHARGER.get())
                || !(level.getBlockEntity(target) instanceof MaterialMachineBlockEntity charger)) return false;
        return charger.energy().add(Voltages.energy(TURN_FE)) > 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        turn(level, pos);
        player.causeFoodExhaustion(0.1F);
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0F, 0.8F);
        return InteractionResult.SUCCESS;
    }
}
