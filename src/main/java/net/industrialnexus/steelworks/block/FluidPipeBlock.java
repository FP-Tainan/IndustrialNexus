package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.FluidPipeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Cano de fluido ({@code FluidPipeBlock}/{@code FluidPipeBlockEntity} do IE). Não guarda nada: o que entra por um lado
 * vai na mesma hora para os tanques ligados à rede de canos, repartido pelo que cada um aceita, até 50 mB por tanque de
 * cada vez. Cada lado liga sozinho a quem tem tanque; o martelo desliga (e religa) o lado clicado, nos dois canos.
 * O estado guarda o desenho de cada lado: nada, liso (cano reto seguindo outro igual) ou com flange.
 */
public class FluidPipeBlock extends Block implements EntityBlock {
    public enum Style implements StringRepresentable {
        NONE("none"), PLAIN("plain"), FLANGE("flange");

        private final String name;

        Style(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final Map<Direction, EnumProperty<Style>> SIDES = new EnumMap<>(Direction.class);

    static {
        for (Direction direction : Direction.values()) SIDES.put(direction, EnumProperty.create(direction.getSerializedName(), Style.class));
    }

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    public FluidPipeBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any();
        for (Direction direction : Direction.values()) state = state.setValue(SIDES.get(direction), Style.NONE);
        registerDefaultState(state);
        for (BlockState possible : this.stateDefinition.getPossibleStates()) this.shapes.put(possible, shape(possible));
    }

    public static Style style(BlockState state, Direction side) {
        return state.getValue(SIDES.get(side));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
    }

    /** {@code getBoxes} sem a vista do martelo: o miolo, um braço por ligação e a flange onde houver. */
    private static VoxelShape shape(BlockState state) {
        VoxelShape shape = Shapes.box(0.25, 0.25, 0.25, 0.75, 0.75, 0.75);
        for (Direction d : Direction.values()) {
            Style style = style(state, d);
            if (style == Style.NONE) continue;
            shape = Shapes.or(shape, Shapes.create(arm(d, 0.25)));
            if (style == Style.FLANGE) shape = Shapes.or(shape, Shapes.create(flange(d)));
        }
        return shape.optimize();
    }

    private static AABB arm(Direction d, double width) {
        int i = d.get3DDataValue();
        return new AABB(i == 4 ? 0 : i == 5 ? 1 - width : 0.25, i == 0 ? 0 : i == 1 ? 1 - width : 0.25, i == 2 ? 0 : i == 3 ? 1 - width : 0.25,
                i == 4 ? width : i == 5 ? 1 : 0.75, i == 0 ? width : i == 1 ? 1 : 0.75, i == 2 ? width : i == 3 ? 1 : 0.75);
    }

    private static AABB flange(Direction d) {
        int i = d.get3DDataValue();
        return new AABB(i == 4 ? 0 : i == 5 ? 0.875 : 0.125, i == 0 ? 0 : i == 1 ? 0.875 : 0.125, i == 2 ? 0 : i == 3 ? 0.875 : 0.125,
                i == 4 ? 0.125 : i == 5 ? 1 : 0.875, i == 0 ? 0.125 : i == 1 ? 1 : 0.875, i == 2 ? 0.125 : i == 3 ? 1 : 0.875);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return FluidPipeBlockEntity.connect(context.getLevel(), context.getClickedPos(), defaultBlockState(), null);
    }

    /** {@code onBEPlaced}: encostado num cano que desligou este lado, o novo também nasce desligado dele. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FluidPipeBlockEntity pipe) pipe.adoptNeighbours();
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FluidPipeBlockEntity pipe) pipe.refresh();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide()) return;
        FluidPipeBlockEntity.forgetNetworks(level);
        // posto sem a mão do jogador (comando, estrutura, prova): as ligações vêm no tique seguinte, já com a entidade
        if (!oldState.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof FluidPipeBlockEntity pipe) pipe.refresh();
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        FluidPipeBlockEntity.forgetNetworks(level);
    }

    /**
     * {@code hammerUseSide}: o martelo no braço de uma ligação desliga aquele lado; no miolo, o lado da face clicada (assim
     * se religa um lado desligado). O cano vizinho acompanha.
     */
    public static void registerHammer() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof FluidPipeBlock)) return InteractionResult.PASS;
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FluidPipeBlockEntity pipe) {
                Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(pos));
                Direction side = hit.getDirection();
                for (Direction d : Direction.values()) {
                    if (style(state, d) != Style.NONE && arm(d, 0.25).inflate(0.002).contains(local)) {
                        side = d;
                        break;
                    }
                }
                boolean on = pipe.toggleSide(side);
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.fluid_pipe." + (on ? "on" : "off")));
            }
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPipeBlockEntity(pos, state);
    }
}
