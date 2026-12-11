package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.ElectricLanternBlock;
import net.industrialnexus.steelworks.block.entity.ElectricLanternBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jetbrains.annotations.Nullable;

/**
 * As faces da lanterna elétrica que o modelo de bloco da 26.4 não desenha (os chanfros do topo e as barras tortas da
 * gaiola), lidas da mesma malha do IE, com a textura apagada ou acesa e de cabeça para baixo quando virada para cima.
 */
public class ElectricLanternRenderer implements BlockEntityRenderer<ElectricLanternBlockEntity, ElectricLanternRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        boolean up;
        boolean active;
    }

    private static final Identifier OFF = Steelworks.id("textures/block/steelworks/metal_device/electric_lantern.png");
    private static final Identifier ON = Steelworks.id("textures/block/steelworks/metal_device/electric_lantern_on.png");
    private final ObjMesh mesh;

    public ElectricLanternRenderer(BlockEntityRendererProvider.Context context) {
        this.mesh = ObjMesh.load(Steelworks.id("models/steelworks/electric_lantern.obj")).sloped();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ElectricLanternBlockEntity lantern, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(lantern, state, crumbling);
        boolean ours = lantern.getBlockState().getBlock() instanceof ElectricLanternBlock;
        state.up = ours && lantern.getBlockState().getValue(ElectricLanternBlock.FACING) == Direction.UP;
        state.active = ours && lantern.getBlockState().getValue(ElectricLanternBlock.ACTIVE);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (this.mesh.isEmpty()) return;
        int light = state.lightCoords;
        pose.pushPose();
        if (state.up) {
            // a variante do IE: x 180
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.rotate(new Quaternionf().rotateX((float) Math.PI));
            pose.translate(-0.5F, -0.5F, -0.5F);
        }
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.active ? ON : OFF), (matrix, consumer) -> this.mesh.draw(matrix, consumer, light));
        pose.popPose();
    }
}
