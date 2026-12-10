package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.block.entity.WatermillBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/**
 * Roda d'água ({@code WatermillBlock}): um disco de 5×5 sem os cantos, de pé, com o plano atravessado pelo eixo da
 * frente. O IE guarda a posição de cada casa numa entidade em cada uma; aqui ela vai no estado ({@code w}, {@code h}
 * de 0 a 4, o centro em 2), e só o centro tem entidade e desenha a roda.
 */
public class WatermillBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty W = IntegerProperty.create("w", 0, 4);
    public static final IntegerProperty H = IntegerProperty.create("h", 0, 4);
    /** Quebrando o resto da roda: as outras casas não derrubam nada nem tentam quebrar de novo. */
    private static boolean breaking;

    public WatermillBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(W, 2).setValue(H, 2));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, W, H);
    }

    /** As casas da roda, em (largura, altura) a partir do centro: o quadrado de 5×5 sem os quatro cantos. */
    public static boolean inWheel(int ww, int hh) {
        return (hh > -2 && hh < 2 || ww > -2 && ww < 2) && Math.abs(ww) <= 2 && Math.abs(hh) <= 2;
    }

    /** A casa (ww, hh) da roda com o centro em {@code center}: a largura corre em x se a frente for norte/sul. */
    public static BlockPos part(BlockPos center, Direction facing, int ww, int hh) {
        return center.offset(facing.getAxis() == Direction.Axis.Z ? ww : 0, hh, facing.getAxis() == Direction.Axis.Z ? 0 : ww);
    }

    public static BlockPos center(BlockPos pos, BlockState state) {
        return part(pos, state.getValue(FACING), 2 - state.getValue(W), 2 - state.getValue(H));
    }

    public static boolean isCenter(BlockState state) {
        return state.getValue(W) == 2 && state.getValue(H) == 2;
    }

    /** {@code HORIZONTAL_PREFER_SIDE} espelhado: a face clicada, se for de lado; senão, de frente para quem pôs. */
    static Direction placementFacing(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        return side.getAxis() != Direction.Axis.Y ? side : context.getHorizontalDirection().getOpposite();
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = placementFacing(context);
        Level level = context.getLevel();
        BlockPos center = context.getClickedPos();
        CollisionContext collision = context.getPlayer() == null ? CollisionContext.empty() : CollisionContext.of(context.getPlayer());
        BlockState state = defaultBlockState().setValue(FACING, facing);
        // canIEBlockBePlaced: as outras vinte casas têm de estar livres e sem ninguém dentro
        for (int hh = -2; hh <= 2; hh++) {
            for (int ww = -2; ww <= 2; ww++) {
                if (!inWheel(ww, hh) || ww == 0 && hh == 0) continue;
                BlockPos pos = part(center, facing, ww, hh);
                if (!level.getBlockState(pos).canBeReplaced(BlockPlaceContext.at(context, pos, facing))
                        || !level.isUnobstructed(state, pos, collision)) {
                    return null;
                }
            }
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        Direction facing = state.getValue(FACING);
        for (int hh = -2; hh <= 2; hh++) {
            for (int ww = -2; ww <= 2; ww++) {
                if (!inWheel(ww, hh) || ww == 0 && hh == 0) continue;
                level.setBlock(part(pos, facing, ww, hh), state.setValue(W, ww + 2).setValue(H, hh + 2), Block.UPDATE_ALL);
            }
        }
    }

    /** {@code breakDummies}: uma casa saiu, a roda inteira sai (só a quebrada dá o item). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (breaking) return;
        breaking = true;
        try {
            Direction facing = state.getValue(FACING);
            BlockPos center = center(pos, state);
            for (int hh = -2; hh <= 2; hh++) {
                for (int ww = -2; ww <= 2; ww++) {
                    if (!inWheel(ww, hh)) continue;
                    BlockPos other = part(center, facing, ww, hh);
                    BlockState there = level.getBlockState(other);
                    if (there.is(this) && there.getValue(FACING) == facing && there.getValue(W) == ww + 2 && there.getValue(H) == hh + 2) {
                        level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        } finally {
            breaking = false;
        }
    }

    /** {@code onNeighborBlockChange}: a água em volta mudou, o centro refaz as contas. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
        if (!level.isClientSide() && level.getBlockEntity(center(pos, state)) instanceof WatermillBlockEntity wheel) wheel.setShouldUpdate();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isCenter(state) ? new WatermillBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != SWBlockEntities.WATERMILL.get()) return null;
        return level.isClientSide()
                ? (l, p, s, be) -> ((WatermillBlockEntity) be).tickClient()
                : (l, p, s, be) -> ((WatermillBlockEntity) be).tickServer();
    }
}
