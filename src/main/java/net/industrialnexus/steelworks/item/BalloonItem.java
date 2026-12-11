package net.industrialnexus.steelworks.item;

import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * O item do balão ({@code BlockItemBalloon} do IE): agachado, o clique sobe a altura em que ele vai ser posto (de 0 a
 * +4, e volta); posto num bloco, fica essa altura acima; clicando no ar, nasce um bloco à frente dos olhos, mais a
 * altura.
 */
public class BalloonItem extends BlockItem {
    public static final int MAX_OFFSET = 5;

    public BalloonItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static int offset(ItemStack stack) {
        return stack.getOrDefault(SWComponents.BALLOON_OFFSET.get(), 0);
    }

    /** {@code increaseOffset}: um bloco a mais, de volta a zero depois do quinto. */
    private static void increaseOffset(ItemStack stack) {
        stack.set(SWComponents.BALLOON_OFFSET.get(), (offset(stack) + 1) % MAX_OFFSET);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            increaseOffset(stack);
            return InteractionResult.SUCCESS;
        }
        Vec3 front = player.getEyePosition().add(player.getLookAngle());
        BlockPos pos = BlockPos.containing(front).above(offset(stack));
        if (!level.isEmptyBlock(pos)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, getBlock().defaultBlockState());
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()) {
            increaseOffset(context.getItemInHand());
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    /**
     * {@code placeBlock}: a altura escolhida acima do lugar. Diferença: o IE punha por cima do que estivesse lá; aqui só
     * se a casa de cima aceita bloco.
     */
    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        int offset = offset(context.getItemInHand());
        if (offset == 0) return super.placeBlock(context, state);
        BlockPos pos = context.getClickedPos().above(offset);
        if (!context.getLevel().getBlockState(pos).canBeReplaced()) return false;
        return super.placeBlock(BlockPlaceContext.at(context, pos, context.getClickedFace()), state);
    }

    /** O nome mostra a altura: «Balão (+2)». */
    @Override
    public Component getName(ItemStack stack) {
        int offset = offset(stack);
        Component name = super.getName(stack);
        return offset == 0 ? name : name.copy().append(" (+" + offset + ")");
    }
}
