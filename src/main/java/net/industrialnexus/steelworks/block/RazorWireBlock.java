package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.RazorWireBlockEntity;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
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
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * O arame farpado do IE ({@code RazorWireBlock} e a parte de bloco do {@code RazorWireBlockEntity}): um rolo de arame
 * que se atravessa, mas devagar e cortando. Nas pontas de uma fileira apoiada no chão (ou empilhada sobre outra) sobe
 * um poste de madeira, que bloqueia. Só sai com o cortador; quem tenta de outro jeito se corta.
 */
public class RazorWireBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
    /** {@code FACING_HORIZONTAL}: o rolo corre na transversal de para onde o jogador olhava. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** {@code IEDamageSources.razorWire}: o corte de quem passa (a armadura conta). */
    public static final ResourceKey<DamageType> RAZOR_WIRE = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("razor_wire"));
    /** {@code IEDamageSources.razorShock}: o choque do arame energizado (atravessa a armadura). */
    public static final ResourceKey<DamageType> RAZOR_SHOCK = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("razor_shock"));
    /** {@code WirecutterItem.getDestroySpeed}: o cortador tira o arame com força 6. */
    private static final float CUTTER_SPEED = 6.0F;
    /** {@code getShape}: os postes de cada lado, por frente (0..3) e por quais postes há (esquerdo 1, direito 2). */
    private static final VoxelShape[][] WALLS = new VoxelShape[4][4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape left = Shapes.box(facing == Direction.SOUTH ? 0.8125 : 0.0, 0.0, facing == Direction.WEST ? 0.8125 : 0.0,
                    facing == Direction.NORTH ? 0.1875 : 1.0, 1.0, facing == Direction.EAST ? 0.1875 : 1.0);
            VoxelShape right = Shapes.box(facing == Direction.NORTH ? 0.8125 : 0.0, 0.0, facing == Direction.EAST ? 0.8125 : 0.0,
                    facing == Direction.SOUTH ? 0.1875 : 1.0, 1.0, facing == Direction.WEST ? 0.1875 : 1.0);
            VoxelShape[] shapes = WALLS[facing.get2DDataValue()];
            shapes[0] = Shapes.empty();
            shapes[1] = left;
            shapes[2] = right;
            shapes[3] = Shapes.or(left, right);
        }
    }

    public RazorWireBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    /** {@code PlacementLimitation.HORIZONTAL}: para onde o jogador olha. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    // ── vizinhança: chão, empilhado e postes ─────────────────────────────────────────────────

    /**
     * {@code renderWall}: há poste do lado esquerdo (ou direito) quando o vizinho desse lado não é arame farpado nem
     * tem a face voltada para cá cheia; sem o pedaço do mundo carregado, conta como poste.
     */
    public static boolean wall(BlockGetter level, BlockPos pos, Direction facing, boolean left) {
        Direction dir = left ? facing.getClockWise() : facing.getCounterClockWise();
        BlockPos neighbourPos = pos.relative(dir, -1);
        if (level instanceof LevelReader reader && !reader.hasChunkAt(neighbourPos)) return true;
        BlockState neighbour = level.getBlockState(neighbourPos);
        if (neighbour.getBlock() instanceof RazorWireBlock) return false;
        return !Block.isFaceFull(neighbour.getShape(level, neighbourPos), dir);
    }

    /** {@code isOnGround}: o bloco de baixo tem a face de cima cheia. */
    public static boolean onGround(BlockGetter level, BlockPos pos) {
        BlockPos down = pos.below();
        return Block.isFaceFull(level.getBlockState(down).getShape(level, down), Direction.UP);
    }

    /** {@code isStacked}: em cima de outro arame farpado que está no chão. */
    public static boolean stacked(BlockGetter level, BlockPos pos) {
        BlockPos down = pos.below();
        return level.getBlockState(down).getBlock() instanceof RazorWireBlock && onGround(level, down);
    }

    // ── formas ───────────────────────────────────────────────────────────────────────────────

    /** {@code getCollisionShape}: só os postes bloqueiam, e só no chão ou empilhado; o arame se atravessa. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!onGround(level, pos) && !stacked(level, pos)) return Shapes.empty();
        Direction facing = state.getValue(FACING);
        int walls = (wall(level, pos, facing, true) ? 1 : 0) | (wall(level, pos, facing, false) ? 2 : 0);
        return WALLS[facing.get2DDataValue()][walls];
    }

    /** {@code onEntityCollision}: quem está dentro anda a um quinto e se corta. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        if (!(entity instanceof LivingEntity living)) return;
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x() / 5.0, motion.y(), motion.z() / 5.0);
        if (level instanceof ServerLevel server) applyDamage(server, living);
    }

    /** {@code applyDamage}: 1,5 de dano; 1 com botas ou calças; 0,5 com as duas. */
    public static void applyDamage(ServerLevel level, LivingEntity entity) {
        int protection = (entity.getItemBySlot(EquipmentSlot.FEET).isEmpty() ? 0 : 1) + (entity.getItemBySlot(EquipmentSlot.LEGS).isEmpty() ? 0 : 1);
        float damage = protection == 2 ? 0.5F : protection == 1 ? 1.0F : 1.5F;
        entity.hurtServer(level, level.damageSources().source(RAZOR_WIRE), damage);
    }

    /**
     * {@code digSpeedEvent} e {@code WirecutterItem}: sem o cortador na mão o arame não sai, e a cada tique de tentativa
     * há uma chance em quatro de se cortar; com ele, sai com força 6, como ferramenta certa. A serra circular com o disco
     * de desbaste também corta ({@code WIRECUTTER_DIG}), na conta normal do jogo.
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (net.industrialnexus.steelworks.item.BuzzsawItem.cutsWire(player.getMainHandItem())) return super.getDestroyProgress(state, player, level, pos);
        if (!player.getMainHandItem().is(CEItems.CUTTER.get())) {
            if (player.level() instanceof ServerLevel server && player.getRandom().nextInt(4) == 0) applyDamage(server, player);
            return 0.0F;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0F) return 0.0F;
        return player.getDestroySpeed(state) * CUTTER_SPEED / hardness / 30.0F;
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

    /** O cortador na mão (botão direito) tira os fios presos, como nos conectores. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CEItems.CUTTER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return ConnectorBlock.cutWires(stack, level, pos, player);
    }

    /**
     * O martelo ({@code IEEntityBlock.useItemOn}, {@code HORIZONTAL}) gira o rolo um quarto de volta; agachado, ou na
     * face de baixo, para o outro lado. Vai pelo evento de uso porque, agachado, o vanilla nem chama o bloco.
     */
    public static void registerHammer() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof RazorWireBlock)) return InteractionResult.PASS;
            if (level instanceof ServerLevel server) {
                Direction facing = state.getValue(FACING);
                Direction turned = player.isShiftKeyDown() != (hit.getDirection() == Direction.DOWN) ? facing.getCounterClockWise() : facing.getClockWise();
                level.setBlock(pos, state.setValue(FACING, turned), UPDATE_ALL);
                WireNetwork.get(server).reattach(pos);
            }
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RazorWireBlockEntity(pos, state);
    }
}
