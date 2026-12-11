package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Redoma de cultivo ({@code ClocheBlock} do IE): três blocos de altura; a block entity mora embaixo e as outras duas
 * partes são as "falsas" do IE ({@code dummy} 1 e 2). Olha para onde o jogador olhava ao colocar
 * ({@code PlacementLimitation.HORIZONTAL}); a colheita sai pela portinhola do meio, do lado de quem colocou.
 * Clicar em qualquer parte abre a tela.
 */
public class GardenClocheBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);

    public GardenClocheBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        for (int i = 1; i <= 2; i++) {
            BlockPos above = pos.above(i);
            if (above.getY() > level.getMaxY() || !level.getBlockState(above).canBeReplaced(context)) return null;
        }
        Direction facing = context.getPlayer() == null ? context.getHorizontalDirection()
                : Direction.fromYRot(context.getPlayer().getYRot());
        return defaultBlockState().setValue(FACING, facing);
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
            if (there.is(this) && there.getValue(PART) == i) {
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighborsAt(other, this);
            }
        }
        CraftEnergyApi.markChanged(level, bottom);
    }

    /** A block entity da redoma, a partir de qualquer das três partes ({@code ClocheBlockEntity.master}). */
    public static @Nullable GardenClocheBlockEntity master(BlockGetter level, BlockPos pos, BlockState state) {
        if (!state.hasProperty(PART)) return null;
        return level.getBlockEntity(pos.below(state.getValue(PART))) instanceof GardenClocheBlockEntity cloche ? cloche : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        GardenClocheBlockEntity cloche = master(level, pos, state);
        if (cloche == null) return InteractionResult.PASS;
        if (!level.isClientSide()) player.openMenu(cloche);
        return InteractionResult.SUCCESS;
    }

    /** Os três andares são cheios; o desenho é todo da block entity. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    /** A luz passa ({@code setLightOpacity(0)} do IE): a planta lá dentro não fica no escuro. */
    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new GardenClocheBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(PART) != 0) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (!(entity instanceof GardenClocheBlockEntity cloche)) return;
            if (tickLevel.isClientSide()) cloche.clientTick();
            else cloche.serverTick();
        };
    }
}
