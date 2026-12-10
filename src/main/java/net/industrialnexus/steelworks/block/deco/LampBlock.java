package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Lanterna ({@code LanternBlock}) e luminária de gaiola ({@code CagelampBlock}): presas na face clicada, com o nível de
 * luz ({@code int_16}, 14 de fábrica) trocado pela chave de fenda. A luminária só acende com sinal de redstone; a chave
 * de fenda agachado inverte isso. O IE mostra o nível de luz na mira; aqui ele aparece na barra de ação ao trocar.
 */
public class LampBlock extends Block implements SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final IntegerProperty LIGHT = IntegerProperty.create("int_16", 0, 15);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final BooleanProperty INVERTED = BooleanProperty.create("inverted");

    private static final Map<Direction, VoxelShape> LANTERN = Map.of(
            Direction.DOWN, Shapes.box(0.25, 0.125, 0.25, 0.75, 1.0, 0.75),
            Direction.UP, Shapes.box(0.25, 0.0, 0.25, 0.75, 0.875, 0.75),
            Direction.NORTH, Shapes.box(0.25, 0.0625, 0.25, 0.75, 0.875, 1.0),
            Direction.EAST, Shapes.box(0.0, 0.0625, 0.25, 0.75, 0.875, 0.75),
            Direction.SOUTH, Shapes.box(0.25, 0.0625, 0.0, 0.75, 0.875, 0.75),
            Direction.WEST, Shapes.box(0.25, 0.0625, 0.25, 1.0, 0.875, 0.75));
    private static final Map<Direction, VoxelShape> CAGELAMP = Map.of(
            Direction.DOWN, Shapes.box(0.1875, 0.3125, 0.1875, 0.8125, 1.0, 0.8125),
            Direction.UP, Shapes.box(0.1875, 0.0, 0.1875, 0.8125, 0.6875, 0.8125),
            Direction.NORTH, Shapes.box(0.1875, 0.1875, 0.3125, 0.8125, 0.8125, 1.0),
            Direction.SOUTH, Shapes.box(0.1875, 0.1875, 0.0, 0.8125, 0.8125, 0.6875),
            Direction.WEST, Shapes.box(0.3125, 0.1875, 0.1875, 1.0, 0.8125, 0.8125),
            Direction.EAST, Shapes.box(0.0, 0.1875, 0.1875, 0.6875, 0.8125, 0.8125));

    private final boolean cage;

    private LampBlock(boolean cage, Properties properties) {
        super(properties);
        this.cage = cage;
        BlockState state = this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false).setValue(LIGHT, 14);
        if (cage) state = state.setValue(ACTIVE, false).setValue(INVERTED, false);
        registerDefaultState(state);
    }

    public static LampBlock lantern(Properties properties) {
        return new LampBlock(false, properties.lightLevel(state -> state.getValue(LIGHT)));
    }

    public static LampBlock cagelamp(Properties properties) {
        return new LampBlock(true, properties.lightLevel(state -> state.getValue(ACTIVE) ? state.getValue(LIGHT) : 0));
    }

    public boolean isCage() {
        return this.cage;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED, LIGHT, ACTIVE, INVERTED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (this.cage && level instanceof ServerLevel server) updateActiveState(state, server, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation, boolean movedByPiston) {
        if (this.cage && level instanceof ServerLevel server) updateActiveState(state, server, pos);
    }

    /** {@code CagelampBlock.updateActiveState}: acesa com sinal, ou sem ele se estiver invertida. */
    public void updateActiveState(BlockState state, ServerLevel level, BlockPos pos) {
        boolean active = level.hasNeighborSignal(pos) ^ state.getValue(INVERTED);
        if (active != state.getValue(ACTIVE)) {
            level.playSound(null, pos, active ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.BLOCKS);
            state = state.setValue(ACTIVE, active);
        }
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_ALL);
    }

    /** {@code screwdriverUseSide}; chamado pelo {@link DecoTools}, porque agachado o jogo pula o bloco e vai direto ao item. */
    public InteractionResult useScrewdriver(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server) {
            if (this.cage && player.isCrouching()) {
                updateActiveState(state.cycle(INVERTED), server, pos);
            } else {
                BlockState next = state.cycle(LIGHT);
                level.setBlock(pos, next, Block.UPDATE_ALL);
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.light_level", next.getValue(LIGHT)));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (this.cage ? CAGELAMP : LANTERN).get(state.getValue(FACING));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
