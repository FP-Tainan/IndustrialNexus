package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlockEntity;
import net.industrialnexus.steelworks.block.conveyor.VerticalConveyorBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A tampa da esteira posta. No IE ela entra nos quads do modelo do bloco ({@code IConveyorModelRender.modifyQuads}); aqui,
 * como o bloco da tampa pode ser qualquer vidro, ela é desenhada à parte, com as figuras do bloco da tampa. As paredes da
 * tampa seguem as da esteira; a divisora não tem paredes, só os cantos.
 */
public class ConveyorCoverRenderer implements BlockEntityRenderer<ConveyorBlockEntity, ConveyorCoverRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        Block cover = Blocks.AIR;
        Direction facing = Direction.NORTH;
        int slope;
        List<ConveyorCoverDrawing.Box> boxes = List.of();
    }

    public ConveyorCoverRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ConveyorBlockEntity conveyor, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(conveyor, state, crumbling);
        state.cover = conveyor.cover();
        BlockState block = conveyor.getBlockState();
        if (state.cover == Blocks.AIR || !(block.getBlock() instanceof ConveyorBlock belt)) {
            state.cover = Blocks.AIR;
            return;
        }
        state.facing = block.getValue(ConveyorBlock.FACING);
        boolean left = block.getValue(ConveyorBlock.WALL_LEFT), right = block.getValue(ConveyorBlock.WALL_RIGHT);
        if (belt instanceof VerticalConveyorBlock) {
            boolean bottom = block.getValue(VerticalConveyorBlock.BOTTOM);
            boolean straightInput = bottom && conveyor.getLevel() != null
                    && VerticalConveyorBlock.isInwardConveyor(conveyor.getLevel(), conveyor.getBlockPos(), state.facing.getOpposite());
            state.slope = 0;
            state.boxes = ConveyorCoverDrawing.vertical(bottom, straightInput, left, right);
        } else {
            state.slope = switch (block.getValue(ConveyorBlock.SLOPE)) {
                case UP -> 1;
                case DOWN -> -1;
                case HORIZONTAL -> 0;
            };
            boolean walls = belt.kind() != ConveyorBlock.Kind.SPLITTER;
            state.boxes = ConveyorCoverDrawing.flat(walls && left, walls && right);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.cover == Blocks.AIR) return;
        ConveyorCoverDrawing.submit(pose, collector, state.cover, state.facing, state.slope, state.boxes, state.lightCoords);
    }
}
