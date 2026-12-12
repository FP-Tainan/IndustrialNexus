package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.block.entity.ToolboxBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A caixa de ferramentas posta ({@code toolbox_block} do IE, um {@code HorizontalFacingEntityBlock}): o clique abre o
 * conteúdo; agachado e de mão vazia, o jogador a pega de volta, com tudo dentro. Não tem item próprio: quebrada, dá a
 * caixa de ferramentas. O martelo não a gira.
 */
public class ToolboxBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape BOUNDS_Z = Shapes.box(0.125, 0.0, 0.25, 0.875, 0.625, 0.75);
    private static final VoxelShape BOUNDS_X = Shapes.box(0.25, 0.0, 0.125, 0.75, 0.625, 0.875);

    public ToolboxBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** {@code PlacementLimitation.HORIZONTAL} com {@code mirrorFacingOnPlacement}: de frente para quem pôs. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? BOUNDS_Z : BOUNDS_X;
    }

    /**
     * {@code interact}: agachado, a caixa sai do chão e cai aos pés do jogador como item, com o conteúdo, o nome e os
     * encantamentos; senão, abre.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ToolboxBlockEntity toolbox)) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                ItemEntity item = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), toolbox.asItem(), 0.0, 0.0, 0.0);
                level.removeBlock(pos, false);
                level.addFreshEntity(item);
            }
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(toolbox);
        return InteractionResult.SUCCESS;
    }

    /** O bloco do meio do mouse: a caixa inteira, com o que tem dentro ({@code getPickBlock} do IE). */
    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        if (level.getBlockEntity(pos) instanceof ToolboxBlockEntity toolbox) return toolbox.asItem();
        return new ItemStack(SWItems.TOOLBOX.get());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ToolboxBlockEntity(pos, state);
    }
}
