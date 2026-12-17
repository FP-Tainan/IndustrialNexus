package net.industrialnexus.storage.block;

import net.industrialnexus.storage.network.NetworkBlock;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Cabo de dados: liga blocos de rede que não estão encostados. Não leva energia nem itens por conta própria. Um
 * corante pinta o cabo (um balde de água limpa); cabos de cores diferentes não se ligam, e assim duas redes passam
 * lado a lado. Cabo sem cor liga com qualquer um.
 */
public class DataCableBlock extends Block implements NetworkBlock, net.minecraft.world.level.block.EntityBlock {
    private static final Map<Direction, VoxelShape> PANELS = new EnumMap<>(Direction.class);

    static {
        PANELS.put(Direction.NORTH, Block.box(0, 0, 0, 16, 16, 1));
        PANELS.put(Direction.SOUTH, Block.box(0, 0, 15, 16, 16, 16));
        PANELS.put(Direction.WEST, Block.box(0, 0, 0, 1, 16, 16));
        PANELS.put(Direction.EAST, Block.box(15, 0, 0, 16, 16, 16));
        PANELS.put(Direction.DOWN, Block.box(0, 0, 0, 16, 1, 16));
        PANELS.put(Direction.UP, Block.box(0, 15, 0, 16, 16, 16));
    }

