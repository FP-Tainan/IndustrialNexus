package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.TurretBlockEntity;
import net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity;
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
 * O canhão das torretas ({@code TurretRenderer} do IE): o grupo {@code gun} da malha, meio bloco acima, girado em volta
 * do meio da base pela guinada e pela arfagem que a torreta calcula no cliente; na de balas, o ferrolho ({@code action})
 * corre para trás 0,3125 e volta nos 5 quadros depois de cada tiro; a lança-químicos só tem o canhão. A base é o
 * modelo de bloco.
 */
public class TurretRenderer implements BlockEntityRenderer<TurretBlockEntity, TurretRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        float yaw;
        float pitch;
        int cycleRender;
        boolean gun;
        boolean chem;
    }

    private static final Identifier GUN_TEXTURE = Steelworks.id("textures/block/steelworks/metal_device/gun_turret.png");
    private static final Identifier CHEM_TEXTURE = Steelworks.id("textures/block/steelworks/metal_device/chem_turret.png");
    private final Map<String, ObjMesh> gunGroups;
    private final Map<String, ObjMesh> chemGroups;

    public TurretRenderer(BlockEntityRendererProvider.Context context) {
        this.gunGroups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/turret_gun.obj"));
        this.chemGroups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/turret_chem.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TurretBlockEntity turret, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(turret, state, crumbling);
        state.facing = turret.facing();
        state.yaw = turret.rotationYaw;
        state.pitch = turret.rotationPitch;
        state.gun = turret instanceof TurretGunBlockEntity;
        state.chem = turret instanceof net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity;
        state.cycleRender = turret instanceof TurretGunBlockEntity gun ? gun.cycleRender : 0;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.gun && !state.chem) return;
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        float defaultYaw = 180.0F - state.facing.toYRot();
        pose.rotate(new Quaternionf().rotateY((state.yaw + defaultYaw) * (float) (Math.PI / 180.0))
                .rotateX(-state.pitch * (float) (Math.PI / 180.0)));
        if (state.chem) {
            drawPart(pose, collector, this.chemGroups, CHEM_TEXTURE, "gun", light);
            pose.popPose();
            return;
        }
        drawPart(pose, collector, "gun", light);
        if (state.cycleRender > 0) {
            float cycle = state.cycleRender > 3 ? (5 - state.cycleRender) / 2.0F : state.cycleRender / 3.0F;
            pose.translate(0.0F, 0.0F, cycle * 0.3125F);
        }
        drawPart(pose, collector, "action", light);
        pose.popPose();
    }

    /** {@code renderModelPart}: a malha com o canto do bloco no meio da base, meio bloco acima do pé. */
    private void drawPart(PoseStack pose, SubmitNodeCollector collector, String group, int light) {
        drawPart(pose, collector, this.gunGroups, GUN_TEXTURE, group, light);
    }

    private void drawPart(PoseStack pose, SubmitNodeCollector collector, Map<String, ObjMesh> groups, Identifier texture, String group, int light) {
        ObjMesh mesh = groups.get(group);
        if (mesh == null) return;
        pose.pushPose();
        pose.translate(-0.5F, 0.0F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        pose.popPose();
    }

    /** {@code getRenderBoundingBox}: o canhão passa do bloco da base. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
