package net.industrialnexus.nexus.client.guide;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Desenha uma estrutura do livro-guia numa textura à parte, como o jogo faz com o boneco do inventário:
 * cada bloco pelo modelo dele, com luz cheia, girado pelos ângulos da vista em volta do meio da estrutura.
 */
public class StructureRenderer extends PictureInPictureRenderer<StructureRenderState> {
    private static final BlockDisplayContext CONTEXT = BlockDisplayContext.create();
    private final BlockModelResolver resolver;
    private final BlockModelRenderState model = new BlockModelRenderState();

    public StructureRenderer(Minecraft minecraft) {
        this.resolver = new BlockModelResolver(minecraft.getModelManager());
    }

    @Override
    public Class<StructureRenderState> getRenderStateClass() {
        return StructureRenderState.class;
    }

    @Override
    protected void renderToTexture(StructureRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_3D);
        BlockState[][][] blocks = state.blocks();
        int sizeY = blocks.length;
        int sizeZ = blocks[0].length;
        int sizeX = blocks[0][0].length;
        pose.pushPose();
        // aqui o Y cresce para baixo, como na tela; o boneco do inventário leva o mesmo meio giro. Com a escala
        // (s, s, -s) da textura, isso dá um giro de verdade (sem espelho) e quem olha fica do lado norte. Por isso
        // a inclinação vai negativa: é ela que deita o topo para a frente; positiva, a vista mostra o fundo
        pose.rotate(Axis.ZP, (float) Math.PI);
        // o mesmo giro que a mira do mouse desfaz (ViewPick)
        pose.rotate(ViewPick.rotation(state.yaw(), state.pitch()));
        pose.translate(-sizeX / 2.0F, -sizeY / 2.0F, -sizeZ / 2.0F);
        for (int y = 0; y < Math.min(state.layers(), sizeY); y++) {
            for (int z = 0; z < sizeZ; z++) {
                for (int x = 0; x < sizeX; x++) {
                    BlockState block = blocks[y][z][x];
                    if (block == null || block.isAir()) continue;
                    pose.pushPose();
                    pose.translate(x, y, z);
                    this.resolver.update(this.model, block, CONTEXT);
                    this.model.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
                    pose.popPose();
                }
            }
        }
        pose.popPose();
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "industrialnexus guide structure";
    }
}
