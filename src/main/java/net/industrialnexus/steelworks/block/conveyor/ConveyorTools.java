package net.industrialnexus.steelworks.block.conveyor;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * O martelo na esteira ({@code ConveyorBeltBlockEntity.hammerUseSide} e a rotação do martelo do IE): sem shift gira a
 * frente no sentido do relógio; com shift faz a rampa (plana, sobe, desce) ou, na de redstone, troca o painel de lado.
 * Vai pelo evento de uso porque, com shift, o jogo nem chama o clique do bloco.
 */
public final class ConveyorTools {
    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof ConveyorBlock conveyor)) return InteractionResult.PASS;
            if (!level.isClientSide()) level.setBlock(pos, hammer(conveyor, state, level, pos, player.isShiftKeyDown()), Block.UPDATE_ALL);
            return InteractionResult.SUCCESS;
        });
    }

    /** O estado depois do golpe. */
    public static BlockState hammer(ConveyorBlock conveyor, BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos, boolean shift) {
        if (shift) return conveyor.hammerShift(state, level, pos);
        BlockState turned = state.setValue(ConveyorBlock.FACING, state.getValue(ConveyorBlock.FACING).getClockWise());
        return conveyor instanceof VerticalConveyorBlock vertical ? vertical.refresh(turned, level, pos) : conveyor.withWalls(turned, level, pos);
    }

    private ConveyorTools() {}
}
