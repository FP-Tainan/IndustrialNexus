package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.TurntableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Mesa giratória ({@code TurntableBlock} do IE). Posta, a frente olha para onde o jogador olha ({@code PISTON_LIKE});
 * agachado, para o lado contrário. O martelo a gira em volta do eixo da face clicada (agachado, no outro sentido); com o
 * jogador agachado, num dos quatro lados em volta do eixo, troca o giro daquele lado.
 */
public class TurntableBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public TurntableBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getNearestLookingDirection();
        Player player = context.getPlayer();
        return defaultBlockState().setValue(FACING, player != null && player.isShiftKeyDown() ? facing.getOpposite() : facing);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CEItems.HAMMER.get()) || !(level.getBlockEntity(pos) instanceof TurntableBlockEntity turntable)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        Direction side = hit.getDirection();
        Direction facing = state.getValue(FACING);
        if (!level.isClientSide()) {
            // {@code PISTON_LIKE}: em volta do eixo da face clicada, num sentido pelas faces positivas, no outro pelas negativas
            Direction turned = rotateAround(facing, side.getAxis());
            if (side.getAxisDirection() == Direction.AxisDirection.NEGATIVE) turned = turned.getOpposite();
            if (turned != facing) {
                level.setBlock(pos, state.setValue(FACING, turned), Block.UPDATE_ALL);
                turntable.facingChanged(facing, turned);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * O martelo com o jogador agachado ({@code hammerUseSide}): só nos lados em volta do eixo; pela frente e por trás,
     * nada. Vai pelo evento de uso porque, agachado com algo na mão, o jogo não chega a perguntar ao bloco.
     */
    public static void registerHammer() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isSpectator() || !player.isShiftKeyDown() || !stack.is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            if (!(level.getBlockEntity(hit.getBlockPos()) instanceof TurntableBlockEntity turntable)) return InteractionResult.PASS;
            if (hit.getDirection().getAxis() == turntable.facing().getAxis()) return InteractionResult.PASS;
            if (!level.isClientSide()) turntable.cycle(hit.getDirection());
            return InteractionResult.SUCCESS;
        });
    }

    /** {@code DirectionUtils.rotateAround}. */
    static Direction rotateAround(Direction direction, Direction.Axis axis) {
        if (axis == direction.getAxis()) return direction;
        return switch (axis) {
            case X -> switch (direction) {
                case NORTH -> Direction.DOWN;
                case SOUTH -> Direction.UP;
                case UP -> Direction.NORTH;
                default -> Direction.SOUTH;
            };
            case Y -> direction.getClockWise();
            case Z -> switch (direction) {
                case UP -> Direction.EAST;
                case DOWN -> Direction.WEST;
                case EAST -> Direction.DOWN;
                default -> Direction.UP;
            };
        };
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (level.getBlockEntity(pos) instanceof TurntableBlockEntity turntable) turntable.neighborChanged();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurntableBlockEntity(pos, state);
    }
}
