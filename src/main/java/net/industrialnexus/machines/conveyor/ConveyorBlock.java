package net.industrialnexus.machines.conveyor;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.machines.menu.ConveyorMenuData;
import net.industrialnexus.machines.menu.ConveyorUpgradeMenu;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Esteira ({@code BlockConveyor}): empurra entidades para a frente a 0,2 bloco por tick (0,4 com pó de pedra
 * luminosa), centralizando no meio. Vira rampa de subida quando tem outra esteira um bloco acima na frente e de descida
 * quando é atrás (decidido ao colocar). Plástico deixa os itens grudados (ninguém pega). A cor vem do item.
 * Com a mão vazia, clique perto de um upgrade abre a GUI dele; agachado, tira o upgrade.
 */
public class ConveyorBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<ConveyorType> TYPE = EnumProperty.create("type", ConveyorType.class);
    public static final BooleanProperty FAST = BooleanProperty.create("fast");
    public static final EnumProperty<ConveyorSides> SIDES = EnumProperty.create("sides", ConveyorSides.class);

    private static final VoxelShape FLAT_SHAPE = Block.box(0, 0, 0, 16, 1, 16);
    private static final Map<Direction, VoxelShape> RAMPS = new EnumMap<>(Direction.class);

    static {
        for (Direction direction : Direction.Plane.HORIZONTAL) RAMPS.put(direction, ramp(direction));
    }

    public ConveyorBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TYPE, ConveyorType.FLAT)
                .setValue(FAST, false).setValue(SIDES, ConveyorSides.NONE));
    }

    /** Degraus subindo na direção {@code rising}, como a colisão de escada do original. */
    private static VoxelShape ramp(Direction rising) {
        VoxelShape shape = FLAT_SHAPE;
        for (int step = 1; step <= 9; step++) {
            double depth = 1.0 - step * 0.1;
            double height = 1.0 - depth;
            shape = Shapes.or(shape, switch (rising) {
                case NORTH -> Shapes.box(0, 0, 0, 1, height, depth);
                case SOUTH -> Shapes.box(0, 0, 1 - depth, 1, height, 1);
                case WEST -> Shapes.box(0, 0, 0, depth, height, 1);
                default -> Shapes.box(1 - depth, 0, 0, 1, height, 1);
            });
        }
        return shape;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TYPE, FAST, SIDES);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        ConveyorType type = state.getValue(TYPE);
        if (type == ConveyorType.FLAT) return FLAT_SHAPE;
        Direction facing = state.getValue(FACING);
        return RAMPS.get(type == ConveyorType.UP ? facing : facing.getOpposite());
    }

    public static boolean isConveyor(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof ConveyorBlock;
    }

    /** Rampa de subida com esteira acima na frente, de descida com esteira acima atrás. */
    public static ConveyorType computeType(BlockGetter level, BlockPos pos, Direction facing, ConveyorType fallback) {
        if (isConveyor(level, pos.above().relative(facing))) return ConveyorType.UP;
        if (isConveyor(level, pos.above().relative(facing.getOpposite()))) return ConveyorType.DOWN;
        return fallback;
    }

    private static boolean feeds(BlockGetter level, BlockPos pos, Direction direction) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof ConveyorBlock && state.getValue(FACING) == direction;
    }

    /** Vem esteira daquele lado, no mesmo nível ou uma rampa subindo de baixo. */
    private static boolean fedFrom(BlockGetter level, BlockPos pos, Direction side) {
        Direction towards = side.getOpposite();
        return feeds(level, pos.relative(side), towards) || feeds(level, pos.relative(side).below(), towards);
    }

    public static ConveyorSides computeSides(BlockGetter level, BlockPos pos, Direction facing) {
        boolean fromRight = fedFrom(level, pos, facing.getClockWise());
        boolean fromLeft = fedFrom(level, pos, facing.getCounterClockWise());
        if (fromRight && fromLeft) return ConveyorSides.BOTH;
        // com esteira empurrando por trás também, ela segue reta e só abre o trilho do lado
        boolean fromBack = fedFrom(level, pos, facing.getOpposite());
        if (fromRight) return fromBack ? ConveyorSides.RIGHT : ConveyorSides.CURVE_RIGHT;
        if (fromLeft) return fromBack ? ConveyorSides.LEFT : ConveyorSides.CURVE_LEFT;
        return ConveyorSides.NONE;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        // esteira não fica em cima de esteira
        if (isConveyor(level, pos.below())) return null;
        Direction facing = context.getHorizontalDirection();
        return defaultBlockState().setValue(FACING, facing)
                .setValue(TYPE, computeType(level, pos, facing, ConveyorType.FLAT))
                .setValue(SIDES, computeSides(level, pos, facing));
    }

    /** Quem está um bloco abaixo ao redor pode virar rampa por causa desta esteira. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos lower = pos.relative(direction).below();
            BlockState lowerState = level.getBlockState(lower);
            if (!(lowerState.getBlock() instanceof ConveyorBlock) || lowerState.getValue(TYPE) != ConveyorType.FLAT) continue;
            if (level.getBlockEntity(lower) instanceof ConveyorBlockEntity conveyor && conveyor.hasUpgrades()) continue;
            ConveyorType type = computeType(level, lower, lowerState.getValue(FACING), ConveyorType.FLAT);
            if (type != ConveyorType.FLAT) level.setBlockAndUpdate(lower, lowerState.setValue(TYPE, type));
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (!direction.getAxis().isHorizontal()) return state;
        return state.setValue(SIDES, computeSides(level, pos, state.getValue(FACING)));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        if (level.getBlockEntity(pos) instanceof ConveyorBlockEntity conveyor) conveyor.handleEntity(entity, state);
    }

    /** Região clicada: o centro da esteira é o lado {@code DOWN}, as bordas são os lados horizontais. */
    public static Direction regionAt(BlockHitResult hit, BlockPos pos) {
        double x = hit.getLocation().x - pos.getX() - 0.5;
        double z = hit.getLocation().z - pos.getZ() - 0.5;
        if (Math.abs(x) < 0.25 && Math.abs(z) < 0.25) return Direction.DOWN;
        if (Math.abs(x) > Math.abs(z)) return x > 0 ? Direction.EAST : Direction.WEST;
        return z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** O upgrade da região clicada ou, se não houver, o do centro ou da borda mais perto. */
    private static @Nullable ConveyorUpgrade upgradeAt(ConveyorBlockEntity conveyor, BlockHitResult hit, BlockPos pos) {
        Direction region = regionAt(hit, pos);
        ConveyorUpgrade upgrade = conveyor.upgrade(region);
        if (upgrade != null) return upgrade;
        if (region != Direction.DOWN) return conveyor.upgrade(Direction.DOWN);
        double x = hit.getLocation().x - pos.getX() - 0.5;
        double z = hit.getLocation().z - pos.getZ() - 0.5;
        Direction nearest = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.EAST : Direction.WEST) : (z > 0 ? Direction.SOUTH : Direction.NORTH);
        return conveyor.upgrade(nearest);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ConveyorBlockEntity conveyor)) return InteractionResult.PASS;
        ConveyorUpgrade upgrade = conveyor.upgrade(regionAt(hit, pos));
        if (upgrade != null && upgrade.activate(player, stack)) return InteractionResult.SUCCESS;
        if (stack.is(Items.GLOWSTONE_DUST) && !state.getValue(FAST)) {
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(FAST, true));
                stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(IMItems.PLASTIC.get()) && !conveyor.sticky()) {
            if (!level.isClientSide()) {
                conveyor.setSticky(true);
                stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        // com item na mão não abre GUI: deixa o item (um upgrade, por exemplo) agir
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ConveyorBlockEntity conveyor)) return InteractionResult.PASS;
        ConveyorUpgrade upgrade = upgradeAt(conveyor, hit, pos);
        if (upgrade == null) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) conveyor.removeUpgrade(upgrade.side(), true);
            return InteractionResult.SUCCESS;
        }
        if (!upgrade.hasGui()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            Direction side = upgrade.side();
            serverPlayer.openMenu(new ExtendedMenuProvider<ConveyorMenuData>() {
                @Override
                public ConveyorMenuData getScreenOpeningData(ServerPlayer opener) {
                    return new ConveyorMenuData(pos, side);
                }

                @Override
                public Component getDisplayName() {
                    return Component.translatable(upgrade.type().item().getDescriptionId());
                }

                @Override
                public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                    return new ConveyorUpgradeMenu(containerId, inventory, conveyor, side);
                }
            });
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof ConveyorBlockEntity conveyor ? conveyor.redstonePower() : 0;
    }

    /** Sinal forte só para o bloco de baixo, como no original. */
    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction == Direction.UP ? getSignal(state, level, pos, direction) : 0;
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConveyorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof ConveyorBlockEntity conveyor) conveyor.tick(tickLevel, pos, tickState);
        };
    }
}