    /** Todo cabo guarda as fachadas dele (vazio, na maioria). */
    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new net.industrialnexus.storage.block.entity.CableFacadesBlockEntity(pos, state);
    }

    /** As peças presas ao cabo rodam junto com ele. */
    @Override
    public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
            Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity host) host.tickParts();
        };
    }

    /**
     * Peças presas ao cabo. Clique numa peça: abre a tela dela (com a Chave de Quartzo, solta a peça). Clique no cabo
     * com um barramento, plano ou terminal na mão: prende a peça naquela face.
     */
    private InteractionResult useParts(ItemStack stack, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity host)) return null;
        Direction at = host.partAt(hit.getLocation());
        if (at != null) {
            if (!level.isClientSide()) {
                if (stack.getItem() instanceof net.industrialnexus.storage.item.QuartzWrenchItem) host.removePart(at);
                else if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) host.openPart(at, serverPlayer);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem item && net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.hostable(item.getBlock())) {
            Direction face = hit.getDirection();
            BlockState part = net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.partState(item.getBlock(), face);
            if (part == null || host.partState(face) != null || host.look(face) != null) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                host.attachPart(face, part);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        return null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult parts = useParts(ItemStack.EMPTY, level, pos, player, hit);
        return parts != null ? parts : InteractionResult.PASS;
    }

    /** Fachada na mão: cola na face clicada. Chave de quartzo numa face com fachada: tira e devolve. */
    private InteractionResult useFacade(ItemStack stack, Level level, BlockPos pos, Player player, Direction face) {
        if (!(level.getBlockEntity(pos) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity facades)) return null;
        if (stack.getItem() instanceof net.industrialnexus.buildcraft.transport.plug.FacadeItem) {
            if (facades.look(face) != null || facades.partState(face) != null) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                facades.attach(face, net.industrialnexus.buildcraft.transport.plug.FacadeItem.data(stack).state());
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.getItem() instanceof net.industrialnexus.storage.item.QuartzWrenchItem && facades.look(face) != null) {
            if (!level.isClientSide()) {
                BlockState look = facades.remove(face);
                if (look != null) Block.popResource(level, pos, net.industrialnexus.buildcraft.transport.plug.FacadeItem.stack(look, false));
            }
            return InteractionResult.SUCCESS;
        }
        return null;
    }
    public static final Map<Direction, BooleanProperty> CONNECTIONS = new EnumMap<>(Direction.class);
    public static final EnumProperty<CableColor> COLOR = EnumProperty.create("color", CableColor.class);
    private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);
    private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Direction.class);

    static {
        CONNECTIONS.put(Direction.NORTH, BlockStateProperties.NORTH);
        CONNECTIONS.put(Direction.EAST, BlockStateProperties.EAST);
        CONNECTIONS.put(Direction.SOUTH, BlockStateProperties.SOUTH);
        CONNECTIONS.put(Direction.WEST, BlockStateProperties.WEST);
        CONNECTIONS.put(Direction.UP, BlockStateProperties.UP);
        CONNECTIONS.put(Direction.DOWN, BlockStateProperties.DOWN);
        ARMS.put(Direction.NORTH, Block.box(5, 5, 0, 11, 11, 5));
        ARMS.put(Direction.SOUTH, Block.box(5, 5, 11, 11, 11, 16));
        ARMS.put(Direction.WEST, Block.box(0, 5, 5, 5, 11, 11));
        ARMS.put(Direction.EAST, Block.box(11, 5, 5, 16, 11, 11));
        ARMS.put(Direction.DOWN, Block.box(5, 0, 5, 11, 5, 11));
        ARMS.put(Direction.UP, Block.box(5, 11, 5, 11, 16, 11));
    }

    /** Canais do cabo fino e do coberto, e do denso. */
    public static final int CHANNELS = 8;
    public static final int DENSE_CHANNELS = 32;

    private final int channels;
    private final VoxelShape core;
    private final Map<Direction, VoxelShape> arms = new EnumMap<>(Direction.class);

    public DataCableBlock(Properties properties) {
        this(properties, CHANNELS, 5);
    }

    /** {@code channels}: quantos aparelhos o cabo leva até o controlador; {@code inset}: a folga até a borda do bloco. */
    public DataCableBlock(Properties properties, int channels, int inset) {
        super(properties);
        this.channels = channels;
        int lo = inset, hi = 16 - inset;
        this.core = Block.box(lo, lo, lo, hi, hi, hi);
        this.arms.put(Direction.NORTH, Block.box(lo, lo, 0, hi, hi, lo));
        this.arms.put(Direction.SOUTH, Block.box(lo, lo, hi, hi, hi, 16));
        this.arms.put(Direction.WEST, Block.box(0, lo, lo, lo, hi, hi));
        this.arms.put(Direction.EAST, Block.box(hi, lo, lo, 16, hi, hi));
        this.arms.put(Direction.DOWN, Block.box(lo, 0, lo, hi, lo, hi));
        this.arms.put(Direction.UP, Block.box(lo, hi, lo, hi, 16, hi));
        BlockState state = this.stateDefinition.any().setValue(COLOR, CableColor.NONE);
        for (BooleanProperty property : CONNECTIONS.values()) state = state.setValue(property, false);
        registerDefaultState(state);
    }

    @Override
    public boolean isDevice() {
        return false;
    }

    /** Quantos aparelhos este cabo leva até o controlador. */
    public int channels() {
        return this.channels;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH,
                BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN, COLOR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction direction : Direction.values()) {
            BlockState neighbor = context.getLevel().getBlockState(context.getClickedPos().relative(direction));
            state = state.setValue(CONNECTIONS.get(direction), linked(state, neighbor));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return state.setValue(CONNECTIONS.get(direction), linked(state, neighbor));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState.is(state.getBlock())) return;
        StorageNetworks.changed(level);
        // posto por comando ou estrutura, o cabo chega sem ligações: confere os vizinhos aqui também
        BlockState joined = state;
        for (Direction direction : Direction.values()) {
            joined = joined.setValue(CONNECTIONS.get(direction), linked(state, level.getBlockState(pos.relative(direction))));
        }
        if (joined != state) level.setBlock(pos, joined, Block.UPDATE_CLIENTS);
    }

    /** Dois blocos de rede vizinhos estão ligados? Só não estão se forem dois cabos de cores que não combinam. */
    public static boolean linked(BlockState one, BlockState other) {
        if (!(one.getBlock() instanceof NetworkBlock) || !(other.getBlock() instanceof NetworkBlock)) return false;
        // uma Chave de Rede desligada não liga com ninguém
        if (ToggleLinkBlock.closed(one) || ToggleLinkBlock.closed(other)) return false;
        if (one.getBlock() instanceof DataCableBlock && other.getBlock() instanceof DataCableBlock) {
            return one.getValue(COLOR).joins(other.getValue(COLOR));
        }
        return true;
    }

    /** Troca a cor do cabo e refaz as ligações dele; devolve falso se já era dessa cor. */
    public static boolean paint(Level level, BlockPos pos, CableColor color) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DataCableBlock) || state.getValue(COLOR) == color) return false;
        BlockState painted = state.setValue(COLOR, color);
        for (Direction direction : Direction.values()) {
            painted = painted.setValue(CONNECTIONS.get(direction), linked(painted, level.getBlockState(pos.relative(direction))));
        }
        level.setBlock(pos, painted, Block.UPDATE_ALL);
        StorageNetworks.changed(level);
        return true;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        InteractionResult parts = useParts(stack, level, pos, player, hit);
        if (parts != null) return parts;
        InteractionResult facade = useFacade(stack, level, pos, player, hit.getDirection());
        if (facade != null) return facade;
        DyeColor dye = stack.get(DataComponents.DYE);
        CableColor color = dye != null ? CableColor.of(dye) : stack.is(Items.WATER_BUCKET) ? CableColor.NONE : null;
        if (color == null || state.getValue(COLOR) == color) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            paint(level, pos, color);
            if (dye != null && !player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        StorageNetworks.changed(level);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = this.core;
        for (Map.Entry<Direction, BooleanProperty> entry : CONNECTIONS.entrySet()) {
            if (state.getValue(entry.getValue())) shape = Shapes.or(shape, this.arms.get(entry.getKey()));
        }
        if (level.getBlockEntity(pos) instanceof net.industrialnexus.storage.block.entity.CableFacadesBlockEntity facades && !facades.isEmpty()) {
            for (Direction face : Direction.values()) {
                if (facades.look(face) != null) shape = Shapes.or(shape, PANELS.get(face));
                if (facades.partState(face) != null) shape = Shapes.or(shape, PartShapes.plate(face));
            }
        }
        return shape;
    }
}
