package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.client.PowerpackClient;
import net.industrialnexus.steelworks.client.wire.WireRenderer;
import net.industrialnexus.steelworks.wire.Connection;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

/**
 * A mochila acumuladora nas costas do jogador ({@code ModelPowerpack.render} do IE): a mochila virada para trás, na pose
 * {@code fixed} do item, um pouco curvada com o jogador agachado; o estandarte posto, com o mastro; um cabo da mochila até
 * cada mão que segura uma ferramenta de energia; e a antena, em pé ou curvada até o fio em que está presa.
 */
public class PowerpackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    /** A cor do cabo das mãos e a da antena (as do IE). */
    private static final int CABLE_COLOR = 0xEDA044, ANTENNA_COLOR = 0xA4AFB0;

    public PowerpackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        PowerpackClient.Worn worn = PowerpackClient.worn(state);
        if (worn == null) return;
        PlayerModel model = getParentModel();
        submitWorn(pose, collector, light, worn, state.isCrouching, model.rightArm, model.leftArm);
    }

    /**
     * O corpo de {@code ModelPowerpack.render}, para quem veste a mochila: o jogador e o Fuzileiro (fatia 8s, que no IE cai
     * no ramo dos modelos de partes, com os braços tirados da raiz e sem agachar).
     */
    public static void submitWorn(PoseStack pose, SubmitNodeCollector collector, int light, PowerpackClient.Worn worn, boolean crouching,
            ModelPart rightArm, ModelPart leftArm) {
        pose.pushPose();

        pose.pushPose();
        pose.rotate(new Quaternionf().rotateXYZ((float) Math.PI, 0.0F, 0.0F));
        if (crouching) {
            pose.translate(0.0F, -0.2F, 0.0F);
            pose.rotate(new Quaternionf().rotateXYZ(0.5F, 0.0F, 0.0F));
        }
        pose.translate(0.0F, -0.37F, -0.187F);
        // a pose {@code fixed} do item ({@code translation 8, 14, 11}) e o meio bloco do desenho de item
        pose.translate(0.5F, 0.875F, 0.6875F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        int pass = PowerpackRenderer.ITEM;
        if (worn.banner) {
            PowerpackRenderer.submitBanner(worn.bannerLayers, pose, collector, light);
            pass = PowerpackRenderer.WORN_WITH_BANNER;
        }
        PowerpackRenderer.submitPack(worn.key, pass, pose, collector, light);
        pose.popPose();

        if (worn.cableRight) cable(pose, collector, light, rightArm, true, crouching);
        if (worn.cableLeft) cable(pose, collector, light, leftArm, false, crouching);

        if (worn.key.antenna()) antenna(pose, collector, light, worn);
        pose.popPose();
    }

    /** {@code CATENARY_DATA_CACHE}: do canto da mochila até a mão, seguindo o braço. */
    private static void cable(PoseStack pose, SubmitNodeCollector collector, int light, ModelPart arm, boolean right, boolean crouching) {
        Vector4f hand = new Vector4f(right ? -0.0625F : 0.0265F, -0.625F, 0.0F, 1.0F);
        Matrix4f transform = new Matrix4f();
        transform.setTranslation(arm.x / 16.0F, -arm.y / 16.0F, arm.z / 16.0F);
        transform.rotate(new Quaternionf().rotationZ(-arm.zRot));
        transform.rotate(new Quaternionf().rotationY(arm.yRot));
        transform.rotate(new Quaternionf().rotationX(-arm.xRot));
        hand.mul(transform);
        hand.mul(arm.xScale, arm.yScale, arm.zScale, 1.0F);
        double zFrom = crouching ? 0.625 : 0.25;
        double slack = crouching ? 1.25 : 1.5;
        Connection.CatenaryData catenary = Connection.makeCatenary(new Vec3(right ? -0.484375 : 0.484375, -0.75, zFrom),
                new Vec3(hand.x(), hand.y(), hand.z()), slack);
        pose.pushPose();
        pose.scale(1.0F, -1.0F, 1.0F);
        WireRenderer.submitTube(pose, collector, catenary, -0.015625, CABLE_COLOR, light);
        pose.popPose();
    }

    /** A antena: 2,5 blocos para cima, ou curvada até o ponto do fio mais perto da ponta, com folga pela distância. */
    private static void antenna(PoseStack pose, SubmitNodeCollector collector, int light, PowerpackClient.Worn worn) {
        Vec3 base = new Vec3(-0.09375, -0.3125, 0.21875).yRot((float) Math.toRadians(-worn.bodyRotO));
        Vec3 tip = base.add(0.0, -2.5, 0.0);
        double distFromWire = 0.0;
        Connection wire = worn.wire;
        if (wire != null) {
            Connection.CatenaryData catenary = wire.catenary();
            Vec3 a = Vec3.atLowerCornerOf(wire.endA().pos());
            Vec3 ap = tip.add(worn.position).subtract(a);
            distFromWire = ap.cross(catenary.delta().normalize()).length();
            double orthLength = ap.dot(catenary.delta()) / catenary.delta().dot(catenary.delta());
            Vec3 catPoint = wire.point(orthLength, wire.endA());
            tip = worn.position.add(0.0, 1.25, 0.0).subtract(a.add(catPoint)).scale(1.02);
        }
        pose.pushPose();
        pose.rotate(new Quaternionf().rotationY(-worn.bodyRotO * Mth.DEG_TO_RAD));
        pose.scale(-1.0F, 1.0F, 1.0F);
        WireRenderer.submitTube(pose, collector, Connection.makeCatenary(base, tip, 1.0 + distFromWire * 0.005), -0.03125, ANTENNA_COLOR, light);
        pose.popPose();
    }
}
