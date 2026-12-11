package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.FloodlightBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * O holofote ({@code FloodlightBlock} do IE): preso na face clicada ({@code SIDE_CLICKED}), com o facho saindo para
 * onde o jogador olhava. Todo o desenho vem do renderizador, porque a cabeça gira com o martelo. Não precisa de apoio.
 */
public class FloodlightBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final Map<Direction.Axis, VoxelShape> SHAPES = new EnumMap<>(Direction.Axis.class);

    static {
        // {@code getBlockBounds}: cheio no eixo do pé, um pixel a menos de cada lado nos outros
        for (Direction.Axis axis : Direction.Axis.values()) {
            SHAPES.put(axis, Shapes.box(axis == Direction.Axis.X ? 0.0 : 0.0625, axis == Direction.Axis.Y ? 0.0 : 0.0625,
                    axis == Direction.Axis.Z ? 0.0 : 0.0625, axis == Direction.Axis.X ? 1.0 : 0.9375,
                    axis == Direction.Axis.Y ? 1.0 : 0.9375, axis == Direction.Axis.Z ? 1.0 : 0.9375));
        }
    }

    public FloodlightBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(ACTIVE, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer != null && level.getBlockEntity(pos) instanceof FloodlightBlockEntity floodlight) {
            floodlight.placed(state.getValue(FACING), placer.getYRot(), placer.getXRot());
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING).getAxis());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return state;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.is(CEItems.CUTTER.get())) return ConnectorBlock.cutWires(stack, level, pos, player);
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /**
     * O martelo e a chave de fenda, mesmo agachado (o martelo agachado gira para o outro lado): na face do eixo do pé,
     * gira a cabeça em volta dele ({@code turnY}); nas outras, inclina ({@code turnX}). A chave de fenda inverte a
     * redstone.
     */
    public static void registerTools() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            ItemStack stack = player.getItemInHand(hand);
            boolean hammer = stack.is(CEItems.HAMMER.get()), screwdriver = stack.is(SWItems.SCREWDRIVER.get());
            if (!hammer && !screwdriver) return InteractionResult.PASS;
            if (!(level.getBlockEntity(hit.getBlockPos()) instanceof FloodlightBlockEntity floodlight)) return InteractionResult.PASS;
            if (level instanceof ServerLevel) {
                if (hammer) {
                    if (hit.getDirection().getAxis() == floodlight.side().getAxis()) floodlight.turnY(player.isShiftKeyDown());
                    else floodlight.turnX(player.isShiftKeyDown());
                } else {
                    boolean inverted = floodlight.toggleRedstone();
                    player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.rs_control." + (inverted ? "inverted_on" : "inverted_off")));
                }
            }
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FloodlightBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof FloodlightBlockEntity floodlight && tickLevel instanceof ServerLevel server) floodlight.serverTick(server);
        };
    }
}
