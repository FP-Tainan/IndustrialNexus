package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.BucketWheelBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.Map;

/**
 * A roda de caçambas ({@code BucketWheelRenderer} e {@code BucketWheelCallbacks} do IE): a malha
 * {@code bucket_wheel.obj.ie} girando em volta do eixo, de lado na estrutura, e em cada caçamba cheia a figura do bloco
 * que ela leva (pedregulho, se o que leva não for bloco). Com a roda formada do outro lado, ela se desenha espelhada,
 * para girar no mesmo sentido em relação à escavadeira.
 */
public class BucketWheelRenderer implements BlockEntityRenderer<BucketWheelBlockEntity, BucketWheelRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/bucket_wheel.png");

    public static final class State extends BlockEntityRenderState {
        /** A frente do IE (o contrário da face batida pelo martelo). */
        Direction front = Direction.NORTH;
        float rotation;
        boolean reverse;
        final @Nullable BlockState[] buckets = new BlockState[BucketWheelBlockEntity.BUCKETS];
    }

    private final ObjMesh wheel;
    private final ObjMesh[] digs = new ObjMesh[BucketWheelBlockEntity.BUCKETS];

    public BucketWheelRenderer(BlockEntityRendererProvider.Context context) {
        Map<String, ObjMesh> groups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/bucket_wheel.obj"));
        this.wheel = groups.get("bucketWheel");
        for (int i = 0; i < this.digs.length; i++) this.digs[i] = groups.get("dig" + i);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BucketWheelBlockEntity wheel, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(wheel, state, crumbling);
        state.front = wheel.facing().getOpposite();
        state.reverse = wheel.reverseRotation();
        state.rotation = wheel.rotation + (wheel.active() ? BucketWheelBlockEntity.SPEED * partialTick : 0.0F);
        for (int i = 0; i < state.buckets.length; i++) {
            ItemStack stack = wheel.buckets().get(i);
            if (stack.isEmpty()) {
                state.buckets[i] = null;
                continue;
            }
            Block block = Block.byItem(stack.getItem());
            state.buckets[i] = (block != Blocks.AIR ? block : Blocks.COBBLESTONE).defaultBlockState();
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        Direction front = state.front;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) (Math.PI / 2)));
        // BERenderUtils.mirror: a escala de -1 vira as faces, mas aqui nada é cortado por estar de costas
        if (state.reverse) pose.scale(front.getStepX() == 0 ? -1.0F : 1.0F, 1.0F, front.getStepZ() == 0 ? -1.0F : 1.0F);
        float dir = front == Direction.SOUTH ? 0.0F : front == Direction.NORTH ? (float) Math.PI
                : front == Direction.EAST ? (float) (Math.PI / 2) : (float) (-Math.PI / 2);
        pose.rotate(new Quaternionf().rotateY(dir));
        pose.rotate(new Quaternionf().rotateX((float) Math.toRadians(state.rotation)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ObjMesh wheel = this.wheel;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> wheel.draw(matrix, consumer, light));
        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        for (int i = 0; i < this.digs.length; i++) {
            BlockState bucket = state.buckets[i];
            ObjMesh dig = this.digs[i];
            if (bucket == null || dig == null) continue;
            TextureAtlasSprite sprite = models.getParticleMaterial(bucket).sprite();
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (matrix, consumer) ->
                    dig.draw(matrix, consumer, light, sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1()));
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
