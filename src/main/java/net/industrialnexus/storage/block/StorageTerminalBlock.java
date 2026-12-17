package net.industrialnexus.storage.block;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.storage.menu.TerminalMenu;
import net.industrialnexus.storage.network.NetworkBlock;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Terminal de armazenamento: a tela mostra o que a rede guarda. O bloco só guarda os Discos de Visão do painel. */
public class StorageTerminalBlock extends Block implements NetworkBlock, net.minecraft.world.level.block.EntityBlock {
    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new net.industrialnexus.storage.block.entity.TerminalBlockEntity(pos, state);
    }

    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    private final boolean part = true;

    public StorageTerminalBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(PartShapes.unlinked(this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighbor, net.minecraft.util.RandomSource random) {
        return this.part ? PartShapes.link(state, state.getValue(FACING), direction, neighbor) : state;
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                                                  net.minecraft.world.phys.shapes.CollisionContext context) {
        return this.part ? PartShapes.shape(state, state.getValue(FACING)) : net.minecraft.world.phys.shapes.Shapes.block();
    }

    /** Posto por comando ou estrutura, chega sem braços: confere os vizinhos aqui também. */
    private void relink(BlockState state, Level level, BlockPos pos) {
        if (!this.part) return;
        BlockState joined = PartShapes.linkAll(state, state.getValue(FACING), level, pos);
        if (joined != state) level.setBlock(pos, joined, Block.UPDATE_CLIENTS);
    }


    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return PartShapes.linkAll(state, state.getValue(FACING), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        PartShapes.define(builder);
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
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(state.getBlock())) {
            StorageNetworks.changed(level);
            relink(state, level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        StorageNetworks.changed(level);
    }

    /** O menu que este terminal abre. */
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory, BlockPos pos) {
        return new TerminalMenu(containerId, inventory, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) open(serverPlayer, pos);
        return InteractionResult.SUCCESS;
    }

    /** Abre a tela deste terminal para o jogador (também quando o terminal é uma peça presa a um cabo). */
    public InteractionResult open(ServerPlayer serverPlayer, BlockPos pos) {
        {
            serverPlayer.openMenu(new ExtendedMenuProvider<BlockPos>() {
                @Override
                public BlockPos getScreenOpeningData(ServerPlayer opener) {
                    return pos;
                }

                @Override
                public Component getDisplayName() {
                    return getName();
                }

                @Override
                public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                    return StorageTerminalBlock.this.createMenu(containerId, inventory, pos);
                }
            });
        }
        return InteractionResult.SUCCESS;
    }
}
