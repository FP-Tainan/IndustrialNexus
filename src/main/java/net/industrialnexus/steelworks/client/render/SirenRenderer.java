package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.SirenBlock;
import net.industrialnexus.steelworks.block.entity.SirenBlockEntity;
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

import java.util.Map;

/**
 * As faces inclinadas da sirene (as bocas das cornetas e as abas do suporte de parede), que o modelo de bloco da 26.4
 * não desenha: lidas da mesma malha do IE, com as mesmas partes à vista ({@code SirenCallbacks}) e girada como o estado.
 */
public class SirenRenderer implements BlockEntityRenderer<SirenBlockEntity, SirenRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.UP;
    }

    private static final Identifier SIREN = Steelworks.id("textures/block/steelworks/connector/siren.png");
    private static final Identifier WALLMOUNT = Steelworks.id("textures/block/steelworks/metal_decoration/steel_wallmount.png");
    private final Map<String, ObjMesh> parts;

    public SirenRenderer(BlockEntityRendererProvider.Context context) {
        Map<String, ObjMesh> all = ObjMesh.loadObjectMaterials(Steelworks.id("models/steelworks/siren.obj"));
        this.parts = new java.util.LinkedHashMap<>();
        all.forEach((key, mesh) -> this.parts.put(key, mesh.sloped()));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SirenBlockEntity siren, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(siren, state, crumbling);
        state.facing = siren.getBlockState().getBlock() instanceof SirenBlock ? siren.getBlockState().getValue(SirenBlock.FACING) : Direction.UP;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean vertical = state.facing.getAxis() == Direction.Axis.Y;
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-yRot(state.facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        this.parts.forEach((key, mesh) -> {
            String object = key.substring(0, key.indexOf('/'));
            boolean shown = object.equals("main") || (vertical ? object.equals("base") || object.equals("extra_horn") : object.equals("wallmount"));
            if (!shown || mesh.isEmpty()) return;
            Identifier texture = key.endsWith("/wallmount") ? WALLMOUNT : SIREN;
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        });
        pose.popPose();
    }

    /** A rotação da variante do estado (a do IE): norte 0, leste 90, sul 180, oeste 270; em pé, nenhuma. */
    private static int yRot(Direction facing) {
        return switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
    }
}
