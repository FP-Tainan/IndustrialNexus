package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.BreakerBlockEntity;
import net.industrialnexus.steelworks.item.WireCoilItem;
import net.industrialnexus.steelworks.wire.BreakerGeometry;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Disjuntores ({@code BreakerSwitchBlock} do IE): o de alavanca, que o jogador liga e desliga com a mão, e o de redstone,
 * que corta quando recebe sinal. Dois pontos de fio, ligados por dentro enquanto o disjuntor deixa passar. A frente
 * aponta para a parede em que está preso; o giro ({@code rotation} do IE, que lá fica no block entity) é estado aqui,
 * para o modelo e a forma sairem dele, e o martelo o muda.
 */
public class BreakerBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 3);
    private static final SoundEvent DIRE_SWITCH = SoundEvent.createVariableRangeEvent(Steelworks.id("dire_switch"));

    private final boolean redstone;
    private final VoxelShape[] shapes = new VoxelShape[6 * 4];

    public BreakerBlock(boolean redstone, Properties properties) {
        super(properties);
        this.redstone = redstone;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(ACTIVE, false).setValue(ROTATION, 0));
        // a caixa do IE: a alavanca numa placa pequena; o de redstone ocupa a casa quase toda
        Vec3 from = redstone ? new Vec3(0.0, 0.125, 0.0) : new Vec3(0.25, 0.1875, 0.0);
        Vec3 to = redstone ? new Vec3(1.0, 0.875, 1.0) : new Vec3(0.75, 0.8125, 0.5);
        for (Direction facing : Direction.values()) for (int rotation = 0; rotation < 4; rotation++) {
            this.shapes[facing.ordinal() * 4 + rotation] = Shapes.create(BreakerGeometry.box(facing, rotation, from, to));
        }
    }

    /** O de redstone ({@code RedstoneBreakerBlockEntity}): aceita alta tensão, é comandado por sinal e não emite nenhum. */
    public boolean redstone() {
        return this.redstone;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE, ROTATION);
    }

    /** {@code onDirectionalPlacement}: preso na face clicada; no chão ou no teto, o giro sai do quarto da face em que se clicou. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        Direction f = Direction.SOUTH;
        int sign = -1;
        if (side.getAxis() == Direction.Axis.Y) {
            Vec3 hit = context.getClickLocation().subtract(Vec3.atLowerCornerOf(context.getClickedPos()));
            double x = hit.x - 0.5, z = hit.z - 0.5;
            if (Math.max(Math.abs(x), Math.abs(z)) == Math.abs(x)) f = x < 0.0 ? Direction.WEST : Direction.EAST;
            else f = z < 0.0 ? Direction.NORTH : Direction.SOUTH;
            if (side == Direction.DOWN) {
                f = f.getOpposite();
                sign = 1;
            }
        }
        int rotation = Math.floorMod(Direction.NORTH.get2DDataValue() + sign * f.get2DDataValue(), 4);
        return defaultBlockState().setValue(FACING, side.getOpposite()).setValue(ROTATION, rotation);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes[state.getValue(FACING).ordinal() * 4 + state.getValue(ROTATION)];
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.is(CEItems.CUTTER.get())) return ConnectorBlock.cutWires(stack, level, pos, player);
        // o rolo vai para o item, que prende o fio
        if (stack.getItem() instanceof WireCoilItem) return InteractionResult.PASS;
        if (stack.is(CEItems.HAMMER.get())) {
            // {@code hammerUseSide}: um quarto de volta para trás, e os fios refazem a curva até as pontas novas
            if (level instanceof ServerLevel server) {
                level.setBlock(pos, state.setValue(ROTATION, (state.getValue(ROTATION) + 3) % 4), UPDATE_ALL);
                WireNetwork.get(server).reattach(pos);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** {@code interact} do de alavanca: liga ou desliga, com o estalo do IE; o de redstone não liga para a mão. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (this.redstone) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            setActive(level, pos, state, !state.getValue(ACTIVE));
            level.playSound(null, pos, DIRE_SWITCH, SoundSource.BLOCKS, 2.5F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Muda o estado, avisa os vizinhos ({@code notifyNeighbours}) e refaz a rede ({@code updateConductivity}). */
    public void setActive(Level level, BlockPos pos, BlockState state, boolean active) {
        level.setBlock(pos, state.setValue(ACTIVE, active), UPDATE_ALL);
        updateNeighbours(level, pos);
        CraftEnergyApi.markChanged(level, pos);
        // com fio de redstone dos dois lados, ligar ou desligar junta ou separa as duas redes
        if (level instanceof net.minecraft.server.level.ServerLevel server) net.industrialnexus.steelworks.wire.RedstoneWires.updateLater(server, pos);
    }

    private void updateNeighbours(Level level, BlockPos pos) {
        level.updateNeighborsAt(pos, this, null);
        for (Direction direction : Direction.values()) level.updateNeighborsAt(pos.relative(direction), this, null);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return !this.redstone;
    }

    /** O de alavanca ligado dá 15 para todos os lados ({@code getWeakRSOutput}). */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return !this.redstone && state.getValue(ACTIVE) ? 15 : 0;
    }

    /** E sinal forte só para o bloco em que está preso ({@code getStrongRSOutput}). */
    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return !this.redstone && state.getValue(ACTIVE) && direction.getOpposite() == state.getValue(FACING) ? 15 : 0;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) CraftEnergyApi.markChanged(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (!this.redstone && state.getValue(ACTIVE)) updateNeighbours(level, pos);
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
        return new BreakerBlockEntity(pos, state);
    }

    /** O de redstone olha o sinal a cada tique, como o {@code tickServer} do IE. */
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || !this.redstone) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            // ativo quer dizer sem sinal: ligado à redstone, corta
            boolean active = tickState.getValue(ACTIVE);
            if (tickLevel.hasNeighborSignal(pos) == active) setActive(tickLevel, pos, tickState, !active);
        };
    }
}
