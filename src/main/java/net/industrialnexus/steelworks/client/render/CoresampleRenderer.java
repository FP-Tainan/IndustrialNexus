package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.CoresampleBlock;
import net.industrialnexus.steelworks.block.entity.CoresampleBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * O testemunho posto: o suporte de madeira (o modelo do bloco no IE, girado como a variante do estado) e, por cima, a
 * amostra inclinada a 45°, desenhada como o item na moldura ({@code CoresampleRenderer}).
 */
public class CoresampleRenderer implements BlockEntityRenderer<CoresampleBlockEntity, CoresampleRenderer.State> {
    private static final Identifier STAND_TEXTURE = Steelworks.id("textures/block/steelworks/wooden_decoration/treated_wood_vertical.png");

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        final ItemStackRenderState item = new ItemStackRenderState();
    }

    private final ObjMesh stand;
    private final ItemModelResolver resolver;

    public CoresampleRenderer(BlockEntityRendererProvider.Context context) {
        this.stand = ObjMesh.load(Steelworks.id("models/steelworks/coresample.obj"));
        this.resolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CoresampleBlockEntity sample, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(sample, state, crumbling);
        state.facing = sample.getBlockState().getBlock() instanceof CoresampleBlock ? sample.getBlockState().getValue(CoresampleBlock.FACING) : Direction.NORTH;
        this.resolver.updateForTopItem(state.item, sample.makeStack(), ItemDisplayContext.FIXED, sample.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        // o suporte: a variante "y" do estado (norte 0, leste 90, sul 180, oeste 270, no sentido do relógio)
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-yRot(state.facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(STAND_TEXTURE), (matrix, consumer) -> this.stand.draw(matrix, consumer, light));
        pose.popPose();
        // a amostra
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        float angle = switch (state.facing) {
            case NORTH -> (float) Math.PI;
            case WEST -> (float) (-Math.PI / 2);
            case EAST -> (float) (Math.PI / 2);
            default -> 0;
        };
        pose.rotate(new Quaternionf().rotateY(angle));
        pose.rotate(new Quaternionf().rotateX((float) (-Math.PI / 4)));
        pose.translate(0, 0.04864F, 0.02903F);
        state.item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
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
