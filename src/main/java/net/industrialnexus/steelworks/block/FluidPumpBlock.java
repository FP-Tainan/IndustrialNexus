package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.entity.FluidPipeBlockEntity;
import net.industrialnexus.steelworks.block.entity.FluidPumpBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Bomba de fluido ({@code FluidPumpBlock} e {@code FluidPumpBlockEntity} do IE): dois blocos de altura. Embaixo, a
 * bomba, com cinco faces que o martelo troca entre nada, entrada e saída (de fábrica, entra por baixo); em cima, a
 * coluna, onde entra a energia (por cima) e onde o martelo agachado liga e desliga o pedregulho. Só trabalha com sinal
 * de redstone em qualquer das duas partes; a chave de fenda inverte isso.
 */
public class FluidPumpBlock extends Block implements EntityBlock {
    /** {@code IEProperties.MULTIBLOCKSLAVE}: a parte de cima. */
    public static final BooleanProperty DUMMY = BooleanProperty.create("dummy");
    /** As faces que se configuram; a de cima da bomba fica sempre sem nada (é onde a coluna encosta). */
    public static final List<Direction> CONFIGURABLE = List.of(Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
    private static final VoxelShape COLUMN = Shapes.box(0.1875, 0.0, 0.1875, 0.8125, 1.0, 0.8125);

    public FluidPumpBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(DUMMY, false);
        for (Direction side : CONFIGURABLE) state = state.setValue(CapacitorBlock.SIDES.get(side), side == Direction.DOWN ? SideConfig.INPUT : SideConfig.NONE);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DUMMY);
        for (Direction side : CONFIGURABLE) builder.add(CapacitorBlock.SIDES.get(side));
    }

    public static SideConfig config(BlockState state, Direction side) {
        return side == Direction.UP || state.getValue(DUMMY) ? SideConfig.NONE : state.getValue(CapacitorBlock.SIDES.get(side));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (above.getY() > context.getLevel().getMaxY() || !context.getLevel().getBlockState(above).canBeReplaced(context)) return null;
        return defaultBlockState();
    }

    /** {@code placeDummies}: a coluna em cima. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        level.setBlock(pos.above(), defaultBlockState().setValue(DUMMY, true), Block.UPDATE_ALL);
        CraftEnergyApi.markChanged(level, pos.above());
    }

    /** {@code breakDummies}: uma parte saiu, a outra sai também, sem dar item (só a quebrada dá). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        boolean dummy = state.getValue(DUMMY);
        BlockPos other = dummy ? pos.below() : pos.above();
        BlockState there = level.getBlockState(other);
        if (there.is(this) && there.getValue(DUMMY) != dummy) {
            level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(other, this);
        }
        CraftEnergyApi.markChanged(level, dummy ? pos : pos.above());
        FluidPipeBlockEntity.forgetNetworks(level);
    }

    /**
     * Uma metade sem a outra some sem dar nada: é o que sobra quando a envasadora desmonta por uma das casas da bomba
     * (que já deu o item).
     */
    @Override
    protected BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks,
                                     BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState,
                                     net.minecraft.util.RandomSource random) {
        boolean dummy = state.getValue(DUMMY);
        if (direction == (dummy ? Direction.DOWN : Direction.UP) && !(neighborState.is(this) && neighborState.getValue(DUMMY) != dummy)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(DUMMY) ? COLUMN : Shapes.block();
    }

    /** A bomba de baixo: ela mesma, ou a de baixo da coluna. */
    public static @Nullable FluidPumpBlockEntity master(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos at = state.getValue(DUMMY) ? pos.below() : pos;
        return level.getBlockEntity(at) instanceof FluidPumpBlockEntity pump ? pump : null;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(DUMMY) ? null : new FluidPumpBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(DUMMY)) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof FluidPumpBlockEntity pump) pump.serverTick();
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState out = state;
        for (Direction side : CONFIGURABLE) {
            if (side.getAxis().isHorizontal()) out = out.setValue(CapacitorBlock.SIDES.get(rotation.rotate(side)), state.getValue(CapacitorBlock.SIDES.get(side)));
        }
        return out;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState out = state;
        for (Direction side : CONFIGURABLE) {
            if (side.getAxis().isHorizontal()) out = out.setValue(CapacitorBlock.SIDES.get(mirror.mirror(side)), state.getValue(CapacitorBlock.SIDES.get(side)));
        }
        return out;
    }

    /**
     * O martelo ({@code HammerItem} com {@code IConfigurableSides}; agachado, vale a face oposta à clicada): na bomba, uma
     * face que não é a de cima passa para a configuração seguinte; senão, agachado, liga ou desliga o pedregulho. A chave
     * de fenda inverte o controle de redstone, em qualquer das partes.
     */
    public static void registerTools() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            boolean hammer = held.is(CEItems.HAMMER.get()), screwdriver = held.is(SWItems.SCREWDRIVER.get());
            if (!hammer && !screwdriver) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof FluidPumpBlock)) return InteractionResult.PASS;
            FluidPumpBlockEntity pump = master(level, pos, state);
            if (pump == null) return InteractionResult.PASS;
            if (screwdriver) {
                if (!level.isClientSide()) {
                    boolean inverted = pump.toggleRedstone();
                    player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.rs_control." + (inverted ? "inverted_on" : "inverted_off")));
                }
                return InteractionResult.SUCCESS;
            }
            Direction side = player.isShiftKeyDown() ? hit.getDirection().getOpposite() : hit.getDirection();
            if (side != Direction.UP && !state.getValue(DUMMY)) {
                if (!level.isClientSide()) {
                    SideConfig next = config(state, side).next();
                    level.setBlock(pos, state.setValue(CapacitorBlock.SIDES.get(side), next), UPDATE_ALL);
                    FluidPipeBlockEntity.forgetNetworks(level);
                    player.sendOverlayMessage(Component.translatable("chat.industrialnexus.barrel." + next.getSerializedName()));
                }
                return InteractionResult.SUCCESS;
            }
            if (!player.isShiftKeyDown()) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                boolean cobble = pump.togglePlaceCobble();
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.pump.place_cobble." + cobble));
            }
            return InteractionResult.SUCCESS;
        });
    }
}
