package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.block.entity.StoneMultiblockBlockEntity;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Parte de uma estrutura de pedra formada ({@code NonMirrorableWithActiveBlock}): cada casa da caixa é este bloco,
 * com o índice da casa, a direção da frente e se está acesa. Só a casa do mestre tem block entity; clicar em qualquer
 * casa abre a tela dele, e quebrar uma desmonta tudo de volta em tijolos.
 */
public class StoneMultiblockBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    /** O número de casas muda de estrutura para estrutura; passa por aqui durante a construção do bloco. */
    private static final ThreadLocal<IntegerProperty> NEXT_PART = new ThreadLocal<>();

    private final IntegerProperty part;
    private final Supplier<StoneMultiblock> structure;
    private final BiFunction<BlockPos, BlockState, ? extends StoneMultiblockBlockEntity> blockEntity;
    /** Forma de cada casa, pela posição local; nulo para cubos inteiros. */
    private final @Nullable Function<BlockPos, VoxelShape> shape;
    /** Desenhado pelo renderizador do mestre (malha com rampas, que não cabe num modelo de blocos). */
    private final boolean drawnByRenderer;
    /** As formas já giradas, por estado. */
    private final Map<BlockState, VoxelShape> shapes = new ConcurrentHashMap<>();

    public static Function<Properties, StoneMultiblockBlock> factory(int parts, Supplier<StoneMultiblock> structure,
                                                                    BiFunction<BlockPos, BlockState, ? extends StoneMultiblockBlockEntity> blockEntity) {
        return factory(parts, structure, blockEntity, null, false);
    }

    public static Function<Properties, StoneMultiblockBlock> factory(int parts, Supplier<StoneMultiblock> structure,
                                                                    BiFunction<BlockPos, BlockState, ? extends StoneMultiblockBlockEntity> blockEntity,
                                                                    @Nullable Function<BlockPos, VoxelShape> shape, boolean drawnByRenderer) {
        return properties -> {
            NEXT_PART.set(IntegerProperty.create("part", 0, parts - 1));
            try {
                return new StoneMultiblockBlock(properties, structure, blockEntity, shape, drawnByRenderer);
            } finally {
                NEXT_PART.remove();
            }
        };
    }

    private StoneMultiblockBlock(Properties properties, Supplier<StoneMultiblock> structure,
                                 BiFunction<BlockPos, BlockState, ? extends StoneMultiblockBlockEntity> blockEntity,
                                 @Nullable Function<BlockPos, VoxelShape> shape, boolean drawnByRenderer) {
        super(properties);
        this.part = NEXT_PART.get();
        this.structure = structure;
        this.blockEntity = blockEntity;
        this.shape = shape;
        this.drawnByRenderer = drawnByRenderer;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false).setValue(this.part, 0));
    }

    public IntegerProperty part() {
        return this.part;
    }

    /** A casa local (no molde) desta parte. */
    public BlockPos local(BlockState state) {
        return structure().local(state.getValue(part()));
    }

    public StoneMultiblock structure() {
        return this.structure.get();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE, NEXT_PART.get());
    }

    private boolean isMaster(BlockState state) {
        return state.getValue(this.part) == structure().masterIndex();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isMaster(state) ? this.blockEntity.apply(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!isMaster(state)) return null;
        if (level.isClientSide()) {
            return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
                if (entity instanceof StoneMultiblockBlockEntity machine) machine.clientTick();
            };
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof StoneMultiblockBlockEntity machine) machine.serverTick();
        };
    }

    /** O block entity do mestre desta parte, se a estrutura ainda estiver inteira. */
    public @Nullable StoneMultiblockBlockEntity master(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(structure().masterOf(pos, state)) instanceof StoneMultiblockBlockEntity machine ? machine : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        StoneMultiblockBlockEntity machine = master(level, pos, state);
        if (machine == null || !machine.hasMenu()) return InteractionResult.PASS;
        machine.clicked(pos);
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(machine);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        StoneMultiblockBlockEntity machine = master(level, pos, state);
        return machine != null ? machine.useItem(player, hand, local(state)) : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** O comparador lê o mestre, casa por casa (o tanque de chapa e o silo dão o nível por camada). */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        StoneMultiblockBlockEntity machine = master(level, pos, state);
        return machine != null ? machine.comparator(local(state)) : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        structure().disassemble(level, pos, state);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        Block original = structure().expected(structure().local(state.getValue(this.part)));
        return new ItemStack(original != null ? original : structure().brick());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (this.shape == null) return Shapes.block();
        return this.shapes.computeIfAbsent(state, s -> StoneMultiblock.rotate(this.shape.apply(structure().local(s.getValue(this.part))),
                s.getValue(FACING)));
    }

    /** O mestre decide o que acontece com quem entra numa casa (o britador puxa itens e fere bichos). */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        if (level.isClientSide()) return;
        StoneMultiblockBlockEntity machine = master(level, pos, state);
        if (machine != null) machine.onEntityInside(local(state), entity);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return this.drawnByRenderer ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }
}
