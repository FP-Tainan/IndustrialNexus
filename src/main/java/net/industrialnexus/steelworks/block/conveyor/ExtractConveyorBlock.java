package net.industrialnexus.steelworks.block.conveyor;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Esteira extratora ({@code ExtractConveyor} do IE): uma esteira comum com um braço que puxa itens do inventário de
 * trás (ou de um lado, pelo martelo agachado), um por vez, e os põe parados no meio da correia; a cada segundo, até 1,
 * 2, 4, 8 ou 16 itens de uma vez (a chave de fenda troca). Com sinal de redstone, não puxa — mas a correia anda.
 *
 * <p>O braço entra no bloco vizinho até onde a forma dele deixa um vão (o baú, 1 px), no máximo 4 px; no IE isso é
 * medido a cada desenho, aqui fica no estado ({@code extension}, em pixels), refeito quando o vizinho muda.
 */
public class ExtractConveyorBlock extends ConveyorBlock implements EntityBlock {
    /** {@code relativeExtractDir}: de onde puxa, relativo à frente — atrás (180), à direita (90) ou à esquerda (270). */
    public static final EnumProperty<Rotation> EXTRACT = EnumProperty.create("extract", Rotation.class, r -> r != Rotation.NONE);
    /** {@code getCurrentExtension}, em pixels. */
    public static final IntegerProperty EXTENSION = IntegerProperty.create("extension", 0, 4);

    public ExtractConveyorBlock(Properties properties) {
        super(Kind.EXTRACT, properties);
        registerDefaultState(defaultBlockState().setValue(EXTRACT, Rotation.CLOCKWISE_180).setValue(EXTENSION, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(EXTRACT, EXTENSION);
    }

    public static Direction extractDirection(BlockState state) {
        return state.getValue(EXTRACT).rotate(state.getValue(FACING));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : refresh(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return refresh(state, level, pos);
    }

    /** Posta por estrutura ou comando, sem passar pela colocação: o braço e as paredes se acertam na hora. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide()) return;
        BlockState refreshed = refresh(state, level, pos);
        if (refreshed != state) level.setBlock(pos, refreshed, Block.UPDATE_CLIENTS);
    }

    /** Paredes (nenhuma do lado do braço) e o quanto o braço entra no vizinho. */
    @Override
    public BlockState refresh(BlockState state, LevelReader level, BlockPos pos) {
        return withWalls(state, level, pos).setValue(EXTENSION, extension(level, pos, extractDirection(state)));
    }

    /**
     * {@code getExtensionIntoBlock}: com um inventário ao lado do braço, o vão entre a face encostada e a forma dele, até
     * 4 px (a conta do IE junta a forma com um anel que sempre existe, então nenhum vizinho é recusado).
     */
    static int extension(BlockGetter level, BlockPos pos, Direction side) {
        BlockPos neighbor = pos.relative(side);
        BlockState connected = level.getBlockState(neighbor);
        if (connected.isAir() || !(level instanceof Level world) || ItemStorage.SIDED.find(world, neighbor, side.getOpposite()) == null) return 0;
        VoxelShape shape = connected.getShape(level, neighbor);
        if (shape.isEmpty()) return 0;
        AABB box = shape.bounds();
        double extend = switch (side) {
            case NORTH -> 1.0 - box.maxZ;
            case SOUTH -> box.minZ;
            case WEST -> 1.0 - box.maxX;
            case EAST -> box.minX;
            default -> 0.0;
        };
        return (int) Math.round(Math.min(extend, 0.25) * 16);
    }

    // --- formas: a seleção inclui o braço ---

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double e = state.getValue(EXTENSION) / 16.0;
        VoxelShape arm = switch (extractDirection(state)) {
            case NORTH -> Shapes.box(0.0625, 0.125, -e, 0.9375, 0.75, 0.375 - e);
            case SOUTH -> Shapes.box(0.0625, 0.125, 0.625 + e, 0.9375, 0.75, 1.0 + e);
            case WEST -> Shapes.box(-e, 0.125, 0.0625, 0.375 - e, 0.75, 0.9375);
            case EAST -> Shapes.box(0.625 + e, 0.125, 0.0625, 1.0 + e, 0.75, 0.9375);
            default -> Shapes.empty();
        };
        return Shapes.or(super.getShape(state, level, pos, context), arm);
    }

    // --- a extração ---

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExtractConveyorBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof ExtractConveyorBlockEntity extractor) extractor.serverTick(tickState);
        };
    }

    /** A chave de fenda troca quantos itens por vez. */
    public static void registerScrewdriver() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(SWItems.SCREWDRIVER.get())) return InteractionResult.PASS;
            if (!(level.getBlockEntity(hit.getBlockPos()) instanceof ExtractConveyorBlockEntity extractor)) return InteractionResult.PASS;
            if (level instanceof ServerLevel) {
                int size = extractor.cycleSize();
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.conveyor.stack_size", size));
            }
            return InteractionResult.SUCCESS;
        });
    }
}
