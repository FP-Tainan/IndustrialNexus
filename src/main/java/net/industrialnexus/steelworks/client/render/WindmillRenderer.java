package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.WindmillBlockEntity;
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
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Moinho de vento ({@code WindmillRenderer}): o cubo e as pás ({@code base}) e uma vela ({@code sail_N}) por vela
 * posta, girando em volta do eixo da frente.
 */
public class WindmillRenderer implements BlockEntityRenderer<WindmillBlockEntity, WindmillRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/wooden_device/windmill.png");

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        float angle;
        int sails;
    }

    private final ObjMesh base;
    private final List<ObjMesh> sails = new ArrayList<>();

    public WindmillRenderer(BlockEntityRendererProvider.Context context) {
        Map<String, ObjMesh> groups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/windmill.obj"));
        this.base = groups.get("base");
        for (int i = 1; i <= WindmillBlockEntity.MAX_SAILS; i++) this.sails.add(groups.get("sail_" + i));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WindmillBlockEntity windmill, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(windmill, state, crumbling);
        state.facing = windmill.facing();
        state.angle = (float) (Math.PI * 2 * (windmill.rotation() + partialTick * windmill.getActualTurnSpeed()));
        state.sails = windmill.sails();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        float dir = switch (state.facing) {
            case NORTH -> (float) Math.PI;
            case EAST -> (float) (Math.PI / 2);
            case WEST -> (float) (-Math.PI / 2);
            default -> 0.0F;
        };
        boolean x = state.facing.getAxis() == Direction.Axis.X;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotate(new Quaternionf().rotateAxis(state.angle, new Vector3f(x ? 1.0F : 0.0F, 0.0F, x ? 0.0F : 1.0F)).rotateY(dir));
        pose.translate(-0.5F, -0.5F, -0.5F);
        int shown = state.sails;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> {
            this.base.draw(matrix, consumer, light);
            for (int i = 0; i < shown; i++) this.sails.get(i).draw(matrix, consumer, light);
        });
        pose.popPose();
    }

    /** As pás passam do bloco seis casas para cada lado. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
