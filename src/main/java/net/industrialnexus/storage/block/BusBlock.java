package net.industrialnexus.storage.block;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.storage.network.NetworkBlock;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Barramento (de importação ou de exportação): a frente aponta para o bloco em que foi colocado, em qualquer uma das
 * seis direções, e é com o inventário dali que ele troca itens.
 */
public class BusBlock extends Block implements EntityBlock, NetworkBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private final BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory;

    /** Falso no Provedor de Padrões, que é um bloco inteiro. */
    private final boolean part;

    public BusBlock(Properties properties, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory) {
        this(properties, factory, true);
    }

    public BusBlock(Properties properties, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory, boolean part) {
        super(part ? properties.noOcclusion() : properties);
        this.factory = factory;
        this.part = part;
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
        BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
        return this.part ? PartShapes.linkAll(state, state.getValue(FACING), context.getLevel(), context.getClickedPos()) : state;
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.factory.create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof MachineBlockEntity machine) machine.serverTick();
        };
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

    /** Com a chave ou o cartão de memória na mão, o clique é da ferramenta, não da tela. */
    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof net.industrialnexus.storage.item.QuartzWrenchItem
                || stack.getItem() instanceof net.industrialnexus.storage.item.MemoryCardItem) return InteractionResult.PASS;
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            serverPlayer.openMenu(machine);
        }
        return InteractionResult.SUCCESS;
    }
}
