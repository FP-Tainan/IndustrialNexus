package net.industrialnexus.steelworks.client.render;

import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.BalloonBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * O balão ({@code BalloonCallbacks} do IE): a malha toda, inclinada, com os quatro panos na cor que o bloco-entidade
 * dá a cada grupo ({@code balloon0_0}, {@code 0_1}, {@code 1_0}, {@code 1_1}) e a base sem tinta. O IE desenha num
 * modelo de bloco tingido; a 26.4 não desenha face inclinada em modelo de bloco, então vai aqui.
 */
public class BalloonRenderer implements BlockEntityRenderer<BalloonBlockEntity, BalloonRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final int[] tints = new int[4];
    }

    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/connector/balloon.png");
    private static final String[] PANELS = {"balloon0_0", "balloon0_1", "balloon1_0", "balloon1_1"};
    private final Map<String, ObjMesh> groups;

    public BalloonRenderer(BlockEntityRendererProvider.Context context) {
        this.groups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/balloon.obj"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BalloonBlockEntity balloon, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(balloon, state, crumbling);
        for (int i = 0; i < PANELS.length; i++) state.tints[i] = balloon.tint(i);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.groups.forEach((name, mesh) -> {
            int panel = java.util.Arrays.asList(PANELS).indexOf(name);
            mesh.draw(matrix, consumer, light, panel < 0 ? -1 : state.tints[panel]);
        }));
    }
}
