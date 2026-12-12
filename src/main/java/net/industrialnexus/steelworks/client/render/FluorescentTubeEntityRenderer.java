package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.industrialnexus.steelworks.entity.FluorescentTubeEntity;
import net.industrialnexus.steelworks.item.FluorescentTubeItem;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * A lâmpada posta ({@code FluorescentTubeRenderer} do IE): o suporte de ferro (um poste e o braço, com a textura do bloco
 * de ferro) e a lâmpada pendurada na ponta do braço, desenhada como o item, girada pelo martelo. Acesa, com a força 0,6.
 */
public class FluorescentTubeEntityRenderer extends EntityRenderer<FluorescentTubeEntity, FluorescentTubeEntityRenderer.State> {
    private static final Identifier IRON = Identifier.withDefaultNamespace("block/iron_block");

    public static class State extends EntityRenderState {
        float yaw;
        float angleHorizontal;
        final ItemStackRenderState tube = new ItemStackRenderState();
    }

    private final ItemModelResolver resolver;
    /** A pilha que desenha todas as lâmpadas; feita no primeiro desenho (no carregamento os componentes ainda não existem). */
    private ItemStack tube;

    public FluorescentTubeEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.resolver = context.getItemModelResolver();
        this.shadowStrength = 0.0F;
        this.shadowRadius = 0.0F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FluorescentTubeEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yaw = entity.getYRot(partialTicks);
        state.angleHorizontal = entity.angleHorizontal();
        // {@code drawTube}: a mesma pilha, com a cor da lâmpada e, acesa, a força 0,6
        if (this.tube == null) this.tube = new ItemStack(SWItems.FLUORESCENT_TUBE.get());
        FluorescentTubeItem.setColour(this.tube, entity.colour());
        if (entity.active()) FluorescentTubeItem.setLit(this.tube, 0.6F);
        else this.tube.remove(net.industrialnexus.steelworks.registry.SWComponents.TUBE_LIT.get());
        this.resolver.updateForTopItem(state.tube, this.tube, ItemDisplayContext.NONE, entity.level(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.0F, 1.0F, 0.0F);
        pose.rotate(new Quaternionf().rotateXYZ(0.0F, (float) Math.toRadians(state.yaw + 90.0F), 0.0F));
        pose.pushPose();
        pose.translate(0.0, 0.0, 0.03125);
        pose.rotate(new Quaternionf().rotateXYZ((float) Math.toRadians(state.angleHorizontal), 0.0F, 0.0F));
        pose.translate(0.0F, -FluorescentTubeEntity.TUBE_LENGTH / 2.0F, 0.0F);
        pose.translate(0.0, 0.75, 0.0);
        state.tube.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        pose.translate(-0.25, -1.0, 0.0);
        TextureAtlasSprite iron = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(IRON);
        collector.submitCustomGeometry(pose, RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) -> {
            box(consumer, matrix, 0.0F, 0.0F, 0.0F, 0.0625F, 1.0F, 0.0625F, iron, light);
            box(consumer, matrix, 0.0625F, 0.9375F, 0.0F, 0.25F, 1.0F, 0.0625F, iron, light);
        });
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    /** {@code RenderUtils.renderTexturedBox}: as seis faces com a textura inteira esticada, de frente para fora. */
    private static void box(VertexConsumer consumer, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1,
                            TextureAtlasSprite sprite, int light) {
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        // baixo e cima
        quad(consumer, pose, light, 0, -1, 0, x0, y0, z0, u0, v0, x1, y0, z0, u1, v0, x1, y0, z1, u1, v1, x0, y0, z1, u0, v1);
        quad(consumer, pose, light, 0, 1, 0, x0, y1, z1, u0, v1, x1, y1, z1, u1, v1, x1, y1, z0, u1, v0, x0, y1, z0, u0, v0);
        // norte e sul
        quad(consumer, pose, light, 0, 0, -1, x0, y1, z0, u0, v0, x1, y1, z0, u1, v0, x1, y0, z0, u1, v1, x0, y0, z0, u0, v1);
        quad(consumer, pose, light, 0, 0, 1, x0, y0, z1, u0, v1, x1, y0, z1, u1, v1, x1, y1, z1, u1, v0, x0, y1, z1, u0, v0);
        // oeste e leste
        quad(consumer, pose, light, -1, 0, 0, x0, y0, z0, u0, v1, x0, y0, z1, u1, v1, x0, y1, z1, u1, v0, x0, y1, z0, u0, v0);
        quad(consumer, pose, light, 1, 0, 0, x1, y1, z0, u0, v0, x1, y1, z1, u1, v0, x1, y0, z1, u1, v1, x1, y0, z0, u0, v1);
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float au, float av, float bx, float by, float bz, float bu, float bv,
                             float cx, float cy, float cz, float cu, float cv, float dx, float dy, float dz, float du, float dv) {
        vertex(consumer, pose, light, nx, ny, nz, ax, ay, az, au, av);
        vertex(consumer, pose, light, nx, ny, nz, bx, by, bz, bu, bv);
        vertex(consumer, pose, light, nx, ny, nz, cx, cy, cz, cu, cv);
        vertex(consumer, pose, light, nx, ny, nz, dx, dy, dz, du, dv);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int light, float nx, float ny, float nz,
                               float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
