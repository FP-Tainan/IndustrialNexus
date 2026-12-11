package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Conector de fio de redstone ({@code BasicConnectorBlock} com {@code ConnectorRedstoneBlockEntity}). A frente
 * ({@code facing}) aponta para o bloco em que está preso. O modo (entrada ou saída) e o canal ficam no estado, porque o
 * modelo muda com eles: a malha de entrada ou a de saída e a faixa tingida na cor do canal. A chave de fenda abre a tela
 * de configuração; o alicate tira os fios.
 */
public class RedstoneConnectorBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty OUTPUT = BooleanProperty.create("output");
    /** {@code redstoneChannel}; na sonda, o canal que ela recebe. */
    public static final EnumProperty<DyeColor> CHANNEL = EnumProperty.create("channel", DyeColor.class);
    /** Definido pelo cliente: abre a tela de configuração ({@code openTileScreen}). */
    public static Consumer<RedstoneConnectorBlockEntity> configScreen = entity -> {
    };

    public RedstoneConnectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaults(this.stateDefinition.any()));
    }

    protected BlockState defaults(BlockState state) {
        return state.setValue(FACING, Direction.DOWN).setValue(OUTPUT, false).setValue(CHANNEL, DyeColor.WHITE);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OUTPUT, CHANNEL);
    }

    /** {@code SIDE_CLICKED} espelhado: a frente aponta para o bloco clicado. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    /** {@code getConnectorBounds(facing, 0.625)}. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ConnectorKind.bounds(state.getValue(FACING), 0.625F);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RedstoneConnectorBlockEntity connector) connector.neighborChanged();
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.is(CEItems.CUTTER.get())) return ConnectorBlock.cutWires(stack, level, pos, player);
        if (!stack.is(SWItems.SCREWDRIVER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide() && level.getBlockEntity(pos) instanceof RedstoneConnectorBlockEntity connector) configScreen.accept(connector);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof RedstoneConnectorBlockEntity connector ? connector.weakOutput(direction) : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof RedstoneConnectorBlockEntity connector ? connector.strongOutput(direction) : 0;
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
        return new RedstoneConnectorBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof RedstoneConnectorBlockEntity connector && tickLevel instanceof ServerLevel server) connector.serverTick(server);
        };
    }
}
