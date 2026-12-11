package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.block.ChargingStationBlock;
import net.industrialnexus.steelworks.block.entity.ChargingStationBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/** O item dentro da estação de carga, de pé atrás do vidro ({@code ChargingStationRenderer} do IE). */
public class ChargingStationRenderer implements BlockEntityRenderer<ChargingStationBlockEntity, ChargingStationRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        final ItemStackRenderState item = new ItemStackRenderState();
    }

    private static final net.minecraft.resources.Identifier TEXTURE = net.industrialnexus.steelworks.Steelworks.id("textures/block/steelworks/metal_device/charging_station.png");
    private final ItemModelResolver resolver;
    /** O topo em rampa da malha do IE (e as tampinhas das válvulas, levemente tortas), que o modelo de bloco não tem. */
    private final net.industrialnexus.steelworks.client.render.ObjMesh roof;

    public ChargingStationRenderer(BlockEntityRendererProvider.Context context) {
        this.resolver = context.itemModelResolver();
        this.roof = ObjMesh.load(net.industrialnexus.steelworks.Steelworks.id("models/steelworks/charging_station.obj")).sloped();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ChargingStationBlockEntity station, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(station, state, crumbling);
        state.facing = station.getBlockState().getBlock() instanceof ChargingStationBlock
                ? station.getBlockState().getValue(ChargingStationBlock.FACING) : Direction.NORTH;
        this.resolver.updateForTopItem(state.item, station.item(), ItemDisplayContext.FIXED, station.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        // o topo: girado como a variante do estado (norte 0, leste 90, sul 180, oeste 270, no sentido do relógio)
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-yRot(state.facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(TEXTURE),
                (matrix, consumer) -> this.roof.draw(matrix, consumer, light));
        pose.popPose();
        if (state.item.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.5F, 0.3125F, 0.5F);
        pose.scale(0.75F, 0.75F, 0.75F);
        float angle = switch (state.facing) {
            case NORTH -> (float) Math.PI;
            case WEST -> (float) (-Math.PI / 2);
            case EAST -> (float) (Math.PI / 2);
            default -> 0;
        };
        pose.rotate(new Quaternionf().rotateY(angle));
        pose.scale(0.625F, 0.625F, 1.0F);
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    private static int yRot(Direction facing) {
        return switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
    }
}
