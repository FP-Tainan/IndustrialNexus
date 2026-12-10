package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Escada de metal ({@code MetalLadderBlock}). A simples é uma escada comum; a coberta vem dentro de um andaime, fica de
 * pé sozinha, vira de costas para quem a põe, e o martelo agachado abre ou fecha a frente; sem agachar, gira.
 */
public class MetalLadderBlock extends LadderBlock {
    public enum CoverType { NONE, ALUMINUM, STEEL }

    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    private static final Map<Direction, VoxelShape> FRAMES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> FRAMES_OPEN = new EnumMap<>(Direction.class);

    static {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VoxelShape frame = Shapes.empty();
            if (dir != Direction.NORTH) frame = Shapes.or(frame, Shapes.box(0.0, 0.0, 0.9375, 1.0, 1.0, 1.0));
            if (dir != Direction.EAST) frame = Shapes.or(frame, Shapes.box(0.0, 0.0, 0.0, 0.0625, 1.0, 1.0));
            if (dir != Direction.SOUTH) frame = Shapes.or(frame, Shapes.box(0.0, 0.0, 0.0, 1.0, 1.0, 0.0625));
            if (dir != Direction.WEST) frame = Shapes.or(frame, Shapes.box(0.9375, 0.0, 0.0, 1.0, 1.0, 1.0));
            FRAMES.put(dir, frame);
            FRAMES_OPEN.put(dir, dir.getAxis() == Direction.Axis.Z
                    ? Shapes.or(Shapes.box(0.9375, 0.0, 0.0, 1.0, 1.0, 1.0), Shapes.box(0.0, 0.0, 0.0, 0.0625, 1.0, 1.0))
                    : Shapes.or(Shapes.box(0.0, 0.0, 0.9375, 1.0, 1.0, 1.0), Shapes.box(0.0, 0.0, 0.0, 1.0, 1.0, 0.0625)));
        }
    }

    private final CoverType type;

    public MetalLadderBlock(CoverType type, Properties properties) {
        super(properties);
        this.type = type;
        registerDefaultState(defaultBlockState().setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape base = super.getShape(state, level, pos, context);
        if (this.type == CoverType.NONE) return base;
        Direction side = state.getValue(FACING);
        return Shapes.or(base, (state.getValue(OPEN) ? FRAMES_OPEN : FRAMES).get(side));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) return null;
        state = state.setValue(OPEN, false);
        return this.type == CoverType.NONE ? state : state.setValue(FACING, Direction.fromYRot(context.getRotation()).getOpposite());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return this.type != CoverType.NONE || super.canSurvive(state, level, pos);
    }

    /** {@code useHammer}; chamado pelo {@link DecoTools}, porque agachado o jogo pula o bloco e vai direto ao item. */
    public InteractionResult useHammer(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide()) {
            BlockState next = this.type != CoverType.NONE && player.isShiftKeyDown()
                    ? state.setValue(OPEN, !state.getValue(OPEN))
                    : state.rotate(Rotation.CLOCKWISE_90);
            level.setBlockAndUpdate(pos, next);
        }
        return InteractionResult.SUCCESS;
    }
}
