package net.industrialnexus.steelworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.TurntableBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import org.joml.Quaternionf;

/**
 * As setas da mesa giratória ({@code ClientEventHandler.renderAdditionalBlockBounds} e
 * {@code BlockOverlayUtils.drawCircularRotationArrows} do IE): com o martelo na mão, olhando para um dos lados em volta
 * do eixo, duas setas laranja rodam sobre a face no sentido e no tanto do giro daquele lado (meia volta: setas longas).
 */
public final class TurntableOverlay {
    private static final Vec2[] QUARTER = {
            new Vec2(0.375F, 0.0F), new Vec2(0.5F, -0.125F), new Vec2(0.4375F, -0.125F), new Vec2(0.4375F, -0.25F),
            new Vec2(0.25F, -0.4375F), new Vec2(0.0F, -0.4375F), new Vec2(0.0F, -0.3125F), new Vec2(0.1875F, -0.3125F),
            new Vec2(0.3125F, -0.1875F), new Vec2(0.3125F, -0.125F), new Vec2(0.25F, -0.125F)};
    private static final int[] QUARTER_QUADS = {5, 6, 4, 7, 3, 8, 2, 9, 1, 10, 0, 0};
    private static final Vec2[] HALF = {
            new Vec2(0.375F, 0.0F), new Vec2(0.5F, -0.125F), new Vec2(0.4375F, -0.125F), new Vec2(0.4375F, -0.25F),
            new Vec2(0.25F, -0.4375F), new Vec2(-0.25F, -0.4375F), new Vec2(-0.4375F, -0.25F), new Vec2(-0.4375F, -0.0625F),
            new Vec2(-0.3125F, -0.0625F), new Vec2(-0.3125F, -0.1875F), new Vec2(-0.1875F, -0.3125F), new Vec2(0.1875F, -0.3125F),
            new Vec2(0.3125F, -0.1875F), new Vec2(0.3125F, -0.125F), new Vec2(0.25F, -0.125F)};
    private static final int[] HALF_QUADS = {7, 8, 6, 9, 5, 10, 4, 11, 3, 12, 2, 13, 1, 14, 0, 0};
    /** {@code Lib.COLOUR_F_ImmersiveOrange}, a 40%. */
    private static final int ORANGE = ARGB.colorFromFloat(0.4F, 0.96862745F, 0.5019608F, 0.20392157F);
    private static final int OUTLINE = ARGB.colorFromFloat(0.4F, 0.0F, 0.0F, 0.0F);

    private TurntableOverlay() {}

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(TurntableOverlay::render);
    }

    private static void render(LevelSubmitContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || !player.getMainHandItem().is(CEItems.HAMMER.get())) return;
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        if (!(minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof TurntableBlockEntity turntable)) return;
        Direction side = hit.getDirection();
        if (side.getAxis() == turntable.facing().getAxis()) return;
        Rotation rotation = turntable.rotation(side);
        boolean half = rotation == Rotation.CLOCKWISE_180;
        // um giro com parada: acelera e freia, uma volta (ou meia) a cada quatro segundos
        double angle = half ? (player.tickCount % 40) / 20.0 : (player.tickCount % 80) / 40.0;
        double step = (half ? 2 : 4) * Math.PI;
        angle = -(angle - Math.sin(angle * step) / step) * Math.PI;

        CameraRenderState camera = context.levelState().cameraRenderState;
        BlockPos pos = hit.getBlockPos();
        PoseStack pose = context.poseStack();
        pose.pushPose();
        pose.translate(pos.getX() + 0.5 - camera.pos.x, pos.getY() + 0.5 - camera.pos.y, pos.getZ() + 0.5 - camera.pos.z);
        pose.rotate(modelRotation(side));
        pose.rotate(new Quaternionf().rotateX((float) (-Math.PI / 2)));
        arrows(context.submitNodeCollector(), pose, (float) angle, rotation == Rotation.COUNTERCLOCKWISE_90, half,
                minecraft.getWindow().getAppropriateLineWidth());
        pose.popPose();
    }

    /** {@code ClientUtils.toModelRotation}: a rotação de modelo que leva a face norte a {@code side}. */
    private static Quaternionf modelRotation(Direction side) {
        int x = switch (side) {
            case DOWN -> 90;
            case UP -> 270;
            default -> 0;
        };
        int y = switch (side) {
            case SOUTH -> 180;
            case WEST -> 270;
            case EAST -> 90;
            default -> 0;
        };
        float degree = (float) (Math.PI / 180.0);
        return new Quaternionf().rotateYXZ(-y * degree, -x * degree, 0.0F);
    }

    /** {@code drawCircularRotationArrows}: o contorno escuro e o miolo laranja das duas setas, uma de cada lado do centro. */
    private static void arrows(SubmitNodeCollector collector, PoseStack pose, float rotation, boolean flip, boolean half, float lineWidth) {
        Vec2[] coords = half ? HALF : QUARTER;
        int[] quads = half ? HALF_QUADS : QUARTER_QUADS;
        int[] order;
        pose.pushPose();
        pose.translate(0.0F, 0.502F, 0.0F);
        if (flip) {
            pose.rotate(new Quaternionf().rotateY(-rotation));
            pose.scale(1.0F, 1.0F, -1.0F);
            order = new int[]{2, 3, 1, 0};
        } else {
            pose.rotate(new Quaternionf().rotateY(rotation));
            order = new int[]{0, 1, 3, 2};
        }
        for (int arrow = 0; arrow < 2; arrow++) {
            collector.submitCustomGeometry(pose, RenderTypes.lines(), (matrix, out) -> {
                for (int i = 0; i < coords.length; i++) {
                    Vec2 here = coords[i];
                    Vec2 next = coords[(i + 1) % coords.length];
                    Vec2 diff = new Vec2(next.x - here.x, next.y - here.y).normalized();
                    for (Vec2 v : new Vec2[]{here, next}) {
                        out.addVertex(matrix, v.x, 0.0F, v.y).setColor(OUTLINE).setNormal(matrix, diff.x, 0.0F, diff.y).setLineWidth(lineWidth);
                    }
                }
            });
            collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (matrix, out) -> {
                for (int i = 0; i + 3 < quads.length; i += 2) {
                    for (int offset : order) {
                        Vec2 p = coords[quads[i + offset]];
                        out.addVertex(matrix, p.x, 0.0F, p.y).setColor(ORANGE);
                    }
                }
            });
            pose.rotate(new Quaternionf().rotateY((float) Math.PI));
        }
        pose.popPose();
    }
}
