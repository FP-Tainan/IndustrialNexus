package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.SampleDrillBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Sonda de testemunho ({@code SampleDrillBlock} do IE): três blocos de altura; a block entity mora embaixo. Clicar
 * começa a sondagem (com energia para a primeira batida) ou entrega o testemunho pronto. {@link #ACTIVE} é o
 * {@code isRunning} do IE, que o cliente usa para girar a broca e soltar as pedrinhas.
 */
public class SampleDrillBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public SampleDrillBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, ACTIVE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        for (int i = 1; i <= 2; i++) {
            BlockPos above = pos.above(i);
            if (above.getY() > level.getMaxY() || !level.getBlockState(above).canBeReplaced(context)) return null;
        }
        // no IE a block entity da sonda não tem direção: fica sempre com a de fábrica, o norte
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        for (int i = 1; i <= 2; i++) level.setBlock(pos.above(i), state.setValue(PART, i), Block.UPDATE_ALL);
        CraftEnergyApi.markChanged(level, pos);
    }

    /** Uma parte saiu: as outras saem também, sem derrubar nada (só a quebrada dá o item). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos bottom = pos.below(state.getValue(PART));
        for (int i = 0; i <= 2; i++) {
            BlockPos other = bottom.above(i);
            if (other.equals(pos)) continue;
            BlockState there = level.getBlockState(other);
            if (there.is(this) && there.getValue(PART) == i && there.getValue(FACING) == state.getValue(FACING)) {
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighborsAt(other, this);
            }
        }
        CraftEnergyApi.markChanged(level, bottom);
    }

    /** A block entity da sonda, a partir de qualquer das três partes. */
    public static @Nullable SampleDrillBlockEntity master(Level level, BlockPos pos, BlockState state) {
        if (!state.hasProperty(PART)) return null;
        return level.getBlockEntity(pos.below(state.getValue(PART))) instanceof SampleDrillBlockEntity drill ? drill : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        SampleDrillBlockEntity drill = master(level, pos, state);
        if (drill == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return drill.interact(player) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        SampleDrillBlockEntity drill = master(level, pos, state);
        return drill != null && drill.interact(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new SampleDrillBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(PART) != 0) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (!(entity instanceof SampleDrillBlockEntity drill)) return;
            if (tickLevel.isClientSide()) drill.clientTick();
            else drill.serverTick();
        };
    }
}
