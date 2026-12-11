package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.steelworks.block.entity.StripCurtainBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Cortina de tiras ({@code StripCurtainBlock} e {@code StripCurtainBlockEntity} do IE): uma barra com tiras de tecido
 * penduradas, que não barra nem itens nem bichos. Presa na parede, as tiras descem para o bloco de baixo; presa no teto
 * (clicando a face de baixo de um bloco), ficam no meio do bloco. Quando algo passa, dá sinal de redstone; a chave de
 * fenda liga o sinal forte. Tinge-se como a armadura de couro.
 */
public class StripCurtainBlock extends Block implements EntityBlock {
    public static final BooleanProperty CEILING_ATTACHED = BooleanProperty.create("ceiling_attached");
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** {@code bounds}: a barra de cada parede (norte, sul, oeste, leste) e as do teto (eixo Z e eixo X). */
    private static final AABB[] BOUNDS = {
            new AABB(0.0, 0.0, 0.0, 1.0, 0.1875, 0.0625),
            new AABB(0.0, 0.0, 0.9375, 1.0, 0.1875, 1.0),
            new AABB(0.0, 0.0, 0.0, 0.0625, 0.1875, 1.0),
            new AABB(0.9375, 0.0, 0.0, 1.0, 0.1875, 1.0),
            new AABB(0.0, 0.8125, 0.46875, 1.0, 1.0, 0.53125),
            new AABB(0.46875, 0.8125, 0.0, 0.53125, 1.0, 1.0)
    };
    private static final VoxelShape[] SHAPES = java.util.Arrays.stream(BOUNDS).map(Shapes::create).toArray(VoxelShape[]::new);

    public StripCurtainBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(CEILING_ATTACHED, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CEILING_ATTACHED, FACING);
    }

    /** {@code HORIZONTAL}: o rumo de quem põe; presa no teto se a face clicada é a de baixo ({@code onDirectionalPlacement}). */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection())
                .setValue(CEILING_ATTACHED, context.getClickedFace() == Direction.DOWN);
    }

    /** O índice em {@link #BOUNDS}: no teto, pelo eixo; na parede, {@code (facing.ordinal() - 2) % 4}. */
    public static int boundsIndex(BlockState state) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(CEILING_ATTACHED)) return facing.getAxis() == Direction.Axis.Z ? 4 : 5;
        return (facing.ordinal() - 2) % 4;
    }

    /** {@code getEntityCollectionBox}: a barra, esticada 13 pixels para baixo — onde as tiras pendem. */
    public static AABB collectionBox(BlockState state, BlockPos pos) {
        AABB box = BOUNDS[boundsIndex(state)];
        return new AABB(box.minX, box.minY - 0.8125, box.minZ, box.maxX, box.maxY, box.maxZ).move(pos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[boundsIndex(state)];
    }

    /** No IE a colisão é a mesma forma ({@code IBlockBounds}): só a barra é dura. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[boundsIndex(state)];
    }

    /** {@code setLightOpacity(0)}: a luz passa. */
    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    /** {@code onEntityCollision}: presa no teto, quem encosta nas tiras liga o sinal na hora. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain) curtain.touched(entity);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain ? curtain.weakSignal(side) : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain ? curtain.strongSignal(side) : 0;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** {@code screwdriverUseSide}: a chave de fenda liga e desliga o sinal forte. */
    public static void registerScrewdriver() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(SWItems.SCREWDRIVER.get())) return InteractionResult.PASS;
            if (!(level.getBlockEntity(hit.getBlockPos()) instanceof StripCurtainBlockEntity curtain)) return InteractionResult.PASS;
            if (level instanceof ServerLevel) {
                boolean strong = curtain.toggleStrong();
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.strong_signal." + strong));
            }
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StripCurtainBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof StripCurtainBlockEntity curtain) curtain.serverTick();
        };
    }
}
