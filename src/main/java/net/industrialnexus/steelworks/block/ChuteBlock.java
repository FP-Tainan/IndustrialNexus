package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.nexus.mixin.ItemEntityAccessor;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Calha de chapa ({@code ChuteBlock} e {@code ChuteBlockEntity} do IE): um cano de chapa em pé por onde cai o que couber
 * dentro — itens e bichos. Os itens que chegam ao fundo entram no inventário de baixo; canos, funis e esteiras põem itens
 * nela. Com o martelo agachado vira canto, que manda tudo para o lado da frente.
 *
 * <p>Sem entidade de bloco, como a esteira: o canto e as paredes ficam no estado. Uma parede some do lado em que entra
 * uma esteira ou outra calha de canto ({@code isInwardConveyor}).
 */
public class ChuteBlock extends Block implements SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty DIAGONAL = BooleanProperty.create("diagonal");
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final Map<Direction, BooleanProperty> WALLS = new EnumMap<>(Map.of(
            Direction.NORTH, NORTH, Direction.SOUTH, SOUTH, Direction.WEST, WEST, Direction.EAST, EAST));
    /** {@code DirectionUtils.BY_HORIZONTAL_INDEX}. */
    private static final Direction[] HORIZONTALS = { Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST };
    private static final Map<Direction, AABB> AABB_SIDES = new EnumMap<>(Map.of(
            Direction.NORTH, new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 0.0625),
            Direction.SOUTH, new AABB(0.0, 0.0, 0.9375, 1.0, 1.0, 1.0),
            Direction.WEST, new AABB(0.0, 0.0, 0.0, 0.0625, 1.0, 1.0),
            Direction.EAST, new AABB(0.9375, 0.0, 0.0, 1.0, 1.0, 1.0)));
    private static final AABB AABB_DOWN = new AABB(0.0, 0.0, 0.0, 1.0, 0.125, 1.0);
    private static final Map<Integer, VoxelShape> SHAPES = new HashMap<>();
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("chute"));
    /** Itens: duram 6.000 ticks no chão; caindo na calha, nunca passam dos últimos 1.200. */
    private static final int ITEM_LIFESPAN = 6000;
    /**
     * O que o IE guarda nos dados do bicho ({@code chutePos}, {@code chuteTime}, {@code chuteGlitched}): a última calha
     * de canto que o fez bater, quando, e quando ele ficou entalado numa parede.
     */
    private static final Map<Entity, Bonk> BONKS = new WeakHashMap<>();

    private static final class Bonk {
        long pos;
        long time = Long.MIN_VALUE / 2;
        long glitched = Long.MIN_VALUE / 2;
        boolean hasPos;
    }

    public ChuteBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DIAGONAL, false)
                .setValue(NORTH, true).setValue(SOUTH, true).setValue(WEST, true).setValue(EAST, true).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DIAGONAL, NORTH, SOUTH, WEST, EAST, WATERLOGGED);
    }

    // --- estado ---

    /** {@code PlacementLimitation.HORIZONTAL}: a frente é para onde o jogador olha. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
        return withWalls(state, context.getLevel(), context.getClickedPos());
    }

    /** As paredes: cada lado fica fechado, menos onde entra uma esteira ou uma calha de canto. */
    public static BlockState withWalls(BlockState state, BlockGetter level, BlockPos pos) {
        for (Map.Entry<Direction, BooleanProperty> wall : WALLS.entrySet()) {
            state = state.setValue(wall.getValue(), !isInwardConveyor(level, pos, wall.getKey()));
        }
        return state;
    }

    /**
     * {@code isInwardConveyor}: do lado {@code side} vem algo para dentro — uma esteira que aponta para a calha (plana ou
     * descendo), uma calha de canto virada para ela, ou, um abaixo, uma esteira subindo na direção dela.
     */
    public static boolean isInwardConveyor(BlockGetter level, BlockPos pos, Direction side) {
        BlockState next = level.getBlockState(pos.relative(side));
        if (next.getBlock() instanceof ConveyorBlock) {
            // a que leva para este lado entra, a não ser que também suba (a rampa de subida e a vertical passam por cima)
            boolean inputting = false;
            for (Direction out : ConveyorBlock.transportDirections(next)) {
                if (out == side.getOpposite()) inputting = true;
                else if (out == Direction.UP) {
                    inputting = false;
                    break;
                }
            }
            if (inputting) return true;
        } else if (next.getBlock() instanceof ChuteBlock) {
            return next.getValue(DIAGONAL) && next.getValue(FACING) == side.getOpposite();
        }
        BlockState below = level.getBlockState(pos.below().relative(side));
        if (!(below.getBlock() instanceof ConveyorBlock)) return false;
        List<Direction> out = ConveyorBlock.transportDirections(below);
        return out.contains(side.getOpposite()) && out.contains(Direction.UP);
    }

    /** Uma esteira mudou: as calhas que podem ter uma parede no caminho dela, ao lado e um acima, se refazem. */
    public static void refreshAround(Level level, BlockPos conveyor) {
        for (Direction side : HORIZONTALS) {
            for (BlockPos at : new BlockPos[]{conveyor.relative(side), conveyor.above().relative(side)}) {
                BlockState state = level.getBlockState(at);
                if (!(state.getBlock() instanceof ChuteBlock)) continue;
                BlockState walled = withWalls(state, level, at);
                if (walled != state) level.setBlock(at, walled, Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return withWalls(state, level, pos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState rotated = state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        for (Map.Entry<Direction, BooleanProperty> wall : WALLS.entrySet()) {
            rotated = rotated.setValue(WALLS.get(rotation.rotate(wall.getKey())), state.getValue(wall.getValue()));
        }
        return rotated;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        for (Map.Entry<Direction, BooleanProperty> wall : WALLS.entrySet()) {
            mirrored = mirrored.setValue(WALLS.get(mirror.mirror(wall.getKey())), state.getValue(wall.getValue()));
        }
        return mirrored;
    }

    // --- o martelo ---

    /** O giro do martelo ({@code IEEntityBlock.useItemOn}, caso {@code HORIZONTAL}): pela face de baixo, ao contrário. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CEItems.HAMMER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            Direction facing = state.getValue(FACING);
            Direction turned = hit.getDirection() == Direction.DOWN ? facing.getCounterClockWise() : facing.getClockWise();
            level.setBlock(pos, state.setValue(FACING, turned), Block.UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }

    /** O martelo agachado ({@code hammerUseSide}) troca entre reta e canto; vai pelo evento de uso, como na mesa giratória. */
    public static void registerHammer() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isSpectator() || !player.isShiftKeyDown() || !stack.is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (!(state.getBlock() instanceof ChuteBlock)) return InteractionResult.PASS;
            if (!level.isClientSide()) level.setBlock(hit.getBlockPos(), state.cycle(DIAGONAL), Block.UPDATE_ALL);
            return InteractionResult.SUCCESS;
        });
    }

    // --- formas ---

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    /** {@code BoundingBoxKey}: as paredes fechadas, um pilar onde duas abertas se encontram e, no canto, o fundo. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean diagonal = state.getValue(DIAGONAL);
        Direction facing = state.getValue(FACING);
        int key = diagonal ? 16 | facing.get2DDataValue() << 5 : 0;
        for (Direction side : HORIZONTALS) {
            if (diagonal ? side != facing : state.getValue(WALLS.get(side))) key |= 1 << side.get2DDataValue();
        }
        return SHAPES.computeIfAbsent(key, ChuteBlock::shape);
    }

    private static VoxelShape shape(int key) {
        VoxelShape shape = Shapes.empty();
        for (Direction side : HORIZONTALS) {
            if ((key & 1 << side.get2DDataValue()) != 0) shape = Shapes.or(shape, Shapes.create(AABB_SIDES.get(side)));
        }
        for (Direction sideA : HORIZONTALS) {
            Direction sideB = sideA.getClockWise();
            if ((key & 1 << sideA.get2DDataValue()) == 0 && (key & 1 << sideB.get2DDataValue()) == 0) {
                shape = Shapes.or(shape, Shapes.create(AABB_SIDES.get(sideA).intersect(AABB_SIDES.get(sideB))));
            }
        }
        if ((key & 16) != 0) shape = Shapes.or(shape, Shapes.create(AABB_DOWN));
        return shape;
    }

    // --- o que cai ({@code onEntityCollision}) ---

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        boolean diagonal = state.getValue(DIAGONAL);
        Direction facing = state.getValue(FACING);
        boolean contact;
        if (!diagonal) {
            contact = entity.getY() - pos.getY() <= 0.125;
        } else {
            contact = switch (facing) {
                case NORTH -> entity.getZ() - pos.getZ() <= 0.125;
                case SOUTH -> entity.getZ() - pos.getZ() >= 0.875;
                case WEST -> entity.getX() - pos.getX() <= 0.125;
                default -> entity.getX() - pos.getX() >= 0.875;
            };
        }
        if (diagonal && entity.getY() - pos.getY() <= 0.625) {
            BlockPos target = pos.relative(facing);
            BlockState targetState = level.getBlockState(target);
            if (targetState.getBlock() instanceof ChuteBlock && targetState.getValue(DIAGONAL)) return;
            long time = level.getGameTime();
            Bonk bonk = BONKS.computeIfAbsent(entity, e -> new Bonk());
            boolean prevent = bonk.hasPos && bonk.pos == pos.asLong() && time - bonk.time < 20L;
            boolean glitched = time - bonk.glitched < 1200L;
            if (!(entity.getBbWidth() > 0.75) && !(entity.getBbHeight() > 0.75)) {
                double motionY = entity.getDeltaMovement().y;
                if (motionY == 0.0) motionY = 0.015;
                entity.setDeltaMovement(facing.getStepX(), motionY, facing.getStepZ());
            } else {
                if (targetState.isSuffocating(level, target)) return;
                if (!glitched) {
                    Vec3 old = entity.position();
                    double y = entity.getBbHeight() > 1.0F ? pos.getY() + 0.125 : entity.getY();
                    entity.setPos(target.getX() + 0.5, y, target.getZ() + 0.5);
                    if (entity.isInWall()) {
                        entity.setPos(old.x, old.y, old.z);
                        bonk.glitched = time;
                    }
                }
            }
            if (!contact && !prevent && !glitched) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SOUND, SoundSource.BLOCKS,
                        0.6F + 0.4F * level.getRandom().nextFloat(), 0.5F + 0.5F * level.getRandom().nextFloat());
                bonk.pos = pos.asLong();
                bonk.time = time;
                bonk.hasPos = true;
            }
        }
        if (entity instanceof ItemEntity item) {
            item.setPickUpDelay(10);
            if (!contact) {
                if (item.getAge() > ITEM_LIFESPAN - 1200) ((ItemEntityAccessor) item).industrialnexus$setAge(ITEM_LIFESPAN - 1200);
            } else if (!level.isClientSide()) {
                BlockPos inventory = diagonal ? pos.relative(facing) : pos.below();
                // {@code isValidTargetInventory}: tem de ser bloco com entidade, e nem calha nem esteira descoberta
                BlockState destination = level.getBlockState(inventory);
                boolean conveyor = destination.getBlock() instanceof ConveyorBlock;
                if (level.getBlockEntity(inventory) != null && (!conveyor || destination.getValue(ConveyorBlock.COVERED))) {
                    ConveyorBlock.insertEntity(level, inventory, diagonal ? facing.getOpposite() : Direction.UP, item);
                }
            }
        }
    }

    /**
     * {@code ChuteInventoryHandler}: o que canos e funis põem na calha vira item parado no meio dela, e cai; aceita tudo
     * (uma pilha por vez).
     */
    public static Storage<ItemVariant> insertion(Level level, BlockPos pos) {
        return (InsertionOnlyStorage<ItemVariant>) (resource, maxAmount, transaction) -> {
            if (resource.isBlank() || maxAmount <= 0) return 0;
            int count = (int) Math.min(maxAmount, resource.toStack().getMaxStackSize());
            ItemStack stack = resource.toStack(count);
            transaction.addOuterCloseCallback(result -> {
                if (!result.wasCommitted()) return;
                ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
                item.setDeltaMovement(Vec3.ZERO);
                level.addFreshEntity(item);
                item.setPickUpDelay(10);
            });
            return count;
        };
    }
}
