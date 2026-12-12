package net.industrialnexus.steelworks.block.conveyor;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.nexus.mixin.ItemEntityAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Esteira ({@code ConveyorBlock}, {@code IConveyorBelt} e {@code ConveyorBase} do IE): leva o que está em cima — itens,
 * bichos, gente — para a frente e, no fim, põe os itens no inventário encostado ali. Plana ou em rampa (o martelo com
 * shift troca); as paredes somem do lado em que outra esteira entra.
 *
 * <p>Sem entidade de bloco: tudo fica no estado. O "entupida" do IE conta quem bateu na esteira nos últimos 10 ticks;
 * aqui conta os itens que estão em cima dela agora.
 */
public class ConveyorBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
    public enum Kind { BASIC, REDSTONE, DROPPER, VERTICAL, SPLITTER, EXTRACT }

    public enum Slope implements StringRepresentable {
        HORIZONTAL("horizontal"), UP("up"), DOWN("down");

        private final String name;

        Slope(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Slope> SLOPE = EnumProperty.create("slope", Slope.class);
    public static final BooleanProperty WALL_LEFT = BooleanProperty.create("wall_left");
    public static final BooleanProperty WALL_RIGHT = BooleanProperty.create("wall_right");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Na de redstone, o painel do lado direito (o martelo com shift o passa para o esquerdo). */
    public static final BooleanProperty PANEL_RIGHT = BooleanProperty.create("panel_right");
    /** Tingida: o topo dos trilhos e dos cantos leva a textura das faixas, na cor do bloco-entidade ({@code dyeColour}). */
    public static final BooleanProperty DYED = BooleanProperty.create("dyed");
    /** Coberta: tem tampa ({@code isCovered}); o bloco da tampa fica no bloco-entidade. Muda as formas. */
    public static final BooleanProperty COVERED = BooleanProperty.create("covered");

    protected static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 2, 16);
    private static final VoxelShape COVERED_FLAT = ConveyorCovers.flatCollision(FLAT);
    private static final VoxelShape HIGH = Block.box(0, 0, 0, 16, 18, 16);
    /** O painel da de redstone, pelo lado em que ele fica ({@code RedstoneConveyor.WALL_SHAPES}). */
    private static final Map<Direction, VoxelShape> PANEL = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(13.0, 2.0, 5.0, 16.0, 16.0, 14.5),
            Direction.SOUTH, Block.box(0.0, 2.0, 1.5, 3.0, 16.0, 11.0),
            Direction.WEST, Block.box(5.0, 2.0, 0.0, 14.5, 16.0, 3.0),
            Direction.EAST, Block.box(1.5, 2.0, 13.0, 11.0, 16.0, 16.0)));
    /** O que tem de estar livre embaixo da soltadora para o item cair ({@code DropConveyor.REQUIRED_SPACE}). */
    private static final VoxelShape DROP_SPACE = Shapes.box(0.25, 0.75, 0.25, 0.75, 1.0, 0.75);
    protected static final double SPEED = 1.15;
    /** Itens: duram 6.000 ticks no chão; andando na esteira, nunca passam dos últimos 1.200. */
    protected static final int ITEM_LIFESPAN = 6000;
    /** Quem já foi empurrado neste tick por outra esteira ({@code ConveyorHandler.markEntityAsHandled}). */
    private static final Map<Entity, Long> HANDLED = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    private final Kind kind;

    public ConveyorBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SLOPE, Slope.HORIZONTAL)
                .setValue(WALL_LEFT, true).setValue(WALL_RIGHT, true).setValue(POWERED, false).setValue(PANEL_RIGHT, true).setValue(DYED, false).setValue(COVERED, false));
    }

    public Kind kind() {
        return this.kind;
    }

    /** {@code acceptsCovers}: todas, menos a de redstone. */
    public boolean acceptsCovers() {
        return this.kind != Kind.REDSTONE;
    }

    /** Posta de um item com tampa: já nasce coberta (o bloco da tampa o bloco-entidade lê do item). */
    protected BlockState coverFromItem(BlockState state, BlockPlaceContext context) {
        return state.setValue(COVERED, acceptsCovers() && context.getItemInHand().has(net.industrialnexus.steelworks.registry.SWComponents.CONVEYOR_COVER.get()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SLOPE, WALL_LEFT, WALL_RIGHT, POWERED, PANEL_RIGHT, DYED, COVERED);
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConveyorBlockEntity(pos, state);
    }

    /**
     * {@code ConveyorBeltBlockEntity.interact}: a tinta pinta as faixas (sem gastar a tinta, como no IE); a mesma cor
     * de novo passa o clique adiante. Sem shift, um bloco que serve de tampa e não é a tampa de agora vira a tampa
     * (gasta um; a velha cai para o jogador) — {@code ConveyorBase.handleCoverInteraction}.
     */
    @Override
    protected net.minecraft.world.InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                              net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        net.minecraft.world.item.DyeColor dye = stack.get(net.minecraft.core.component.DataComponents.DYE);
        if (dye != null && level.getBlockEntity(pos) instanceof ConveyorBlockEntity conveyor) {
            if (conveyor.dye() == dye) return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide()) conveyor.setDye(dye);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        if (acceptsCovers() && !player.isShiftKeyDown() && !stack.isEmpty() && level.getBlockEntity(pos) instanceof ConveyorBlockEntity conveyor) {
            Block held = Block.byItem(stack.getItem());
            if (ConveyorCovers.isValid(held) && held != conveyor.cover()) {
                if (!level.isClientSide()) {
                    dropCover(level, conveyor, player);
                    conveyor.setCover(held);
                    stack.consume(1, player);
                }
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
        }
        return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Com shift e a mão vazia, a tampa sai e cai para o jogador. */
    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                                   net.minecraft.world.phys.BlockHitResult hit) {
        if (acceptsCovers() && player.isShiftKeyDown() && player.getMainHandItem().isEmpty()
                && level.getBlockEntity(pos) instanceof ConveyorBlockEntity conveyor && conveyor.cover() != net.minecraft.world.level.block.Blocks.AIR) {
            if (!level.isClientSide()) {
                dropCover(level, conveyor, player);
                conveyor.setCover(net.minecraft.world.level.block.Blocks.AIR);
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    /** {@code dropCover}: a tampa vai para o jogador, se o mundo larga o que se quebra; ele pode pegar na hora. */
    private static void dropCover(Level level, ConveyorBlockEntity conveyor, Player player) {
        if (conveyor.cover() == net.minecraft.world.level.block.Blocks.AIR || !(level instanceof net.minecraft.server.level.ServerLevel server)
                || !server.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS)) return;
        ItemEntity item = player.drop(new ItemStack(conveyor.cover()), false, net.minecraft.util.Prediction.SERVER_ONLY);
        if (item != null) item.setNoPickUpDelay();
    }

    // --- estado: frente, rampa, paredes, sinal ---

    /**
     * A frente é para onde o jogador olha. Como no IE ({@code ConveyorBlock.onIEBlockPlacedBy}), vira rampa de subida se
     * à frente e um acima há outra esteira que não vem de volta, e em cima está livre.
     */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection();
        BlockState state = defaultBlockState().setValue(FACING, facing);
        if (this.kind == Kind.BASIC || this.kind == Kind.DROPPER) {
            BlockState ahead = level.getBlockState(pos.relative(facing));
            BlockState aheadUp = level.getBlockState(pos.relative(facing).above());
            boolean aheadOk = !(ahead.getBlock() instanceof ConveyorBlock) || ahead.getValue(FACING) == facing.getOpposite();
            if (aheadOk && aheadUp.getBlock() instanceof ConveyorBlock && aheadUp.getValue(FACING) != facing.getOpposite()
                    && level.isEmptyBlock(pos.above())) {
                state = state.setValue(SLOPE, Slope.UP);
            }
        }
        return coverFromItem(withWalls(state.setValue(POWERED, level.hasNeighborSignal(pos)), level, pos), context);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return direction.getAxis().isHorizontal() ? withWalls(state, level, pos) : state;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
    }

    /** Paredes: na rampa sempre; na plana, só some do lado em que outra esteira entra; na de redstone, sempre do lado do painel. */
    public BlockState withWalls(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        boolean flat = state.getValue(SLOPE) == Slope.HORIZONTAL;
        boolean left = !flat || wall(level, pos, facing.getCounterClockWise());
        boolean right = !flat || wall(level, pos, facing.getClockWise());
        if (this.kind == Kind.REDSTONE) {
            if (state.getValue(PANEL_RIGHT)) right = true;
            else left = true;
        }
        if (this.kind == Kind.EXTRACT) {
            // a extratora não tem parede do lado do braço
            Direction arm = ExtractConveyorBlock.extractDirection(state);
            if (arm == facing.getCounterClockWise()) left = false;
            if (arm == facing.getClockWise()) right = false;
        }
        return state.setValue(WALL_LEFT, left).setValue(WALL_RIGHT, right);
    }

    /** O estado refeito pelos vizinhos depois de girar ou trocar algo: aqui, as paredes. */
    public BlockState refresh(BlockState state, LevelReader level, BlockPos pos) {
        return withWalls(state, level, pos);
    }

    /**
     * {@code ConveyorHandler.connectsToConveyor}: sem parede se a esteira do lado despeja nesta (e não sobe), ou se a
     * do lado, um abaixo, sobe para dentro desta.
     */
    static boolean wall(BlockGetter level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        if (neighbor.getBlock() instanceof ConveyorBlock) {
            boolean feeds = false;
            for (Direction out : transportDirections(neighbor)) {
                if (out == side.getOpposite()) feeds = true;
                else if (out == Direction.UP) feeds = false;
            }
            return !feeds;
        }
        BlockState below = level.getBlockState(pos.relative(side).below());
        if (!(below.getBlock() instanceof ConveyorBlock)) return true;
        int b = 0;
        for (Direction out : transportDirections(below)) if (out == side.getOpposite() || out == Direction.UP) b++;
        return b != 2;
    }

    /** {@code sigTransportDirections}: para onde a esteira leva (a vertical sobe e vai para a frente; a divisora, para os lados). */
    public static List<Direction> transportDirections(BlockState state) {
        Direction facing = state.getValue(FACING);
        if (state.getBlock() instanceof ConveyorBlock conveyor) {
            if (conveyor.kind == Kind.VERTICAL) return List.of(Direction.UP, facing);
            if (conveyor.kind == Kind.SPLITTER) return List.of(facing.getClockWise(), facing.getCounterClockWise());
        }
        return switch (state.getValue(SLOPE)) {
            case UP -> List.of(facing, Direction.UP);
            case DOWN -> List.of(facing, Direction.DOWN);
            case HORIZONTAL -> List.of(facing);
        };
    }

    /** A de redstone para com sinal; as outras andam sempre (a extratora, com sinal, só para de puxar). */
    public boolean isActive(BlockState state) {
        return this.kind != Kind.REDSTONE || !state.getValue(POWERED);
    }

    /** O martelo com shift: rampa (plana → sobe → desce) ou, na de redstone, o painel de lado. */
    public BlockState hammerShift(BlockState state, LevelReader level, BlockPos pos) {
        // a vertical e a divisora não mudam de direção ({@code changeConveyorDirection} devolve false)
        if (this.kind == Kind.VERTICAL || this.kind == Kind.SPLITTER) return state;
        if (this.kind == Kind.EXTRACT) {
            // na extratora, o braço: atrás → esquerda → direita → atrás ({@code relativeExtractDir}, pulando NONE)
            Rotation arm = state.getValue(ExtractConveyorBlock.EXTRACT);
            do arm = Rotation.values()[(arm.ordinal() + 1) % Rotation.values().length];
            while (arm == Rotation.NONE);
            return refresh(state.setValue(ExtractConveyorBlock.EXTRACT, arm), level, pos);
        }
        if (this.kind == Kind.REDSTONE) return withWalls(state.cycle(PANEL_RIGHT), level, pos);
        Slope next = switch (state.getValue(SLOPE)) {
            case HORIZONTAL -> Slope.UP;
            case UP -> Slope.DOWN;
            case DOWN -> Slope.HORIZONTAL;
        };
        return withWalls(state.setValue(SLOPE, next), level, pos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** As calhas ao lado e um acima veem se a esteira entra nelas ({@code ChuteBlockEntity.isInwardConveyor}). */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide()) {
            net.industrialnexus.steelworks.block.ChuteBlock.refreshAround(level, pos);
            VerticalConveyorBlock.refreshAbove(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        net.industrialnexus.steelworks.block.ChuteBlock.refreshAround(level, pos);
        VerticalConveyorBlock.refreshAbove(level, pos);
    }

    // --- formas ---

    /** Coberta, mira-se o bloco inteiro (deitada) ou as duas caixas da tampa (rampa) — {@code ConveyorBase.getSelectionShape}. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(COVERED)) {
            Slope slope = state.getValue(SLOPE);
            return slope == Slope.HORIZONTAL ? Shapes.block() : ConveyorCovers.sloped(state.getValue(FACING), slope == Slope.UP, false);
        }
        VoxelShape shape = state.getValue(SLOPE) == Slope.HORIZONTAL ? FLAT : HIGH;
        if (this.kind == Kind.REDSTONE) {
            Direction facing = state.getValue(FACING);
            shape = Shapes.joinUnoptimized(shape, PANEL.get(state.getValue(PANEL_RIGHT) ? facing : facing.getOpposite()), BooleanOp.OR);
        }
        return shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(COVERED)) return FLAT;
        Slope slope = state.getValue(SLOPE);
        return slope == Slope.HORIZONTAL ? COVERED_FLAT : ConveyorCovers.sloped(state.getValue(FACING), slope == Slope.UP, true);
    }

    /** Coberta, o item que passa não pode ser pego por 10 tiques ({@code ConveyorBase.onEntityCollision}). */
    protected static void coverDelay(BlockState state, Entity entity) {
        if (state.getValue(COVERED) && entity instanceof ItemEntity item) item.setPickUpDelay(10);
    }

    // --- o transporte ({@code IConveyorBelt.onEntityCollision}) ---

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        coverDelay(state, entity);
        if (!isActive(state) || !entity.isAlive()) return;
        if (entity instanceof Player player && (player.isShiftKeyDown() || player.getAbilities().flying)) return;
        flatCollision(state, level, pos, entity);
    }

    /** {@code IConveyorBelt.onEntityCollision}, depois das checagens de ativa, viva e jogador. */
    protected void flatCollision(BlockState state, Level level, BlockPos pos, Entity entity) {
        Slope slope = state.getValue(SLOPE);
        double heightLimit = slope == Slope.HORIZONTAL ? 0.25 : 1.0;
        double relativeHeight = entity.getY() - pos.getY();
        if (relativeHeight < 0.0 || relativeHeight >= heightLimit) return;
        long now = level.getGameTime();
        boolean handledBefore = markHandled(entity, now);
        boolean outputBlocked = isOutputBlocked(level, pos, state);
        Vec3 push = direction(state, pos, entity, outputBlocked);
        if (entity.fallDistance < 3.0) entity.resetFallDistance();
        if (outputBlocked) {
            push = new Vec3(handledBefore ? entity.getDeltaMovement().x : 0.0, push.y, handledBefore ? entity.getDeltaMovement().z : 0.0);
        }
        entity.setDeltaMovement(push);
        Direction facing = state.getValue(FACING);
        BlockPos next = pos.relative(facing);
        double distX = Math.abs(next.getX() + 0.5 - entity.getX());
        double distZ = Math.abs(next.getZ() + 0.5 - entity.getZ());
        boolean contact = facing.getAxis() == Direction.Axis.Z ? distZ < 0.9 : distX < 0.9;
        BlockPos upPos = next.above();
        if (contact && slope == Slope.UP && !Block.isFaceFull(level.getBlockState(upPos).getShape(level, upPos), Direction.DOWN)) {
            double move = 0.4;
            entity.setPos(entity.getX() + move * facing.getStepX(), entity.getY() + move, entity.getZ() + move * facing.getStepZ());
        }
        if (entity instanceof ItemEntity item && entity.tickCount > 1) {
            if (!contact) {
                if (item.getAge() > ITEM_LIFESPAN - 1200 && !outputBlocked) {
                    ((ItemEntityAccessor) item).industrialnexus$setAge(ITEM_LIFESPAN - 1200);
                }
            } else if (!level.isClientSide()) {
                handleInsertion(state, level, pos, item, distX, distZ);
            }
        }
    }

    /** {@code ConveyorHandler.markEntityAsHandled}: devolve se outra esteira já empurrou quem neste tique. */
    protected static boolean markHandled(Entity entity, long now) {
        Long last = HANDLED.put(entity, now);
        return last != null && last == now;
    }

    /** {@code IConveyorBelt.getDirection}: para a frente, puxando para o meio; na rampa, sobe ou desce junto. */
    protected Vec3 direction(BlockState state, BlockPos pos, Entity entity, boolean outputBlocked) {
        Direction facing = state.getValue(FACING);
        Slope slope = state.getValue(SLOPE);
        double vX = 0.1 * SPEED * facing.getStepX();
        double vY = entity.getDeltaMovement().y;
        double vZ = 0.1 * SPEED * facing.getStepZ();
        if (facing.getAxis() == Direction.Axis.X) {
            if (entity.getZ() > pos.getZ() + 0.55) vZ = -0.1 * SPEED;
            else if (entity.getZ() < pos.getZ() + 0.45) vZ = 0.1 * SPEED;
        } else {
            if (entity.getX() > pos.getX() + 0.55) vX = -0.1 * SPEED;
            else if (entity.getX() < pos.getX() + 0.45) vX = 0.1 * SPEED;
        }
        if (slope != Slope.HORIZONTAL) {
            Vec3 center = entity.position().subtract(pos.getX(), pos.getY(), pos.getZ()).subtract(0.5 + vX, 0.5, 0.5 + vZ);
            double along = center.x * facing.getStepX() + center.z * facing.getStepZ();
            double maxUnder = along + entity.getBbWidth() / 2.0 + 0.125;
            if (slope == Slope.DOWN) maxUnder = -maxUnder;
            if (slope == Slope.UP) {
                if (maxUnder > center.y || !outputBlocked) vY = 0.17 * SPEED;
            } else {
                vY = Math.signum(maxUnder - center.y) * 0.07 * SPEED;
            }
            entity.setOnGround(false);
        }
        return new Vec3(vX, vY, vZ);
    }

    /** Onde fica o inventário (ou a esteira) que recebe: à frente, um acima ou abaixo na rampa. */
    private static BlockPos outputPos(BlockState state, BlockPos pos) {
        int dy = switch (state.getValue(SLOPE)) {
            case UP -> 1;
            case DOWN -> -1;
            case HORIZONTAL -> 0;
        };
        return pos.relative(state.getValue(FACING)).above(dy);
    }

    /** {@code IConveyorBelt.isOutputBlocked}: a esteira seguinte (no nível ou um abaixo/acima) está entupida. */
    protected boolean isOutputBlocked(Level level, BlockPos pos, BlockState state) {
        BlockPos out = outputPos(state, pos);
        BlockPos alternative = state.getValue(SLOPE) == Slope.DOWN ? out.above() : out.below();
        for (BlockPos candidate : List.of(out, alternative)) {
            if (!level.isLoaded(candidate)) return true;
            if (level.getBlockState(candidate).getBlock() instanceof ConveyorBlock) return isBlocked(level, candidate);
        }
        return false;
    }

    /** Entupida: mais de dois itens em cima. */
    public static boolean isBlocked(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).setMaxY(pos.getY() + 1.0), Entity::isAlive).size() > 2;
    }

    /** {@code IConveyorBelt.handleInsertion}; a soltadora, sem sinal, larga o item no meio para baixo ({@code DropConveyor}). */
    protected void handleInsertion(BlockState state, Level level, BlockPos pos, ItemEntity item, double distX, double distZ) {
        Direction facing = state.getValue(FACING);
        if (this.kind == Kind.DROPPER && !state.getValue(POWERED)) {
            BlockPos below = pos.below();
            double fromCenter = Math.abs(facing.getAxis() == Direction.Axis.Z ? pos.getZ() + 0.5 - item.getZ() : pos.getX() + 0.5 - item.getX());
            boolean contact = fromCenter < 0.2;
            boolean conveyorBelow = level.getBlockState(below).getBlock() instanceof ConveyorBlock;
            if (contact && !conveyorBelow) insertEntity(level, below, Direction.UP, item);
            if (item.isAlive() && contact && (conveyorBelow || openBelow(level, below))) {
                item.setDeltaMovement(0.0, item.getDeltaMovement().y, 0.0);
                item.setPos(pos.getX() + 0.5, pos.getY() - 0.5, pos.getZ() + 0.5);
                return;
            }
        }
        BlockPos out = outputPos(state, pos);
        boolean contact = (facing.getAxis() == Direction.Axis.Z ? distZ : distX) < 0.7;
        if (contact && !(level.getBlockState(out).getBlock() instanceof ConveyorBlock)) insertEntity(level, out, facing.getOpposite(), item);
    }

    private static boolean openBelow(Level level, BlockPos below) {
        if (ItemStorage.SIDED.find(level, below, Direction.UP) != null) return false;
        return !Shapes.joinIsNotEmpty(DROP_SPACE, level.getBlockState(below).getCollisionShape(level, below), BooleanOp.AND);
    }

    /** {@code ItemUtils.tryInsertEntity}: põe o que der do item no inventário; o resto fica no chão. */
    public static void insertEntity(Level level, BlockPos target, Direction side, ItemEntity item) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, target, side);
        if (storage == null) return;
        ItemStack stack = item.getItem();
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
            if (inserted <= 0) return;
            transaction.commit();
            ItemStack rest = stack.copy();
            rest.shrink((int) inserted);
            if (rest.isEmpty()) item.discard();
            else item.setItem(rest);
        }
    }

    /**
     * O que canos, funis e máquinas põem na esteira vira item em cima dela, parado no meio
     * ({@code ConveyorInventoryHandler}); entupida, não aceita.
     */
    public static Storage<ItemVariant> insertion(Level level, BlockPos pos) {
        return (InsertionOnlyStorage<ItemVariant>) (resource, maxAmount, transaction) -> {
            if (resource.isBlank() || maxAmount <= 0 || isBlocked(level, pos)) return 0;
            int count = (int) Math.min(maxAmount, resource.toStack().getMaxStackSize());
            ItemStack stack = resource.toStack(count);
            transaction.addOuterCloseCallback(result -> {
                if (!result.wasCommitted()) return;
                ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.1875, pos.getZ() + 0.5, stack);
                item.setDeltaMovement(Vec3.ZERO);
                // {@code onItemDeployed}: na coberta, ninguém pega o item na hora
                BlockState there = level.getBlockState(pos);
                if (there.hasProperty(COVERED) && there.getValue(COVERED)) item.setPickUpDelay(10);
                level.addFreshEntity(item);
            });
            return count;
        };
    }
}
