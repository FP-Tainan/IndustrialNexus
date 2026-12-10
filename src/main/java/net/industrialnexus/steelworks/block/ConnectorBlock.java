package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.ConnectorBlockEntity;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Conectores e relés ({@code ConnectorBlock} do IE). A frente ({@code facing}) aponta para o bloco em que o conector
 * está preso: a face clicada, invertida. Os de energia caem quando o bloco de apoio vira ar; o cortador do Nexus
 * solta todos os fios do conector e devolve os rolos ao jogador.
 */
public class ConnectorBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    private final ConnectorKind kind;

    public ConnectorBlock(ConnectorKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    public ConnectorKind kind() {
        return this.kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.kind.shape(state.getValue(FACING));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (this.kind.energy() && !level.isClientSide() && level.isEmptyBlock(pos.relative(state.getValue(FACING)))) {
            popResource(level, pos, new ItemStack(this));
            level.removeBlock(pos, false);
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CEItems.CUTTER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return cutWires(stack, level, pos, player);
    }

    /** O alicate tira todos os fios presos em {@code pos}; os rolos caem aos pés do jogador e o alicate gasta 1. */
    public static InteractionResult cutWires(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server) {
            List<Connection> cut = WireNetwork.get(server).removeAll(pos);
            for (Connection connection : cut) {
                ItemEntity drop = new ItemEntity(server, player.getX(), player.getY(), player.getZ(), new ItemStack(connection.type().coil()), 0.0, 0.0, 0.0);
                server.addFreshEntity(drop);
            }
            if (!cut.isEmpty() && !player.hasInfiniteMaterials() && player instanceof ServerPlayer serverPlayer) {
                stack.hurtAndBreak(1, server, serverPlayer, item -> {});
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) CraftEnergyApi.markChanged(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        CraftEnergyApi.markChanged(level, pos);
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
        return new ConnectorBlockEntity(pos, state);
    }
}
